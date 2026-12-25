package com.guvenliileti.kripto.service.impl.ileti;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import com.guvenliileti.kripto.model.request.IletiRequest;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.service.SonKullaniciIletiService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.Map;

@Service("SMSIletiServiceImpl")
@Primary
@ConditionalOnProperty(name = "app.sms.mode", havingValue = "local", matchIfMissing = true)
public class LocalSmsInbox implements SonKullaniciIletiService {
    private static final Map<Long, String> INBOXES = Map.of(
            905550000001L, "Ayse.txt",
            905550000002L, "Deniz.txt",
            905550000003L, "Admin1.txt");
    private final Path inbox;

    public LocalSmsInbox(@Value("${DEMO_INBOX_DIRECTORY:./data/test-kutusu}") String directory) {
        this.inbox = Path.of(directory);
    }

    @Override
    public synchronized GeneralResponse iletiGonder(IletiRequest request) {
        GeneralResponse response = new GeneralResponse();
        if (request == null || request.getTelefonNo() == null || request.getTelefonNo() <= 0
                || request.getSmsText() == null || request.getSmsText().isBlank()) {
            response.setResponseMessage("Yerel test alıcısı veya mesaj geçersiz.");
            return response;
        }
        String filename = INBOXES.getOrDefault(request.getTelefonNo(), request.getTelefonNo() + ".txt");
        try {
            Files.createDirectories(inbox);
            Files.writeString(inbox.resolve(filename), System.lineSeparator() + LocalDateTime.now()
                    + System.lineSeparator() + request.getSmsText() + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            response.setBoolValue(true);
            response.setResponseMessage("Kod veya anahtar yerel test kutusuna yazıldı.");
        } catch (IOException e) {
            response.setResponseMessage("Yerel test kutusuna yazılamadı.");
        }
        return response;
    }
}
