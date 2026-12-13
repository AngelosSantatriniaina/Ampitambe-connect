package mg.ampitambe.connect.security.ratelimit;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Limiteur en mémoire à fenêtre glissante. Suffisant pour une seule instance (offre gratuite Render) ; en cas
 * de passage à plusieurs instances il devra être remplacé par un stockage partagé.
 */
@Component
public class RateLimiter {

    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    /** @return true si l'appel est autorisé, false si la limite est dépassée. */
    public boolean tryAcquire(String key, int max, Duration window) {
        long now = System.currentTimeMillis();
        long threshold = now - window.toMillis();
        Deque<Long> deque = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst() < threshold) {
                deque.pollFirst();
            }
            if (deque.size() >= max) {
                return false;
            }
            deque.addLast(now);
            return true;
        }
    }

    /** Purge des clés inactives, appelée périodiquement pour borner la mémoire. */
    public void cleanup(Duration maxAge) {
        long threshold = System.currentTimeMillis() - maxAge.toMillis();
        hits.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                return e.getValue().isEmpty() || e.getValue().peekLast() < threshold;
            }
        });
    }

    public void reset() {
        hits.clear();
    }
}
