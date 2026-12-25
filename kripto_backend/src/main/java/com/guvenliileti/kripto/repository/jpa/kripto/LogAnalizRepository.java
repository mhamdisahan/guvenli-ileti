package com.guvenliileti.kripto.repository.jpa.kripto;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.guvenliileti.kripto.entity.log.LogAnaliz;

import java.util.List;

public interface LogAnalizRepository extends JpaRepository<LogAnaliz, Long> {
    @Modifying
    @Query(value = """
            UPDATE guvenli_ileti.log_analiz SET okundu_flag = TRUE
            WHERE id = (SELECT id FROM guvenli_ileti.log_analiz
                        WHERE gonderen_kullanici_ad = :sender AND alici_kullanici_ad = :recipient
                          AND islem_tarihi = :date AND islem_saati = :time AND islem_tipi = :type
                          AND okundu_flag = FALSE
                        ORDER BY id DESC LIMIT 1)
            """, nativeQuery = true)
    int markRead(@Param("sender") String sender, @Param("recipient") String recipient,
                 @Param("date") int date, @Param("time") String time, @Param("type") int type);

    @Modifying
    @Query(value = """
            UPDATE guvenli_ileti.log_analiz SET silindi_flag = TRUE
            WHERE id = (SELECT id FROM guvenli_ileti.log_analiz
                        WHERE gonderen_kullanici_ad = :sender AND alici_kullanici_ad = :recipient
                          AND islem_tarihi = :date AND islem_saati = :time AND islem_tipi = :type
                          AND silindi_flag = FALSE
                        ORDER BY id DESC LIMIT 1)
            """, nativeQuery = true)
    int markDeleted(@Param("sender") String sender, @Param("recipient") String recipient,
                    @Param("date") int date, @Param("time") String time, @Param("type") int type);

    @Modifying
    @Query(value = """
            UPDATE guvenli_ileti.log_analiz SET dosya_indirildi = TRUE
            WHERE id = (SELECT id FROM guvenli_ileti.log_analiz
                        WHERE gonderen_kullanici_ad = :sender AND alici_kullanici_ad = :recipient
                          AND islem_tarihi = :date AND islem_saati = :time AND islem_tipi = :type
                          AND dosya_indirildi = FALSE
                        ORDER BY id DESC LIMIT 1)
            """, nativeQuery = true)
    int markFileDownloaded(@Param("sender") String sender, @Param("recipient") String recipient,
                           @Param("date") int date, @Param("time") String time, @Param("type") int type);

    @Query(value = """
            SELECT COUNT(*) AS toplam_islem,
                   COUNT(*) FILTER (WHERE islem_tipi = 1) AS metin_sayisi,
                   COUNT(*) FILTER (WHERE islem_tipi = 2) AS dosya_sayisi,
                   (SELECT gonderen_kullanici_ad FROM guvenli_ileti.log_analiz
                    WHERE islem_tarihi BETWEEN :baslangic AND :bitis
                    GROUP BY gonderen_kullanici_ad ORDER BY COUNT(*) DESC, gonderen_kullanici_ad LIMIT 1) AS en_cok_gonderen,
                   (SELECT alici_kullanici_ad FROM guvenli_ileti.log_analiz
                    WHERE islem_tarihi BETWEEN :baslangic AND :bitis
                    GROUP BY alici_kullanici_ad ORDER BY COUNT(*) DESC, alici_kullanici_ad LIMIT 1) AS en_cok_alici
            FROM guvenli_ileti.log_analiz WHERE islem_tarihi BETWEEN :baslangic AND :bitis
            """, nativeQuery = true)
    List<Object[]> summarize(@Param("baslangic") int baslangic, @Param("bitis") int bitis);
}
