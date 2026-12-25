package com.guvenliileti.kripto.service;

import com.guvenliileti.kripto.model.request.LoginRequest;
import com.guvenliileti.kripto.model.request.SmsVerificationRequest;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.model.response.LoginResponse;

public interface LoginService {
    GeneralResponse authenticate(SmsVerificationRequest req);

    GeneralResponse validate(String token);

    GeneralResponse getUser(LoginRequest req);
}
