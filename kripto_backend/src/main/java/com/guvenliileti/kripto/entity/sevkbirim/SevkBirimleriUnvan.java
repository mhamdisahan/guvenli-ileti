package com.guvenliileti.kripto.entity.sevkbirim;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
@Entity
@Table(name = "sevk_birimleri", schema = "guvenli_ileti")
public class SevkBirimleriUnvan {
    @Id
    @Column(name = "isim")
    private String isim;

    @Column(name = "telefon")
    private Long telefon;

    @Column(name = "unvan")
    private String unvan;

    @Column(name = "birim")
    private String birim;

    @Column(name = "id")
    private Long id;

    @Column(name = "ad")
    private String ad;

    @Column(name = "soyad")
    private String soyad;

    @Column(name = "birimId")
    private int birimId;

    @Column(name = "admin")
    private Long admin;

    @Transient
    @JsonProperty("islemAciklamasi")
    private String islemAciklamasi;
}
