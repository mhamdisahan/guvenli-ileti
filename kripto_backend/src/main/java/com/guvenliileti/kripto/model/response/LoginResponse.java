package com.guvenliileti.kripto.model.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class LoginResponse {

	private String token;
	private LocalDateTime expiredTime;
}
