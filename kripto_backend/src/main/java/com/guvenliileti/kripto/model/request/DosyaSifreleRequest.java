package com.guvenliileti.kripto.model.request;

import java.util.List;

public record DosyaSifreleRequest(
        KullaniciBilgiGonderici gonderenKullanici,
        List<KullaniciBilgiAlici> alacakKullanici,
        String fileBase64,
        String fileExtension,
        Long dosyaIndirilebilir,
        String anahtar1,
        String anahtar2) {
    public DosyaSifreleRequest(
            KullaniciBilgiGonderici sender,
            List<KullaniciBilgiAlici> recipients,
            String fileBase64,
            String fileExtension,
            Long downloadable) {
        this(sender, recipients, fileBase64, fileExtension, downloadable, null, null);
    }
}
