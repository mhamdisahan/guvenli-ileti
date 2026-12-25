package com.guvenliileti.kripto.controller;

import org.springframework.boot.actuate.health.Status;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("kripto/ws")
public class StatusController {
    @GetMapping("/status")
    public ResponseEntity getHealthStatus() {
        return ResponseEntity.ok("Service is " + Status.UP);
    }
}
