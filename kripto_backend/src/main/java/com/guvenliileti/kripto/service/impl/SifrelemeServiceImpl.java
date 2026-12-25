package com.guvenliileti.kripto.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.guvenliileti.kripto.bean.TarihSaatBean;
import com.guvenliileti.kripto.config.Constants;
import com.guvenliileti.kripto.crypto.CryptoEnvelope;
import com.guvenliileti.kripto.entity.kripto.KriptoIslemleri;
import com.guvenliileti.kripto.entity.log.KriptoIslemleriLog;
import com.guvenliileti.kripto.model.output.TarihSaatBeanOutput;
import com.guvenliileti.kripto.model.request.*;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.model.response.GeneralResponseForFile;
import com.guvenliileti.kripto.service.SifrelemeService;
import com.guvenliileti.kripto.service.LogAnalizService;
import com.guvenliileti.kripto.service.impl.DB.kripto.KriptoIslemleriGenelService;
import com.guvenliileti.kripto.service.impl.log.DBLoggerServiceImpl;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class SifrelemeServiceImpl implements SifrelemeService {
    private static final int DEFAULT_MAX_TEXT_BYTES = 1024 * 1024;
    private static final long DEFAULT_MAX_FILE_BYTES = 20L * 1024 * 1024;

    @Autowired
    private KriptoIslemleriGenelService kriptoIslemleriGenelService;
    @Autowired
    private CryptoEnvelope cryptoEnvelope;
    @Autowired
    private DBLoggerServiceImpl dbLoggerService;
    @Autowired
    private TarihSaatBean tarihSaatBean;
    @Autowired
    private LogAnalizService logAnalizService;
    @Value("${crypto.max-text-size-bytes:" + DEFAULT_MAX_TEXT_BYTES + "}")
    private int maxTextSizeBytes;
    @Value("${crypto.max-file-size-bytes:" + DEFAULT_MAX_FILE_BYTES + "}")
    private long maxFileSizeBytes;

    @Override
    public List<String> getOkunmamisKriptoKayitlar(String username, Long type) {
        List<String> result = new ArrayList<>();
        for (Long readFlag : List.of(0L, 1L)) {
            List<KriptoIslemleri> records =
                    kriptoIslemleriGenelService.getOkunmamisKriptoKayitlar(username, type, readFlag);
            for (KriptoIslemleri record : records) {
                String sender = record.getGonderenKullaniciAd();
                result.add(record.getDocumentId() + "# Numarali Kayit: "
                        + (readFlag == 0L ? "OKUNMAMIS" : "DAHA ONCE OKUNMUS")
                        + (sender == null || sender.isBlank() ? "" : " - Gön: " + sender));
            }
        }
        return result;
    }

    @Override
    public boolean sifreliVeriSorgula(SifreliVeriSorgulaRequest req) {
        return req != null && req.gonderenKullanici() != null
                && (kriptoIslemleriGenelService.okunmamisVeriKontrol(
                req.gonderenKullanici().getIsim(), Constants.ISLEM_TIPI_METIN, "LOGIN")
                || kriptoIslemleriGenelService.okunmamisVeriKontrol(
                req.gonderenKullanici().getIsim(), Constants.ISLEM_TIPI_DOSYA, "LOGIN"));
    }

    @Override
    public boolean sifreliMetinSil(KriptoIslemRequest req, String authenticatedUsername) {
        return deleteRecord(req, authenticatedUsername, Constants.ISLEM_TIPI_METIN);
    }

    @Override
    public boolean sifreliDosyaSil(KriptoIslemRequest req, String authenticatedUsername) {
        return deleteRecord(req, authenticatedUsername, Constants.ISLEM_TIPI_DOSYA);
    }

    @Override
    public GeneralResponse metinSifrele(MetinSifreleRequest req, String authenticatedUsername) {
        try {
            if (req == null) {
                return response(false, "İleti isteği geçersiz.");
            }
            String keyValidation = validateMessageKeys(req.anahtar1(), req.anahtar2());
            if (keyValidation != null) {
                return response(false, keyValidation);
            }
            String validation = validateRecipients(req.alacakKullanici());
            if (validation != null) {
                return response(false, validation);
            }
            if (!CryptoEnvelope.isEnvelope(req.metin())) {
                return response(false, "İleti istemci tarafında şifrelenmiş olmalıdır.");
            }
            cryptoEnvelope.validateEnvelope(req.metin(), maxTextSizeBytes);
            return saveTextForRecipients(req, authenticatedUsername, req.metin());
        } catch (Exception exception) {
            return response(false, "İleti şifrelenemedi veya gönderilemedi.");
        }
    }

    @Override
    public GeneralResponse metinSifreCoz(MetinSifreCozRequest req, String authenticatedUsername) {
        if (req == null) {
            return response(false, "Kayıt bulunamadı veya erişim izniniz yok.");
        }
        KriptoIslemleri record = getRecipientRecord(req.documentId(), authenticatedUsername);
        if (record == null || record.getSifreliMetin() == null) {
            return response(false, "Kayıt bulunamadı veya erişim izniniz yok.");
        }
        if (!CryptoEnvelope.isEnvelope(record.getSifreliMetin())) {
            return response(false, "Şifreli kayıt biçimi geçersiz.");
        }
        kriptoIslemleriGenelService.kriptoKayitOkunduGuncelle(record);
        return response(true, record.getSifreliMetin());
    }

    @Override
    public GeneralResponse dosyaSifrele(DosyaSifreleRequest req, String authenticatedUsername) {
        try {
            if (req == null) {
                return response(false, "Dosya isteği geçersiz.");
            }
            String keyValidation = validateMessageKeys(req.anahtar1(), req.anahtar2());
            if (keyValidation != null) {
                return response(false, keyValidation);
            }
            String validation = validateRecipients(req.alacakKullanici());
            if (validation != null) {
                return response(false, validation);
            }
            byte[] submittedFile;
            long maximumEnvelopeLength = 4L * ((maxFileSizeBytes + 18L) / 3L) + 128L;
            long maximumEncodedLength = 4L * ((maximumEnvelopeLength + 2L) / 3L);
            if (req.fileBase64() == null || req.fileBase64().length() > maximumEncodedLength) {
                return response(false, "Dosya izin verilen boyutu aşıyor.");
            }
            try {
                submittedFile = Base64.getDecoder().decode(req.fileBase64());
            } catch (IllegalArgumentException exception) {
                return response(false, "Dosya içeriği geçersiz.");
            }
            try {
                String submittedEnvelope = new String(submittedFile, StandardCharsets.UTF_8);
                if (!CryptoEnvelope.isEnvelope(submittedEnvelope)) {
                    return response(false, "Dosya istemci tarafında şifrelenmiş olmalıdır.");
                }
                cryptoEnvelope.validateEnvelope(submittedEnvelope, maxFileSizeBytes);
                if (!isValidExtension(req.fileExtension())) {
                    return response(false, "Dosya uzantısı geçersiz.");
                }
                if (req.dosyaIndirilebilir() == null
                        || (req.dosyaIndirilebilir() != 0L && req.dosyaIndirilebilir() != 1L)) {
                    return response(false, "Dosya indirme izni geçersiz.");
                }
                return saveFileForRecipients(req, authenticatedUsername, submittedEnvelope);
            } finally {
                java.util.Arrays.fill(submittedFile, (byte) 0);
            }
        } catch (Exception exception) {
            return response(false, "Dosya şifrelenemedi veya gönderilemedi.");
        }
    }

    @Override
    public GeneralResponseForFile dosyaSifreCoz(DosyaSifreCozRequest req, String authenticatedUsername) {
        GeneralResponseForFile response = new GeneralResponseForFile();
        if (req == null) {
            response.setBoolValue(false);
            response.setResponseMessage("Kayıt bulunamadı veya erişim izniniz yok.");
            return response;
        }
        KriptoIslemleri record = getRecipientRecord(req.documentId(), authenticatedUsername);
        if (record == null || record.getSifreliDosya() == null) {
            response.setBoolValue(false);
            response.setResponseMessage("Kayıt bulunamadı veya erişim izniniz yok.");
            return response;
        }
        try {
            String envelope = new String(record.getSifreliDosya(), StandardCharsets.UTF_8);
            cryptoEnvelope.validateEnvelope(envelope, maxFileSizeBytes);
            response.setBoolValue(true);
            response.setResponseMessage(envelope);
            response.setFileExtension(record.getDosyaUzanti());
            response.setDosyaIndirilebilir(record.getDosyaIndirilebilir());
            kriptoIslemleriGenelService.kriptoKayitOkunduGuncelle(record);
        } catch (Exception exception) {
            response.setBoolValue(false);
            response.setResponseMessage("Anahtar yanlış veya şifreli dosya bozuk.");
        }
        return response;
    }

    @Override
    public boolean dosyaIndir(KriptoIslemRequest req, String authenticatedUsername) {
        if (req == null) {
            return false;
        }
        KriptoIslemleri record = getRecipientRecord(req.getDocumentId(), authenticatedUsername);
        if (record == null || !Constants.ISLEM_TIPI_DOSYA.equals(record.getIslemTipi())
                || !Long.valueOf(1L).equals(record.getDosyaIndirilebilir())) {
            return false;
        }
        dbLoggerService.log(prepareLog(record.getGonderenKullaniciAd(),
                authenticatedUsername, record.getId(), Constants.DOSYA_INDIRME));
        logAnalizService.dosyaIndirildi(record);
        return true;
    }

    private GeneralResponse saveTextForRecipients(MetinSifreleRequest req, String username, String ciphertext) {
        req.gonderenKullanici().setIsim(username);
        GeneralResponse result = new GeneralResponse();
        StringBuilder statuses = new StringBuilder("<html>");
        boolean anySucceeded = false;
        for (KullaniciBilgiAlici recipient : req.alacakKullanici()) {
            try {
                GeneralResponse saved = kriptoIslemleriGenelService
                        .insertKriptoVeSendSMSForMetinSifrele(req, ciphertext, recipient);
                statuses.append(recipient.getIsim()).append(" Durum: BASARILI")
                        .append(documentNumber(saved)).append("<br>");
                result = saved;
                anySucceeded = true;
            } catch (Exception exception) {
                statuses.append("Bir alıcıya gönderim başarısız.<br>");
            }
        }
        statuses.append("</html>");
        result.setBoolValue(anySucceeded);
        result.setResponseMessage(statuses.toString());
        return result;
    }

    private GeneralResponse saveFileForRecipients(DosyaSifreleRequest req, String username, String ciphertext) {
        req.gonderenKullanici().setIsim(username);
        GeneralResponse result = new GeneralResponse();
        StringBuilder statuses = new StringBuilder("<html>");
        boolean anySucceeded = false;
        for (KullaniciBilgiAlici recipient : req.alacakKullanici()) {
            try {
                GeneralResponse saved = kriptoIslemleriGenelService.insertKriptoVeSendSMSForDosyaSifrele(
                        req, ciphertext, req.fileExtension(), recipient);
                statuses.append(recipient.getIsim()).append(" Durum: BASARILI")
                        .append(documentNumber(saved)).append("<br>");
                result = saved;
                anySucceeded = true;
            } catch (Exception exception) {
                statuses.append("Bir alıcıya gönderim başarısız.<br>");
            }
        }
        statuses.append("</html>");
        result.setBoolValue(anySucceeded);
        result.setResponseMessage(statuses.toString());
        return result;
    }

    private String documentNumber(GeneralResponse response) {
        String documentId = response == null ? null : response.getResponseMessage();
        return documentId == null || documentId.isBlank()
                ? "" : " - Belge No: " + documentId;
    }

    private boolean deleteRecord(KriptoIslemRequest req, String username, Long expectedType) {
        if (req == null || req.getDocumentId() == null) {
            return false;
        }
        KriptoIslemleri record = getRecord(req.getDocumentId());
        if (record == null || record.getSilindiFlag() == null || record.getSilindiFlag() != 0L
                || !expectedType.equals(record.getIslemTipi())
                || (!username.equals(record.getGonderenKullaniciAd())
                && !username.equals(record.getAliciKullaniciAd()))) {
            return false;
        }
        GeneralResponse deleted = kriptoIslemleriGenelService.kriptoKayitSil(record);
        return deleted != null && deleted.isBoolValue();
    }

    private KriptoIslemleri getRecipientRecord(String documentId, String username) {
        KriptoIslemleri record = getRecord(documentId);
        if (record == null || !username.equals(record.getAliciKullaniciAd())
                || record.getSilindiFlag() == null || record.getSilindiFlag() != 0L) {
            return null;
        }
        return record;
    }

    private KriptoIslemleri getRecord(String documentId) {
        if (documentId != null && !documentId.isBlank()) {
            try {
                return kriptoIslemleriGenelService.getKriptoKayitByDocumentId(UUID.fromString(documentId));
            } catch (IllegalArgumentException exception) {
                return null;
            }
        }
        return null;
    }

    private String validateRecipients(List<KullaniciBilgiAlici> recipients) {
        if (recipients == null || recipients.isEmpty()) {
            return "En az bir alıcı seçilmelidir.";
        }
        if (recipients.size() > 5) {
            return "Bir ileti en fazla 5 alıcıya gönderilebilir.";
        }
        Set<Long> ids = new HashSet<>();
        for (KullaniciBilgiAlici recipient : recipients) {
            if (recipient == null || recipient.getIsim() == null) {
                return "Alıcı bilgisi geçersiz.";
            }
            try {
                long id = Long.parseLong(recipient.getIsim().trim());
                if (id <= 0 || !ids.add(id)) {
                    return "Alıcılar geçersiz veya yinelenmiş.";
                }
            } catch (NumberFormatException exception) {
                return "Alıcı bilgisi geçersiz.";
            }
        }
        return null;
    }

    private String validateMessageKeys(String key1, String key2) {
        if (key1 == null || key2 == null
                || key1.length() < 6 || key2.length() < 6
                || key1.length() > 1024 || key2.length() > 1024) {
            return "İki anahtar zorunludur; her anahtar 12-1024 karakter olmalıdır.";
        }
        return null;
    }

    private boolean isValidExtension(String extension) {
        return extension != null && extension.matches("\\.?[A-Za-z0-9]{1,10}");
    }

    private GeneralResponse response(boolean success, String message) {
        GeneralResponse response = new GeneralResponse();
        response.setBoolValue(success);
        response.setResponseMessage(message);
        return response;
    }

    private KriptoIslemleriLog prepareLog(String sender, String recipient, Long id, String description) {
        KriptoIslemleriLog log = new KriptoIslemleriLog();
        TarihSaatBeanOutput timestamp = tarihSaatBean.getTarihSaat();
        log.setKriptoId(id);
        log.setGonderenKullaniciAd(sender);
        log.setAliciKullaniciAd(recipient);
        log.setIslemTarihi(timestamp.getFormattedDate());
        log.setIslemSaati(timestamp.getFormattedTime());
        log.setIslemTimestamp(timestamp.getNow());
        log.setAciklama(description);
        return log;
    }
}
