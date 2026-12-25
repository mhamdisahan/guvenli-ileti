package com.guvenliileti.kripto.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import com.guvenliileti.kripto.config.ApiAuthenticationInterceptor;
import com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriBirim;
import com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriUnvan;
import com.guvenliileti.kripto.service.LogAnalizService;
import java.time.LocalDate;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.service.SevkBirimlerService;
import com.guvenliileti.kripto.bean.TarihSaatBean;
import com.guvenliileti.kripto.entity.log.KriptoIslemleriLog;
import com.guvenliileti.kripto.service.impl.log.DBLoggerServiceImpl;

@RestController
@RequestMapping("kripto/admin")
public class AdminController {

    @Autowired
    private SevkBirimlerService sevkBirimlerService;

    @Autowired
    private LogAnalizService logAnalizService;

    @Autowired
    private DBLoggerServiceImpl dbLoggerService;

    @Autowired
    private TarihSaatBean tarihSaatBean;

    @GetMapping("/log-analiz")
    public ResponseEntity<?> logAnaliz(@RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String username,
                                                           @RequestParam LocalDate baslangic,
                                                           @RequestParam LocalDate bitis) {
        if (!isAdmin(username)) return ResponseEntity.status(403).body(response(false, "Yönetici yetkisi gerekli."));
        return ResponseEntity.ok(logAnalizService.ozet(baslangic, bitis));
    }

    @GetMapping("/kullanici")
    public ResponseEntity<?> users(@RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String username) {
        if (!isAdmin(username)) return ResponseEntity.status(403).body(response(false, "Yönetici yetkisi gerekli."));
        return ResponseEntity.ok(sevkBirimlerService.getAllUsers());
    }

    @PostMapping("/kullanici")
    public ResponseEntity<GeneralResponse> createUser(@RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String username,
                                                       @RequestBody SevkBirimleriUnvan user) {
        if (!isAdmin(username)) return ResponseEntity.status(403).body(response(false, "Yönetici yetkisi gerekli."));
        if (user == null || user.getIsim() == null || user.getIsim().isBlank()) return ResponseEntity.badRequest().body(response(false, "Kullanıcı adı gerekli."));
        if (!validReason(user.getIslemAciklamasi())) return ResponseEntity.badRequest().body(response(false, "İşlem açıklaması zorunludur."));
        if (sevkBirimlerService.getAllUsers().stream().anyMatch(existing -> existing.getIsim().equals(user.getIsim())))
            return ResponseEntity.status(409).body(response(false, "Bu kullanıcı adı zaten kayıtlı."));
        sevkBirimlerService.saveUser(user);
        logAdminAction(username, "Kullanıcı eklendi: " + user.getIslemAciklamasi().trim());
        return ResponseEntity.ok(response(true, "Kullanıcı kaydı eklendi."));
    }

    @PutMapping("/kullanici/{username}")
    public ResponseEntity<GeneralResponse> updateUser(@RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String authenticated,
                                                       @PathVariable String username, @RequestBody SevkBirimleriUnvan user) {
        if (!isAdmin(authenticated)) return ResponseEntity.status(403).body(response(false, "Yönetici yetkisi gerekli."));
        if (user == null || !username.equals(user.getIsim())) return ResponseEntity.badRequest().body(response(false, "Kullanıcı adı kayıtla eşleşmiyor."));
        if (!validReason(user.getIslemAciklamasi())) return ResponseEntity.badRequest().body(response(false, "İşlem açıklaması zorunludur."));
        if (sevkBirimlerService.getAllUsers().stream().noneMatch(existing -> existing.getIsim().equals(username)))
            return ResponseEntity.notFound().build();
        sevkBirimlerService.saveUser(user);
        logAdminAction(authenticated, "Kullanıcı güncellendi: " + user.getIslemAciklamasi().trim());
        return ResponseEntity.ok(response(true, "Kullanıcı kaydı güncellendi."));
    }

    @DeleteMapping("/kullanici/{username}")
    public ResponseEntity<GeneralResponse> deleteUser(@RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String authenticated,
                                                       @PathVariable String username, @RequestBody JsonNode request) {
        if (!isAdmin(authenticated)) return ResponseEntity.status(403).body(response(false, "Yönetici yetkisi gerekli."));
        String reason = request == null ? null : request.path("islemAciklamasi").asText(null);
        if (!validReason(reason)) return ResponseEntity.badRequest().body(response(false, "İşlem açıklaması zorunludur."));
        sevkBirimlerService.deleteUser(username);
        logAdminAction(authenticated, "Kullanıcı silindi: " + reason.trim());
        return ResponseEntity.ok(response(true, "Kullanıcı kaydı silindi."));
    }

