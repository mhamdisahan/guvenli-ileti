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
@Table(name = "sevk_birimleri_birim", schema = "guvenli_ileti")
public class SevkBirimleriBirim {
    @Id
    @Column(name = "id")
    private Long id;

    @Column(name = "birim")
    private String birim;

    @Transient
    @JsonProperty("islemAciklamasi")
    private String islemAciklamasi;

}
