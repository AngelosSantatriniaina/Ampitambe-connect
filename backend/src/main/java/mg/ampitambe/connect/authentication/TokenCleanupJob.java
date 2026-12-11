package mg.ampitambe.connect.authentication;

import java.time.Duration;
import java.time.Instant;
import mg.ampitambe.connect.security.ratelimit.RateLimiter;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Purge quotidienne des jetons expirés et des compteurs du limiteur, pour borner la taille de la base et la mémoire. */
@Component
public class TokenCleanupJob {

    private final RefreshTokenRepository refreshTokens;
    private final RateLimiter limiter;

    public TokenCleanupJob(RefreshTokenRepository refreshTokens, RateLimiter limiter) {
        this.refreshTokens = refreshTokens;
        this.limiter = limiter;
    }

    @Scheduled(fixedDelayString = "PT6H", initialDelayString = "PT10M")
    @Transactional
    public void purge() {
        refreshTokens.deleteExpiredBefore(Instant.now().minus(Duration.ofDays(1)));
        limiter.cleanup(Duration.ofHours(2));
    }
}
