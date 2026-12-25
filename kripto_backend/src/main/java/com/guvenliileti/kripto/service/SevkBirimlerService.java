package com.guvenliileti.kripto.service;

import com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriBirim;
import com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriUnvan;

import java.util.List;

public interface SevkBirimlerService {
    List<String> getSevkBirimlerBirim();

    List<String> getSevkBirimlerUnvan(int birim);

    Long getTelefonNo(String kullaniciAd);

    String getIsim(Long kullaniciId);


    Long getKullaniciTip(String kullaniciAd);
    List<SevkBirimleriUnvan> getAllUsers();
    List<SevkBirimleriBirim> getAllUnits();

    void saveUser(SevkBirimleriUnvan user);
    void deleteUser(String username);
    void saveUnit(SevkBirimleriBirim unit);
    void deleteUnit(Long id);

}
