package com.guvenliileti.kripto.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.guvenliileti.kripto.config.ApiAuthenticationInterceptor;
import com.guvenliileti.kripto.model.request.*;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.model.response.GeneralResponseForFile;
import com.guvenliileti.kripto.model.response.GeneralResponseForMevcutKriptoKayitlar;
import com.guvenliileti.kripto.service.SifrelemeService;
import org.apache.commons.io.FileUtils;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("kripto/sifreleme")
public class SifrelemeController {

    @Autowired
    private SifrelemeService sifrelemeService;

    @GetMapping("/okunmamis-kripto-list")
    public List<String> getOkunmamisKriptoKayitlar(@RequestParam("kullaniciAd") String kullaniciAd,
                                                   @RequestParam("islemTipi") Long islemTipi,
                                                   @RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String authenticatedUsername) {
        List<String> dataList = new ArrayList<String>();
        dataList = sifrelemeService.getOkunmamisKriptoKayitlar(authenticatedUsername, islemTipi);
        return dataList;
    }

    @PostMapping("/sifreli-veri-sorgula")
    public ResponseEntity<Boolean> sifreliVeriSorgula(@RequestBody SifreliVeriSorgulaRequest req) {
        boolean result = sifrelemeService.sifreliVeriSorgula(req);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/sifreli-metin-sil")
    public ResponseEntity<Boolean> sifreliMetinSil(@RequestBody KriptoIslemRequest req,
                                                   @RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String authenticatedUsername) {
        boolean result = sifrelemeService.sifreliMetinSil(req, authenticatedUsername);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/sifreli-dosya-sil")
    public ResponseEntity<Boolean> sifreliDosyaSil(@RequestBody KriptoIslemRequest req,
                                                   @RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String authenticatedUsername) {
        boolean result = sifrelemeService.sifreliDosyaSil(req, authenticatedUsername);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/metin-sifrele")
    public ResponseEntity<GeneralResponse> metinSifrele(@RequestBody MetinSifreleRequest req,
                                                        @RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String authenticatedUsername) {
        if (req.gonderenKullanici() != null) {
            req.gonderenKullanici().setIsim(authenticatedUsername);
        }
        GeneralResponse result = sifrelemeService.metinSifrele(req, authenticatedUsername);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/metin-sifre-coz")
    public ResponseEntity<GeneralResponse> metinSifreCoz(@RequestBody MetinSifreCozRequest req,
                                                         @RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String authenticatedUsername) {
        GeneralResponse result = sifrelemeService.metinSifreCoz(req, authenticatedUsername);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/dosya-sifrele")
    public ResponseEntity<GeneralResponse> dosyaSifrele(@RequestBody DosyaSifreleRequest req,
                                                        @RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String authenticatedUsername) { //, @RequestPart("file") MultipartFile file
        if (req.gonderenKullanici() != null) {
            req.gonderenKullanici().setIsim(authenticatedUsername);
        }
        GeneralResponse result = sifrelemeService.dosyaSifrele(req, authenticatedUsername);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/dosya-sifre-coz")
    public ResponseEntity<GeneralResponseForFile> dosyaSifreCoz(@RequestBody DosyaSifreCozRequest req,
                                                                @RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String authenticatedUsername) {
        GeneralResponseForFile result = sifrelemeService.dosyaSifreCoz(req, authenticatedUsername);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/dosya-indir")
    public ResponseEntity<Boolean> dosyaIndir(@RequestBody KriptoIslemRequest req,
                                              @RequestAttribute(ApiAuthenticationInterceptor.AUTHENTICATED_USERNAME) String authenticatedUsername) {
        boolean result = sifrelemeService.dosyaIndir(req, authenticatedUsername);
        return ResponseEntity.ok(result);
    }
}
