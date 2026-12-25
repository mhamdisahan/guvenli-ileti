package com.guvenliileti.kripto.repository.jpa.kripto;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.guvenliileti.kripto.entity.smscode.SmsCode;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SmsCodeRepository extends JpaRepository<SmsCode, Long> {
    List<SmsCode> findAllByGonderenKullaniciAdAndSmsCodeDurumAndIslemTimestampGreaterThanEqualOrderByIdDesc(
            String username, Long status, LocalDateTime cutoff);

    @Modifying
    @Query("update SmsCode code set code.smsCodeDurum = 1 where code.id = :id and code.smsCodeDurum = 0")
    int consumeUnusedCode(@Param("id") Long id);
}
