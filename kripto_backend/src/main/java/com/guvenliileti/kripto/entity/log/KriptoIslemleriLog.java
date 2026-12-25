package com.guvenliileti.kripto.entity.log;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@NoArgsConstructor
@Data
@Entity
@Table(name = "kripto_islemleri_log", schema = "guvenli_ileti")
public class KriptoIslemleriLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "kripto_id")
    private Long kriptoId;

    @Column(name = "gonderen_kullanici_ad")
    private String gonderenKullaniciAd;

    @Column(name = "alici_kullanici_ad")
    private String aliciKullaniciAd;

    @Column(name = "islem_tarihi")
    private Long islemTarihi;

    @Column(name = "islem_saati")
    private Long islemSaati;

    @Column(name = "islem_timestamp")
    private LocalDateTime islemTimestamp;

    @Column(name = "aciklama", columnDefinition = "TEXT")
    private String aciklama;
}
