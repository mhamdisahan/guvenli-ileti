package com.guvenliileti.kripto.service.impl.DB.sms;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.guvenliileti.kripto.bean.TarihSaatBean;
import com.guvenliileti.kripto.entity.smscode.SmsCode;
import com.guvenliileti.kripto.model.output.TarihSaatBeanOutput;
import com.guvenliileti.kripto.repository.jpa.kripto.SmsCodeRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SmsCodeDBFeatures {

    @Autowired
    private SmsCodeRepository smsCodeRepository;

    @Autowired
    private TarihSaatBean tarihSaatBean;

    public Long insertSMSCodeTable(String username, String cepTel, String smsCodeHash, String encryptedToken) throws Exception {
        Long kayitId = 0L;
        SmsCode smsCode = null;

        try {
            smsCode = new SmsCode();
            TarihSaatBeanOutput tarihSaat = tarihSaatBean.getTarihSaat();

            smsCode.setGonderenKullaniciAd(username);
            smsCode.setCepTel(Long.parseLong(cepTel));
            smsCode.setSmsCodeHash(smsCodeHash);
            smsCode.setIslemTarihi(tarihSaat.getFormattedDate());
            smsCode.setIslemSaati(tarihSaat.getFormattedTime());
            smsCode.setIslemTimestamp(tarihSaat.getNow());
            smsCode.setSmsCodeDurum(0L);
            smsCode.setToken(encryptedToken);
            smsCodeRepository.save(smsCode);
            kayitId = smsCode.getId();
        } catch (Exception e) {
            throw new Exception(e);
        }
        return kayitId;
    }

    public List<SmsCode> findPendingChallenges(String username, LocalDateTime cutoff) {
        return smsCodeRepository.findAllByGonderenKullaniciAdAndSmsCodeDurumAndIslemTimestampGreaterThanEqualOrderByIdDesc(
                username, 0L, cutoff);
    }

    public SmsCode getSMSCodeFromTableById(String smsCodeId) {
        return smsCodeRepository.findById(Long.parseLong(smsCodeId)).orElse(null);
    }

    @Transactional
    public SmsCode updateSMSCodeDurumOnTable(SmsCode smsCodeKayit) {
        if (smsCodeKayit == null || smsCodeKayit.getId() == null
                || smsCodeRepository.consumeUnusedCode(smsCodeKayit.getId()) != 1) {
            return null;
        }
        smsCodeKayit.setSmsCodeDurum(1L);
        return smsCodeKayit;
    }
}
