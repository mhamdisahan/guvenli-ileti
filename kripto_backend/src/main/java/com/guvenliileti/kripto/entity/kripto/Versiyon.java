package com.guvenliileti.kripto.entity.kripto;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "versiyon", schema = "guvenli_ileti")
public class Versiyon {

    @Id
    @Column(name = "versiyon", nullable = false)
    private Long versiyon;

    protected Versiyon() {
    }

    public Long getVersiyon() {
        return versiyon;
    }
}
