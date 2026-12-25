package com.guvenliileti.kripto.service;

import com.guvenliileti.kripto.model.request.*;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.model.response.GeneralResponseForFile;
import com.guvenliileti.kripto.model.response.GeneralResponseForMevcutKriptoKayitlar;

import java.util.List;

public interface SifrelemeService {

    List<String> getOkunmamisKriptoKayitlar(String kullaniciAd, Long islemTipi);
    boolean sifreliVeriSorgula(SifreliVeriSorgulaRequest req);

    boolean sifreliMetinSil(KriptoIslemRequest req, String authenticatedUsername);

    boolean sifreliDosyaSil(KriptoIslemRequest req, String authenticatedUsername);

    GeneralResponse metinSifrele(MetinSifreleRequest req, String authenticatedUsername);

    GeneralResponse metinSifreCoz(MetinSifreCozRequest req, String authenticatedUsername);

    GeneralResponse dosyaSifrele(DosyaSifreleRequest req, String authenticatedUsername);

    GeneralResponseForFile dosyaSifreCoz(DosyaSifreCozRequest req, String authenticatedUsername);

    boolean dosyaIndir(KriptoIslemRequest req, String authenticatedUsername);
}
