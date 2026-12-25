package com.guvenliileti.kripto.repository.impl;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import com.guvenliileti.kripto.config.db.KriptoDbConfig;
import com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriBirim;
import com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriUnvan;
import com.guvenliileti.kripto.repository.SevkBirimlerRepository;

import java.util.Comparator;
import java.util.List;

@Repository
class SevkBirimlerRepositoryImpl implements SevkBirimlerRepository {

    @PersistenceContext(unitName = KriptoDbConfig.PERSISTENCE_UNIT_NAME)
    private EntityManager kriptoEntityManager;

    @Override
    public List<SevkBirimleriBirim> getSevkBirimleriBirimList() {
        return kriptoEntityManager.createQuery("select k from SevkBirimleriBirim k", SevkBirimleriBirim.class)
                .getResultList()
                .stream()
                .sorted(Comparator.comparing(SevkBirimleriBirim::getId))
                .toList();
    }

    @Override
    public List<SevkBirimleriUnvan> getSevkBirimleriUnvanList(int birim) {
        return kriptoEntityManager.createQuery("select k from SevkBirimleriUnvan k where k.birimId = :birimId", SevkBirimleriUnvan.class)
                .setParameter("birimId", birim)
                .getResultList()
                .stream()
                .sorted(Comparator.comparing(SevkBirimleriUnvan::getId))
                .toList();
    }

    @Override
    public List<SevkBirimleriUnvan> getSevkBirimleriUnvanAllList() {
        return kriptoEntityManager.createQuery("select k from SevkBirimleriUnvan k", SevkBirimleriUnvan.class)
                .getResultList()
                .stream()
                .sorted(Comparator.comparing(SevkBirimleriUnvan::getId))
                .toList();
    }

    @Override
    public Long getTelefonNo(String kullaniciAd) {
        return kriptoEntityManager.createQuery("select k from SevkBirimleriUnvan k where k.isim = :kullaniciAd", SevkBirimleriUnvan.class)
                .setParameter("kullaniciAd", kullaniciAd)
                .getSingleResult()
                .getTelefon();
    }

    @Override
    public String getIsim(Long kullaniciId) {
        return kriptoEntityManager.createQuery("select k from SevkBirimleriUnvan k where k.id = :kullaniciId", SevkBirimleriUnvan.class)
                .setParameter("kullaniciId", kullaniciId)
                .getSingleResult()
                .getIsim();
    }

    @Override
    public Long getKullaniciTip(String isim) {

        return kriptoEntityManager
                .createQuery("select k from SevkBirimleriUnvan k where k.isim = :isim", SevkBirimleriUnvan.class)
                .setParameter("isim", isim)
                .getResultStream()
                .findFirst()
                .map(SevkBirimleriUnvan::getAdmin)
                .orElse(99L);
    }

    @Override
    public void saveUser(SevkBirimleriUnvan user) {
        SevkBirimleriUnvan existing = kriptoEntityManager.find(SevkBirimleriUnvan.class, user.getIsim());
        if (existing == null) kriptoEntityManager.persist(user);
        else kriptoEntityManager.merge(user);
    }

    @Override
    public void deleteUser(String username) {
        SevkBirimleriUnvan existing = kriptoEntityManager.find(SevkBirimleriUnvan.class, username);
        if (existing != null) kriptoEntityManager.remove(existing);
    }

    @Override
    public void saveUnit(SevkBirimleriBirim unit) {
        SevkBirimleriBirim existing = kriptoEntityManager.find(SevkBirimleriBirim.class, unit.getId());
        if (existing == null) kriptoEntityManager.persist(unit);
        else kriptoEntityManager.merge(unit);
    }

    @Override
    public void deleteUnit(Long id) {
        SevkBirimleriBirim existing = kriptoEntityManager.find(SevkBirimleriBirim.class, id);
        if (existing != null) kriptoEntityManager.remove(existing);
    }
}
