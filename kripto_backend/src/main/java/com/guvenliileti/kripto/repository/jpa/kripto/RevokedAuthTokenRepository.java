package com.guvenliileti.kripto.repository.jpa.kripto;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.guvenliileti.kripto.entity.smscode.RevokedAuthToken;

import java.time.Instant;

@Repository
public interface RevokedAuthTokenRepository extends JpaRepository<RevokedAuthToken, String> {
    boolean existsByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);

    long deleteByExpiresAtBefore(Instant now);
}
