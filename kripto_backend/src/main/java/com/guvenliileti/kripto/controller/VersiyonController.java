package com.guvenliileti.kripto.controller;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import com.guvenliileti.kripto.service.VersiyonService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("kripto/versiyon")
public class VersiyonController {
    private final VersiyonService versiyonService;

    public VersiyonController(VersiyonService versiyonService) {
        this.versiyonService = versiyonService;
    }

    @GetMapping
    public ResponseEntity<Long> getGuncelVersiyon() {
        return ResponseEntity.ok(versiyonService.getGuncelVersiyon());
    }

    @GetMapping(value = "/download", produces = "application/zip")
    public ResponseEntity<StreamingResponseBody> downloadUpdate() throws IOException {
        Path archiveFile = versiyonService.createUpdateArchive();
        long contentLength = Files.size(archiveFile);
        StreamingResponseBody archive = output -> versiyonService.streamUpdateArchive(archiveFile, output);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("GuvenliIleti.zip", StandardCharsets.UTF_8).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentLength(contentLength)
                .body(archive);
    }
}
