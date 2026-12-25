package com.guvenliileti.kripto.service.impl.ileti;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import com.guvenliileti.kripto.model.request.IletiRequest;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.service.SonKullaniciIletiService;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

@Service("twilioSmsService")
@Primary
@ConditionalOnProperty(name = "app.sms.mode", havingValue = "twilio")
public class SMSIletiServiceImpl implements SonKullaniciIletiService {
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper json;
    private final URI endpoint;
    private final String authorization;
    private final String messagingServiceSid;

    @Autowired
    public SMSIletiServiceImpl(ObjectMapper json,
                               @Value("${twilio.account-sid}") String accountSid,
                               @Value("${twilio.api-key-sid}") String keySid,
                               @Value("${twilio.api-key-secret}") String keySecret,
                               @Value("${twilio.messaging-service-sid}") String messagingServiceSid) {
        this(json, URI.create("https://api.twilio.com/2010-04-01/Accounts/"
                + sid(accountSid, "AC") + "/Messages.json"), keySid, keySecret, messagingServiceSid);
    }

    SMSIletiServiceImpl(ObjectMapper json, URI endpoint, String keySid,
                       String keySecret, String messagingServiceSid) {
        this.json = json;
        this.endpoint = endpoint;
        String credentials = sid(keySid, "SK") + ":" + keySecret;
        this.authorization = "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        this.messagingServiceSid = sid(messagingServiceSid, "MG");
        if (keySecret == null || keySecret.isBlank()) {
            throw new IllegalArgumentException("Twilio API key secret is required.");
        }
    }

    @Override
    public GeneralResponse iletiGonder(IletiRequest sms) {
        if (sms == null || sms.getTelefonNo() == null || !sms.getTelefonNo().toString().matches("[1-9][0-9]{7,14}")
                || sms.getSmsText() == null || sms.getSmsText().isBlank()) {
            return response(false);
        }
        String form = "To=" + encode("+" + sms.getTelefonNo()) + "&Body=" + encode(sms.getSmsText())
                + "&MessagingServiceSid=" + encode(messagingServiceSid);
        HttpRequest request = HttpRequest.newBuilder(endpoint).timeout(Duration.ofSeconds(12))
                .header("Authorization", authorization)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build();
        try {
            HttpResponse<String> result = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (result.statusCode() != 201) {
                return response(false);
            }
            var body = json.readTree(result.body());
            if (body == null || !body.path("sid").asText().matches("SM[0-9a-fA-F]{32}")) {
                return response(false);
            }
            String status = body.path("status").asText();
            return response(!"failed".equals(status) && !"undelivered".equals(status));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return response(false);
        } catch (IOException e) {
            return response(false);
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String sid(String value, String prefix) {
        if (value == null || !value.matches(prefix + "[0-9a-fA-F]{32}")) {
            throw new IllegalArgumentException("Invalid Twilio " + prefix + " SID.");
        }
        return value;
    }

    private static GeneralResponse response(boolean accepted) {
        GeneralResponse result = new GeneralResponse();
        result.setBoolValue(accepted);
        result.setResponseMessage(accepted ? "SMS sağlayıcı tarafından kabul edildi." : "SMS gönderilemedi.");
        return result;
    }
}
