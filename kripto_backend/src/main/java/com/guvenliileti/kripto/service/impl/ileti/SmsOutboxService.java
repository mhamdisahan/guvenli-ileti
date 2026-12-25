package com.guvenliileti.kripto.service.impl.ileti;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.guvenliileti.kripto.entity.smscode.SmsOutbox;
import com.guvenliileti.kripto.repository.jpa.kripto.SmsOutboxRepository;
import com.guvenliileti.kripto.service.impl.DB.sms.AuthChallengeCrypto;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SmsOutboxService {
    private static final String PENDING = "PENDING";
    private static final String PROCESSING = "PROCESSING";
    private static final String FAILED = "FAILED";
    private static final int MAX_ATTEMPTS = 5;

    private final SmsOutboxRepository repository;
    private final AuthChallengeCrypto challengeCrypto;

    public SmsOutboxService(SmsOutboxRepository repository, AuthChallengeCrypto challengeCrypto) {
        this.repository = repository;
        this.challengeCrypto = challengeCrypto;
    }

    @Transactional
    public void enqueue(Long recipientPhone, String smsText) {
        if (recipientPhone == null || smsText == null || smsText.isBlank()) {
            throw new IllegalArgumentException("SMS notification details are required.");
        }
        LocalDateTime now = LocalDateTime.now();
        SmsOutbox entry = new SmsOutbox();
        entry.setRecipientPhone(recipientPhone);
        entry.setSmsText(smsText);
        entry.setStatus(PENDING);
        entry.setAttemptCount(0);
        entry.setNextAttemptAt(now);
        entry.setCreatedAt(now);
        entry.setUpdatedAt(now);
        repository.save(entry);
    }

    @Transactional
    public void enqueueProtected(Long recipientPhone, String smsText) {
        enqueue(recipientPhone, challengeCrypto.encryptOutboxMessage(smsText));
    }

    @Transactional(readOnly = true)
    public List<SmsOutbox> findDue(LocalDateTime now) {
        return repository.findTop25ByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                List.of(PENDING, PROCESSING), now);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean claim(Long id, LocalDateTime now, LocalDateTime leaseUntil) {
        return repository.claim(id, now, leaseUntil) == 1;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSent(Long id, LocalDateTime now) {
        repository.markSent(id, now);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markDeliveryFailure(Long id, int attemptNumber, LocalDateTime now) {
        boolean exhausted = attemptNumber >= MAX_ATTEMPTS;
        long delaySeconds = Math.min(30L << Math.max(0, attemptNumber - 1), 900L);
        repository.markDeliveryFailure(id, exhausted ? FAILED : PENDING,
                exhausted ? now : now.plusSeconds(delaySeconds),
                "SMS provider delivery failed.", now);
    }
}
