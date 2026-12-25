package com.guvenliileti.kripto.model.request;

public record SifreliVeriSorgulaRequest(
        KullaniciBilgiGonderici gonderenKullanici, String documentId, Long kriptoId) {
}
