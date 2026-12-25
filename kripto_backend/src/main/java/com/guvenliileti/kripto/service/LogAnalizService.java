package com.guvenliileti.kripto.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.guvenliileti.kripto.entity.kripto.KriptoIslemleri;
import com.guvenliileti.kripto.entity.log.LogAnaliz;
import com.guvenliileti.kripto.repository.jpa.kripto.LogAnalizRepository;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class LogAnalizService {
    private final LogAnalizRepository repository;
    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;

    public LogAnalizService(LogAnalizRepository repository) { this.repository = repository; }

    @Transactional
    public void kaydetGonderim(KriptoIslemleri record) {
        LogAnaliz log = new LogAnaliz();
        log.setGonderenKullaniciAd(record.getGonderenKullaniciAd());
        log.setAliciKullaniciAd(record.getAliciKullaniciAd());
        log.setIslemTarihi(Integer.parseInt(String.format("%08d", record.getIslemTarihi())));
        log.setIslemSaati(String.format("%06d", record.getIslemSaati()));
        log.setIslemTipi(Math.toIntExact(record.getIslemTipi()));
        log.setOkunduFlag(false);
        log.setSilindiFlag(false);
        log.setDosyaIndirildi(false);
        repository.save(log);
    }

    @Transactional
    public int okundu(KriptoIslemleri record) {
        return updateMatchingRecord(record, repository::markRead);
    }

    @Transactional
    public int silindi(KriptoIslemleri record) {
        return updateMatchingRecord(record, repository::markDeleted);
    }

    @Transactional
    public int dosyaIndirildi(KriptoIslemleri record) {
        return updateMatchingRecord(record, repository::markFileDownloaded);
    }

    private int updateMatchingRecord(KriptoIslemleri record, FlagUpdater updater) {
        if (record == null || record.getGonderenKullaniciAd() == null || record.getAliciKullaniciAd() == null
                || record.getIslemTarihi() == null || record.getIslemSaati() == null || record.getIslemTipi() == null) {
            return 0;
        }
        return updater.update(record.getGonderenKullaniciAd(), record.getAliciKullaniciAd(),
                Integer.parseInt(String.format("%08d", record.getIslemTarihi())),
                String.format("%06d", record.getIslemSaati()), Math.toIntExact(record.getIslemTipi()));
    }

    @FunctionalInterface
    private interface FlagUpdater {
        int update(String sender, String recipient, int date, String time, int type);
    }

    @Transactional(readOnly = true)
    public Ozet ozet(LocalDate baslangic, LocalDate bitis) {
        if (baslangic == null || bitis == null || bitis.isBefore(baslangic)) throw new IllegalArgumentException("Tarih aralığı geçersiz.");
        List<Object[]> rows = repository.summarize(Integer.parseInt(DATE.format(baslangic)), Integer.parseInt(DATE.format(bitis)));
        Object[] row = rows.get(0);
        return new Ozet(((Number) row[0]).longValue(), ((Number) row[1]).longValue(), ((Number) row[2]).longValue(), (String) row[3], (String) row[4]);
    }

    public record Ozet(long toplamIslem, long metinSayisi, long dosyaSayisi, String enCokGonderen, String enCokAlici) { }
}
