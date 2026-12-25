package com.guvenliileti.kripto.entity.smscode;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@NoArgsConstructor
@Data
@Entity
@Table(name = "sms_code", schema = "guvenli_ileti")
public class SmsCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "gonderen_kullanici_ad")
    private String gonderenKullaniciAd;

    @Column(name = "cep_tel")
    private Long cepTel;

    @Column(name = "sms_code")
    private Long smsCode;

    @Column(name = "sms_code_hash")
    private String smsCodeHash;

    @Column(name = "islem_tarihi")
    private Long islemTarihi;

    @Column(name = "islem_saati")
    private Long islemSaati;

    @Column(name = "islem_timestamp")
    private LocalDateTime islemTimestamp;

    @Column(name = "sms_code_durum")
    private Long smsCodeDurum;

    @Column(name = "token")
    private String token;
}
