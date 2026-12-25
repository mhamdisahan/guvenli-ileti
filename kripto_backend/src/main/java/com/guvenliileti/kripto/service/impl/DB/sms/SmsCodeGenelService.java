package com.guvenliileti.kripto.service.impl.DB.sms;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.guvenliileti.kripto.bean.SmsCodeProducer;
import com.guvenliileti.kripto.entity.smscode.SmsCode;
import com.guvenliileti.kripto.model.request.IletiRequest;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.service.SonKullaniciIletiService;

import java.time.LocalDateTime;

@Service
public class SmsCodeGenelService {

    @Autowired
    private SmsCodeDBFeatures smsCodeDBFeatures;

    @Autowired
    private SonKullaniciIletiService iletiService;

    @Autowired
    private SmsCodeProducer smsCodeProducer;

    @Autowired
    private AuthChallengeCrypto authChallengeCrypto;

    public GeneralResponse sendLoginCode(String username, String cepTel, String token) {
        Long kayitId = null;

        try {
            int SMSTextInt = smsCodeProducer.getRandomNumber();
            String smsText = "Guvenli Paylasim Sistemi Giris Kodu: " + SMSTextInt;
            String otpHash = authChallengeCrypto.hashOtp(username, String.valueOf(SMSTextInt));
            String encryptedToken = authChallengeCrypto.encryptToken(token);
            kayitId = smsCodeDBFeatures.insertSMSCodeTable(username, cepTel, otpHash, encryptedToken);

            IletiRequest iletiRequest = new IletiRequest();
            iletiRequest.setTelefonNo(Long.parseLong(cepTel));
            iletiRequest.setSmsText(smsText);
            GeneralResponse response = iletiService.iletiGonder(iletiRequest);
            if (response == null || !response.isBoolValue()) {
                throw new IllegalStateException("SMS gönderimi başarısız.");
            }
            response.setBoolValue(true);
            response.setResponseMessage("SMS gönderimi başarılı.");
            return response;
        } catch (Exception e) {
            if (kayitId != null && kayitId > 0) {
                try {
                    smsCodeDBFeatures.updateSMSCodeDurumOnTable(
                            smsCodeDBFeatures.getSMSCodeFromTableById(String.valueOf(kayitId)));
                } catch (Exception invalidationException) {
                    e.addSuppressed(invalidationException);
                }
            }
            throw new IllegalStateException("SMS doğrulama kodu gönderilemedi.", e);
        }
    }

    public GeneralResponse checkSmsCode(String username, String smsCode) {
        if (username == null || username.isBlank() || smsCode == null || !smsCode.matches("[0-9]{6}")) {
            return response(false, "Sms Kod Dogrulama Basarisiz");
        }
        try {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime cutoff = now.minusMinutes(5);
            for (SmsCode challenge : smsCodeDBFeatures.findPendingChallenges(username, cutoff)) {
                LocalDateTime timestamp = challenge.getIslemTimestamp();
                if (username.equals(challenge.getGonderenKullaniciAd()) && timestamp != null
                        && !timestamp.isBefore(cutoff) && !timestamp.isAfter(now)
                        && authChallengeCrypto.matchesOtp(username, smsCode, challenge.getSmsCodeHash())) {
                    return response(true, String.valueOf(challenge.getId()));
                }
            }
            return response(false, "Sms Kod Dogrulama Basarisiz");
        } catch (Exception e) {
            return response(false, "SMS kodu doğrulanamadı.");
        }
    }

    public GeneralResponse updateSmsCodeDurum(String smsCodeId) {
        try {
            SmsCode challenge = smsCodeDBFeatures.getSMSCodeFromTableById(smsCodeId);
            SmsCode consumed = smsCodeDBFeatures.updateSMSCodeDurumOnTable(challenge);
            if (consumed == null) {
                return response(false, "Sms Kod Dogrulama Durum Guncellenemedi");
            }
            return response(true, authChallengeCrypto.decryptToken(consumed.getToken()));
        } catch (Exception e) {
            return response(false, "SMS kodu doğrulanamadı.");
        }
    }

    private GeneralResponse response(boolean success, String message) {
        GeneralResponse response = new GeneralResponse();
        response.setBoolValue(success);
        response.setResponseMessage(message);
        return response;
    }
}
