package com.guvenliileti.kripto.entity.log;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Entity
@Table(name = "log_analiz", schema = "guvenli_ileti")
public class LogAnaliz {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "gonderen_kullanici_ad", nullable = false)
    private String gonderenKullaniciAd;
    @Column(name = "alici_kullanici_ad", nullable = false)
    private String aliciKullaniciAd;
    @Column(name = "islem_tarihi", nullable = false)
    private Integer islemTarihi;
    @Column(name = "islem_saati", nullable = false)
    private String islemSaati;
    @Column(name = "islem_tipi", nullable = false)
    private Integer islemTipi;
    @Column(name = "okundu_flag", nullable = false)
    private boolean okunduFlag;
    @Column(name = "silindi_flag", nullable = false)
    private boolean silindiFlag;
    @Column(name = "dosya_indirildi", nullable = false)
    private boolean dosyaIndirildi;
}
