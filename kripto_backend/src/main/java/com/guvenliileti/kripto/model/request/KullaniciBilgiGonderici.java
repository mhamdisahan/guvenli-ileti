package com.guvenliileti.kripto.model.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class KullaniciBilgiGonderici {
    private String isim;
    private Long telefonNo;
    private String mailAdres;
}
