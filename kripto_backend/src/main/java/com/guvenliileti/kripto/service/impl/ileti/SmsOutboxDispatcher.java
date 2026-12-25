package com.guvenliileti.kripto.service.impl.ileti;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.guvenliileti.kripto.entity.smscode.SmsOutbox;
import com.guvenliileti.kripto.model.request.IletiRequest;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.service.SonKullaniciIletiService;
import com.guvenliileti.kripto.service.impl.DB.sms.AuthChallengeCrypto;

import java.time.LocalDateTime;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "sms.outbox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SmsOutboxDispatcher {
    private static final Logger LOGGER = LoggerFactory.getLogger(SmsOutboxDispatcher.class);
    private static final long CLAIM_LEASE_SECONDS = 60;

    private final SmsOutboxService outboxService;
    private final SonKullaniciIletiService smsService;
    private final AuthChallengeCrypto challengeCrypto;

    public SmsOutboxDispatcher(SmsOutboxService outboxService,
                               SonKullaniciIletiService smsService,
                               AuthChallengeCrypto challengeCrypto) {
        this.outboxService = outboxService;
        this.smsService = smsService;
        this.challengeCrypto = challengeCrypto;
    }

    @Scheduled(fixedDelayString = "${sms.outbox.poll-interval-ms:5000}")
    public void dispatchDueNotifications() {
        LocalDateTime now = LocalDateTime.now();
        List<SmsOutbox> dueEntries = outboxService.findDue(now);
        for (SmsOutbox entry : dueEntries) {
            LocalDateTime claimTime = LocalDateTime.now();
            if (!outboxService.claim(entry.getId(), claimTime,
                    claimTime.plusSeconds(CLAIM_LEASE_SECONDS))) {
                continue;
            }
            deliver(entry);
        }
    }

    private void deliver(SmsOutbox entry) {
        try {
            String message = entry.getSmsText();
            if (message.startsWith("sms:v1:")) {
                message = challengeCrypto.decryptOutboxMessage(message);
            }
            IletiRequest request = new IletiRequest(entry.getRecipientPhone(), message);
            GeneralResponse result = smsService.iletiGonder(request);
            if (result != null && result.isBoolValue()) {
                outboxService.markSent(entry.getId(), LocalDateTime.now());
                return;
            }
        } catch (Exception exception) {
            LOGGER.warn("SMS delivery failed for outbox entry {}", entry.getId());
        }

        outboxService.markDeliveryFailure(entry.getId(), entry.getAttemptCount() + 1,
                LocalDateTime.now());
    }
}
