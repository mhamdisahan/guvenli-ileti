package com.guvenliileti.kripto.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 256) String userName,
        @NotBlank @Size(max = 1024) String password,

        @NotBlank @Size(max = 1024) String loginType) {
}
