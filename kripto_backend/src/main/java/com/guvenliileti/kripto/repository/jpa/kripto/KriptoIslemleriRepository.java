package com.guvenliileti.kripto.repository.jpa.kripto;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.guvenliileti.kripto.entity.kripto.KriptoIslemleri;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface KriptoIslemleriRepository  extends JpaRepository<KriptoIslemleri, Long> {
    List<KriptoIslemleri> findByAliciKullaniciAdAndIslemTipiAndOkunduFlagAndSilindiFlag(String kullaniciAd, Long islemTipi, Long okunduFlag, Long silindiFlag);
    Optional<KriptoIslemleri> findByDocumentId(UUID documentId);
}
