package com.guvenliileti.kripto.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriBirim;
import com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriUnvan;
import com.guvenliileti.kripto.repository.SevkBirimlerRepository;
import com.guvenliileti.kripto.service.SevkBirimlerService;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class SevkBirimlerServiceImpl implements SevkBirimlerService {

    @Autowired
    private SevkBirimlerRepository sevkBirimlerRepository;

    @Override
    public List<String> getSevkBirimlerBirim() {
        return sevkBirimlerRepository.getSevkBirimleriBirimList()
                .stream()
                .map(sevkBirim -> (sevkBirim.getBirim() != null ? sevkBirim.getId() + " " + sevkBirim.getBirim() : ""))
                .collect(Collectors.toList());
    }

    @Override
    public List<String> getSevkBirimlerUnvan(int birim) {
        List<SevkBirimleriUnvan> recipients = birim == 0
                ? sevkBirimlerRepository.getSevkBirimleriUnvanAllList()
                : sevkBirimlerRepository.getSevkBirimleriUnvanList(birim);
        return recipients.stream()
                .filter(user -> user.getIsim() != null && user.getId() != null)
                .map(user -> {
                    String name = Stream.of(user.getBirim(), user.getUnvan(), user.getAd(), user.getSoyad())
                            .filter(Objects::nonNull)
                            .filter(value -> !value.isBlank())
                            .collect(Collectors.joining(" "));
                    return user.getId() + "# " + (name.isEmpty() ? user.getIsim() : name);
                })
                .toList();
    }

    @Override
    public Long getTelefonNo(String kullaniciAd) {
        return sevkBirimlerRepository.getTelefonNo(kullaniciAd);
    }

    @Override
    public String getIsim(Long kullaniciId) {
        return sevkBirimlerRepository.getIsim(kullaniciId);
    }

    @Override
    public Long getKullaniciTip(String kullaniciAd) {return sevkBirimlerRepository.getKullaniciTip(kullaniciAd); }

    @Override
    public List<com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriUnvan> getAllUsers() { return sevkBirimlerRepository.getSevkBirimleriUnvanAllList(); }

    @Override
    public List<SevkBirimleriBirim> getAllUnits() { return sevkBirimlerRepository.getSevkBirimleriBirimList(); }

    @Override
    @org.springframework.transaction.annotation.Transactional(transactionManager = "kriptoTransactionManager")
    public void saveUser(com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriUnvan user) { sevkBirimlerRepository.saveUser(user); }

    @Override
    @org.springframework.transaction.annotation.Transactional(transactionManager = "kriptoTransactionManager")
    public void deleteUser(String username) { sevkBirimlerRepository.deleteUser(username); }

    @Override
    @org.springframework.transaction.annotation.Transactional(transactionManager = "kriptoTransactionManager")
    public void saveUnit(com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriBirim unit) { sevkBirimlerRepository.saveUnit(unit); }

    @Override
    @org.springframework.transaction.annotation.Transactional(transactionManager = "kriptoTransactionManager")
    public void deleteUnit(Long id) { sevkBirimlerRepository.deleteUnit(id); }

}
