package com.guvenliileti.kripto.model.request;

import java.util.List;

public record MetinSifreleRequest(
        String metin,
        String anahtar1,
        String anahtar2,
        KullaniciBilgiGonderici gonderenKullanici,
        List<KullaniciBilgiAlici> alacakKullanici) {
    public MetinSifreleRequest(
            String metin, KullaniciBilgiGonderici gonderenKullanici, List<KullaniciBilgiAlici> alacakKullanici) {
        this(metin, null, null, gonderenKullanici, alacakKullanici);
    }
}
