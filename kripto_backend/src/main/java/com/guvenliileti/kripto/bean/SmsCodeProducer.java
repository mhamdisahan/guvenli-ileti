package com.guvenliileti.kripto.bean;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class SmsCodeProducer {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public int getRandomNumber()
    {
        return SECURE_RANDOM.nextInt(900_000) + 100_000;
    }
}
