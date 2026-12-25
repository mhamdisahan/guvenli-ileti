package com.guvenliileti.kripto.entity.kripto;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@NoArgsConstructor
@Data
@Entity
@Table(name = "kripto_islemleri", schema = "guvenli_ileti")
public class KriptoIslemleri {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "document_id", nullable = false, unique = true, updatable = false)
    private UUID documentId;

    @Column(name = "gonderen_kullanici_ad")
    private String gonderenKullaniciAd;

    @Column(name = "alici_kullanici_ad")
    private String aliciKullaniciAd;

    @Column(name = "alici_kullanici_tel")
    private Long aliciKullaniciTel;

    @Column(name = "islem_tarihi")
    private Long islemTarihi;

    @Column(name = "islem_saati")
    private Long islemSaati;

    @Column(name = "islem_timestamp")
    private LocalDateTime islemTimestamp;

    @Column(name = "islem_tipi")
    private Long islemTipi;

    @Column(name = "anahtar1")
    private String anahtar1;

    @Column(name = "anahtar2")
    private String anahtar2;

    @Column(name = "sifreli_metin", columnDefinition = "TEXT")
    private String sifreliMetin;

    @Column(name = "sifreli_dosya", columnDefinition = "BYTEA")
    private byte[] sifreliDosya;

    @Column(name = "dosya_uzanti")
    private String dosyaUzanti;

    @Column(name = "okundu_flag")
    private Long okunduFlag;

    @Column(name = "silindi_flag")
    private Long silindiFlag;

    @Column(name = "dosya_indirilebilir")
    private Long dosyaIndirilebilir;
}
