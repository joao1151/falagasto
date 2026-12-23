package br.com.falagasto.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/** Fixed one-minute window per IP, in memory: enough to protect a single-instance demo's model quota. */
class RateLimitInterceptor implements HandlerInterceptor {

    private final int limit;
    private final Clock clock;
    private final Map<String, Integer> hits = new ConcurrentHashMap<>();
    private long window;

    RateLimitInterceptor(int limit, Clock clock) {
        this.limit = limit;
        this.clock = clock;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!HttpMethod.POST.matches(request.getMethod())) {
            return true;
        }
        if (hit(request.getRemoteAddr()) > limit) {
            throw new TooManyRequestsException();
        }
        return true;
    }

    private synchronized int hit(String ip) {
        long minute = clock.millis() / 60_000;
        if (minute != window) {
            window = minute;
            hits.clear();
        }
        return hits.merge(ip, 1, Integer::sum);
    }

    static class TooManyRequestsException extends RuntimeException {}
}
