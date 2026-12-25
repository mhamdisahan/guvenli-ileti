package com.guvenliileti.kripto.service.impl.DB.kripto;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.guvenliileti.kripto.bean.TarihSaatBean;
import com.guvenliileti.kripto.config.Constants;
import com.guvenliileti.kripto.entity.kripto.KriptoIslemleri;
import com.guvenliileti.kripto.model.output.TarihSaatBeanOutput;
import com.guvenliileti.kripto.model.request.DosyaSifreleRequest;
import com.guvenliileti.kripto.model.request.KullaniciBilgiAlici;
import com.guvenliileti.kripto.model.request.MetinSifreleRequest;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.repository.SevkBirimlerRepository;
import com.guvenliileti.kripto.repository.jpa.kripto.KriptoIslemleriRepository;
import com.guvenliileti.kripto.service.impl.DB.sms.AuthChallengeCrypto;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class KriptoIslemleriDBFeatures {

    @Autowired
    private KriptoIslemleriRepository kriptoIslemleriRepository;

    @Autowired
    private TarihSaatBean tarihSaatBean;

    @Autowired
    private AuthChallengeCrypto authChallengeCrypto;

    public GeneralResponse okunmamisVeriKontrol(String kullaniciAd, Long islemTipi) {
        GeneralResponse generalResponse = new GeneralResponse();
        boolean isTrue = false;
        Long kriptoId = 0L;

        generalResponse.setBoolValue(isTrue);
        generalResponse.setResponseMessage(kriptoId.toString());

        try {
            List<KriptoIslemleri> kriptoBilgiList = kriptoIslemleriRepository.findByAliciKullaniciAdAndIslemTipiAndOkunduFlagAndSilindiFlag(kullaniciAd, islemTipi, 0L, 0L);
            if (kriptoBilgiList.size() > 0) {
                isTrue = true;
                generalResponse.setBoolValue(isTrue);
                generalResponse.setResponseMessage(kriptoId.toString());
            }
        } catch (Exception e) {
            isTrue = false;
            generalResponse.setBoolValue(isTrue);
            generalResponse.setResponseMessage(e.getMessage());
        }
        return generalResponse;
    }

    public String insertKriptoIslemleriTable(MetinSifreleRequest req, String encryptedString, KullaniciBilgiAlici kullaniciBilgiAlici) throws Exception {
        String documentId;
        KriptoIslemleri kriptoIslemleri = null;

        try {
            kriptoIslemleri = new KriptoIslemleri();
            kriptoIslemleri.setDocumentId(UUID.randomUUID());
            TarihSaatBeanOutput tarihSaat = tarihSaatBean.getTarihSaat();

            kriptoIslemleri.setGonderenKullaniciAd(req.gonderenKullanici().getIsim());
            kriptoIslemleri.setAliciKullaniciAd(kullaniciBilgiAlici.getIsim());
            kriptoIslemleri.setAliciKullaniciTel(kullaniciBilgiAlici.getTelefonNo());
            kriptoIslemleri.setIslemTarihi(tarihSaat.getFormattedDate());
            kriptoIslemleri.setIslemSaati(tarihSaat.getFormattedTime());
            kriptoIslemleri.setIslemTimestamp(tarihSaat.getNow());
            kriptoIslemleri.setIslemTipi(Constants.ISLEM_TIPI_METIN);
            kriptoIslemleri.setAnahtar1(authChallengeCrypto.encryptMessageKey(req.anahtar1()));
            kriptoIslemleri.setAnahtar2(authChallengeCrypto.encryptMessageKey(req.anahtar2()));
            kriptoIslemleri.setSifreliMetin(encryptedString);
            kriptoIslemleri.setSifreliDosya(null);
            kriptoIslemleri.setDosyaUzanti(null);
            kriptoIslemleri.setOkunduFlag(0L);
            kriptoIslemleri.setSilindiFlag(0L);
            kriptoIslemleriRepository.save(kriptoIslemleri);
            documentId = kriptoIslemleri.getDocumentId().toString();
        } catch (Exception e) {
            throw new Exception(e);
        }
        return documentId;
    }

    public String insertKriptoIslemleriTable(DosyaSifreleRequest req, String encryptedString, String fileExtension, KullaniciBilgiAlici kullaniciBilgiAlici) throws Exception {
        String documentId;
        KriptoIslemleri kriptoIslemleri = null;

        try {
            kriptoIslemleri = new KriptoIslemleri();
            kriptoIslemleri.setDocumentId(UUID.randomUUID());
            TarihSaatBeanOutput tarihSaat = tarihSaatBean.getTarihSaat();

            kriptoIslemleri.setGonderenKullaniciAd(req.gonderenKullanici().getIsim());
            kriptoIslemleri.setAliciKullaniciAd(kullaniciBilgiAlici.getIsim());
            kriptoIslemleri.setAliciKullaniciTel(kullaniciBilgiAlici.getTelefonNo());
            kriptoIslemleri.setIslemTarihi(tarihSaat.getFormattedDate());
            kriptoIslemleri.setIslemSaati(tarihSaat.getFormattedTime());
            kriptoIslemleri.setIslemTimestamp(tarihSaat.getNow());
            kriptoIslemleri.setIslemTipi(Constants.ISLEM_TIPI_DOSYA);
            kriptoIslemleri.setAnahtar1(authChallengeCrypto.encryptMessageKey(req.anahtar1()));
            kriptoIslemleri.setAnahtar2(authChallengeCrypto.encryptMessageKey(req.anahtar2()));
            kriptoIslemleri.setSifreliMetin(null);
            kriptoIslemleri.setSifreliDosya(encryptedString.getBytes(StandardCharsets.UTF_8));
            kriptoIslemleri.setDosyaUzanti(fileExtension);
            kriptoIslemleri.setOkunduFlag(0L);
            kriptoIslemleri.setSilindiFlag(0L);
            kriptoIslemleri.setDosyaIndirilebilir(req.dosyaIndirilebilir());
            kriptoIslemleriRepository.save(kriptoIslemleri);
            documentId = kriptoIslemleri.getDocumentId().toString();
        } catch (Exception e) {
            throw new Exception(e);
        }
        return documentId;
    }

    public KriptoIslemleri updateOkunduFlagKriptoIslemleriTable(KriptoIslemleri kriptoKayit) {
        kriptoKayit.setOkunduFlag(1L);
        kriptoIslemleriRepository.save(kriptoKayit);
        return kriptoKayit;
    }

    public void deleteKriptoIslemleriTable(KriptoIslemleri kriptoKayit) {
        try {
            kriptoKayit.setSilindiFlag(1L);
            kriptoIslemleriRepository.save(kriptoKayit);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public KriptoIslemleri getKriptoKayitByDocumentId(UUID documentId) {
        return kriptoIslemleriRepository.findByDocumentId(documentId).orElse(null);
    }

    public List<KriptoIslemleri> getOkunmamisKriptoKayit(String kullaniciAd, Long islemTipi, Long okunduFlag) {
        List<KriptoIslemleri> kriptoBilgiList = kriptoIslemleriRepository.findByAliciKullaniciAdAndIslemTipiAndOkunduFlagAndSilindiFlag(kullaniciAd, islemTipi, okunduFlag, 0L);
        kriptoBilgiList = kriptoBilgiList.stream().sorted(Comparator.comparing(KriptoIslemleri::getId)).toList();
        return kriptoBilgiList;
    }
}