    @GetMapping("/birimler")
    public ResponseEntity<?> units(@RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String username) {
        if (!isAdmin(username)) return ResponseEntity.status(403).body(response(false, "Yönetici yetkisi gerekli."));
        return ResponseEntity.ok(sevkBirimlerService.getAllUnits());
    }

    @PostMapping("/birimler")
    public ResponseEntity<GeneralResponse> createUnit(@RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String username,
                                                       @RequestBody SevkBirimleriBirim unit) {
        if (!isAdmin(username)) return ResponseEntity.status(403).body(response(false, "Yönetici yetkisi gerekli."));
        if (unit == null || unit.getId() == null || unit.getId() <= 0 || unit.getBirim() == null || unit.getBirim().isBlank()) return ResponseEntity.badRequest().body(response(false, "Pozitif birim ID'si ve birim adı gerekli."));
        if (!validReason(unit.getIslemAciklamasi())) return ResponseEntity.badRequest().body(response(false, "İşlem açıklaması zorunludur."));
        if (sevkBirimlerService.getAllUnits().stream().anyMatch(existing -> existing.getId().equals(unit.getId())))
            return ResponseEntity.status(409).body(response(false, "Bu birim ID'si zaten kayıtlı."));
        sevkBirimlerService.saveUnit(unit);
        logAdminAction(username, "Birim eklendi: " + unit.getIslemAciklamasi().trim());
        return ResponseEntity.ok(response(true, "Birim eklendi."));
    }

    @PutMapping("/birimler/{id}")
    public ResponseEntity<GeneralResponse> updateUnit(@RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String username,
                                                       @PathVariable Long id, @RequestBody SevkBirimleriBirim unit) {
        if (!isAdmin(username)) return ResponseEntity.status(403).body(response(false, "Yönetici yetkisi gerekli."));
        if (unit == null || !id.equals(unit.getId()) || unit.getBirim() == null || unit.getBirim().isBlank()) return ResponseEntity.badRequest().body(response(false, "Birim bilgisi geçersiz."));
        if (!validReason(unit.getIslemAciklamasi())) return ResponseEntity.badRequest().body(response(false, "İşlem açıklaması zorunludur."));
        if (sevkBirimlerService.getAllUnits().stream().noneMatch(existing -> existing.getId().equals(id)))
            return ResponseEntity.notFound().build();
        sevkBirimlerService.saveUnit(unit);
        logAdminAction(username, "Birim güncellendi: " + unit.getIslemAciklamasi().trim());
        return ResponseEntity.ok(response(true, "Birim güncellendi."));
    }

    @DeleteMapping("/birimler/{id}")
    public ResponseEntity<GeneralResponse> deleteUnit(@RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String username,
                                                       @PathVariable Long id, @RequestBody JsonNode request) {
        if (!isAdmin(username)) return ResponseEntity.status(403).body(response(false, "Yönetici yetkisi gerekli."));
        String reason = request == null ? null : request.path("islemAciklamasi").asText(null);
        if (!validReason(reason)) return ResponseEntity.badRequest().body(response(false, "İşlem açıklaması zorunludur."));
        sevkBirimlerService.deleteUnit(id);
        logAdminAction(username, "Birim silindi: " + reason.trim());
        return ResponseEntity.ok(response(true, "Birim silindi."));
    }

    private boolean isAdmin(String username) {
        try { return Long.valueOf(1L).equals(sevkBirimlerService.getKullaniciTip(username)); }
        catch (RuntimeException ex) { return false; }
    }

    private boolean validReason(String reason) {
        return reason != null && !reason.isBlank() && reason.trim().length() <= 2000;
    }

    private void logAdminAction(String username, String description) {
        var timestamp = tarihSaatBean.getTarihSaat();
        KriptoIslemleriLog log = new KriptoIslemleriLog();
        log.setKriptoId(0L);
        log.setGonderenKullaniciAd(username);
        log.setAliciKullaniciAd("");
        log.setIslemTarihi(timestamp.getFormattedDate());
        log.setIslemSaati(timestamp.getFormattedTime());
        log.setIslemTimestamp(timestamp.getNow());
        log.setAciklama(description);
        dbLoggerService.log(log);
    }


    private GeneralResponse response(boolean success, String message) {
        GeneralResponse response = new GeneralResponse();
        response.setBoolValue(success);
        response.setResponseMessage(message);
        return response;
    }
}
