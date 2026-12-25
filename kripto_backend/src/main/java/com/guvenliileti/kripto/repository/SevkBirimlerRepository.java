package com.guvenliileti.kripto.repository;

import com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriBirim;
import com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriUnvan;

import java.util.List;

public interface SevkBirimlerRepository {

    List<SevkBirimleriBirim> getSevkBirimleriBirimList();

    List<SevkBirimleriUnvan> getSevkBirimleriUnvanList(int birim);

    List<SevkBirimleriUnvan> getSevkBirimleriUnvanAllList();

    Long getTelefonNo(String kullaniciAd);

    String getIsim(Long kullaniciId);


    Long getKullaniciTip(String isim);

    void saveUser(SevkBirimleriUnvan user);
    void deleteUser(String username);
    void saveUnit(SevkBirimleriBirim unit);
    void deleteUnit(Long id);


}
