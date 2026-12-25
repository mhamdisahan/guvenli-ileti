package com.guvenliileti.kripto.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SmsVerificationRequest(
        @NotBlank @Size(max = 256) String userName,
        @NotBlank @Pattern(regexp = "\\d{6}") String smsCode) {
}
