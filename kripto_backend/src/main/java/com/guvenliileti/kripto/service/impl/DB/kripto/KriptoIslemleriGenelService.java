package com.guvenliileti.kripto.service.impl.DB.kripto;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.guvenliileti.kripto.bean.SmsCodeProducer;
import com.guvenliileti.kripto.config.Constants;
import com.guvenliileti.kripto.entity.kripto.KriptoIslemleri;
import com.guvenliileti.kripto.model.request.DosyaSifreleRequest;
import com.guvenliileti.kripto.model.request.IletiRequest;
import com.guvenliileti.kripto.model.request.KullaniciBilgiAlici;
import com.guvenliileti.kripto.model.request.MetinSifreleRequest;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.service.SevkBirimlerService;
import com.guvenliileti.kripto.service.LogAnalizService;
import com.guvenliileti.kripto.service.impl.ileti.SmsOutboxService;

import java.util.List;
import java.util.UUID;

@Service
public class KriptoIslemleriGenelService {

    @Autowired
    private KriptoIslemleriDBFeatures kriptoIslemleriDBFeatures;

    @Autowired
    private SmsOutboxService smsOutboxService;

    @Autowired
    private SmsCodeProducer smsCodeProducer;

    @Autowired
    private LogAnalizService logAnalizService;

    @Autowired
    private SevkBirimlerService sevkBirimlerService;

    public KriptoIslemleri getKriptoKayitByDocumentId(UUID documentId) {
        return kriptoIslemleriDBFeatures.getKriptoKayitByDocumentId(documentId);
    }

    public List<KriptoIslemleri> getOkunmamisKriptoKayitlar(String kullaniciAd, Long islemTipi, Long okunduFlag) {
        List<KriptoIslemleri> kriptoKayitlar = kriptoIslemleriDBFeatures.getOkunmamisKriptoKayit(kullaniciAd, islemTipi, okunduFlag);
        return kriptoKayitlar;
    }

    public GeneralResponse kriptoKayitOkunduGuncelle(KriptoIslemleri kriptoKayit) {
        boolean isTrue = false;
        GeneralResponse generalResponse = null;

        try {
            generalResponse = new GeneralResponse();
            kriptoKayit = kriptoIslemleriDBFeatures.updateOkunduFlagKriptoIslemleriTable(kriptoKayit);
            logAnalizService.okundu(kriptoKayit);
            isTrue = true;
            generalResponse.setBoolValue(isTrue);
            generalResponse.setResponseMessage(String.valueOf(kriptoKayit.getId()));
        } catch (Exception e) {
            isTrue = false;
            generalResponse.setBoolValue(isTrue);
            generalResponse.setResponseMessage(e.getMessage());
        }

        return generalResponse;
    }

    public GeneralResponse kriptoKayitSil(KriptoIslemleri kriptoKayit) {
        boolean isTrue = false;
        GeneralResponse generalResponse = null;

        try {
            generalResponse = new GeneralResponse();
            kriptoIslemleriDBFeatures.deleteKriptoIslemleriTable(kriptoKayit);
            logAnalizService.silindi(kriptoKayit);
            isTrue = true;
            generalResponse.setBoolValue(isTrue);
            generalResponse.setResponseMessage(Constants.ISLEM_BASARILI);
        } catch (Exception e) {
            isTrue = false;
            generalResponse.setBoolValue(isTrue);
            generalResponse.setResponseMessage(e.getMessage());
        }

        return generalResponse;
    }

    public boolean okunmamisVeriKontrol(String kullaniciAd, Long islemTipi, String kanal) {
        GeneralResponse generalResponse;
        boolean isTrue = false;

        try {
            generalResponse = kriptoIslemleriDBFeatures.okunmamisVeriKontrol(kullaniciAd, islemTipi);
            boolean isAvailable = generalResponse.isBoolValue();

            isTrue = isAvailable;
        } catch (Exception e) {
            isTrue = false;
        }

        return isTrue;
    }

    @Transactional(rollbackFor = Exception.class)
    public GeneralResponse insertKriptoVeSendSMSForMetinSifrele(MetinSifreleRequest req, String encryptedString, KullaniciBilgiAlici kullaniciBilgiAlici) throws Exception {
        GeneralResponse generalResponse = new GeneralResponse();
        Long telNo = resolveRecipientPhone(kullaniciBilgiAlici);

        String documentId = kriptoIslemleriDBFeatures
                .insertKriptoIslemleriTable(req, encryptedString, kullaniciBilgiAlici);
        logAnalizService.kaydetGonderim(kriptoIslemleriDBFeatures.getKriptoKayitByDocumentId(java.util.UUID.fromString(documentId)));
        smsOutboxService.enqueueProtected(telNo, notificationText(documentId, false,
                req.anahtar1(), req.anahtar2()));

        return notificationQueuedResponse(documentId);
    }

    @Transactional(rollbackFor = Exception.class)
    public GeneralResponse insertKriptoVeSendSMSForDosyaSifrele(DosyaSifreleRequest req, String encryptedString, String fileExtension, KullaniciBilgiAlici kullaniciBilgiAlici) throws Exception {
        Long telNo = resolveRecipientPhone(kullaniciBilgiAlici);

        String documentId = kriptoIslemleriDBFeatures
                .insertKriptoIslemleriTable(req, encryptedString, fileExtension, kullaniciBilgiAlici);
        logAnalizService.kaydetGonderim(kriptoIslemleriDBFeatures.getKriptoKayitByDocumentId(java.util.UUID.fromString(documentId)));
        smsOutboxService.enqueueProtected(telNo, notificationText(documentId, true,
                req.anahtar1(), req.anahtar2()));
        return notificationQueuedResponse(documentId);
    }

    private Long resolveRecipientPhone(KullaniciBilgiAlici recipient) {
        if (recipient == null || recipient.getIsim() == null) {
            throw new IllegalArgumentException("Alıcı bilgisi geçersiz.");
        }
        Long recipientId = Long.parseLong(recipient.getIsim());
        String username = sevkBirimlerService.getIsim(recipientId);
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Alıcı bilgisi geçersiz.");
        }
        Long phoneNumber = sevkBirimlerService.getTelefonNo(username);
        if (phoneNumber == null || !phoneNumber.toString().matches("[1-9][0-9]{7,14}")) {
            throw new IllegalArgumentException("Alıcının geçerli cep telefonu bulunamadı.");
        }
        recipient.setIsim(username);
        recipient.setTelefonNo(phoneNumber);
        return phoneNumber;
    }

    private String notificationText(String documentId, boolean file, String key1, String key2) {
        return (file ? "Dosya " : "Ileti ") + " Belge No: " + documentId
                + " Anahtar 1: " + key1 + " Anahtar 2: " + key2
                + " Icerigi Guvenli Ileti uygulamasindan acin.";
    }

    private GeneralResponse notificationQueuedResponse(String documentId) {
        GeneralResponse response = new GeneralResponse();
        response.setBoolValue(true);
        response.setResponseMessage(documentId);
        return response;
    }
}
