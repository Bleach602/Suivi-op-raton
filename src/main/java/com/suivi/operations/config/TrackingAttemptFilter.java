package com.suivi.operations.config;

import com.suivi.operations.service.AttemptLimitService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

public class TrackingAttemptFilter extends OncePerRequestFilter {

    public static final Duration[] TRACKING_DELAYS = {
            Duration.ZERO, Duration.ZERO, Duration.ofSeconds(30),
            Duration.ofSeconds(40), Duration.ofSeconds(60),
            Duration.ofSeconds(90), Duration.ofMinutes(2),
            Duration.ofMinutes(3), Duration.ofMinutes(5),
            Duration.ofMinutes(10), Duration.ofMinutes(15)
    };

    public static final Duration[] LOGIN_DELAYS = {
            Duration.ofSeconds(15), Duration.ofSeconds(30),
            Duration.ofMinutes(1), Duration.ofMinutes(5),
            Duration.ofMinutes(15)
    };

    private final AttemptLimitService attemptLimitService;

    public TrackingAttemptFilter(AttemptLimitService attemptLimitService) {
        this.attemptLimitService = attemptLimitService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !("POST".equalsIgnoreCase(request.getMethod())
                && "/login".equals(request.getServletPath()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String identity = loginIdentity(request);
        Duration remaining = attemptLimitService.remaining("login", identity);
        if (!remaining.isZero()) {
            long seconds = Math.max(1, (remaining.toMillis() + 999) / 1000);
            response.setHeader("Retry-After", Long.toString(seconds));
            response.sendRedirect(request.getContextPath()
                    + "/tracking?locked&loginWait=" + seconds);
            return;
        }
        filterChain.doFilter(request, response);
    }

    public static String loginIdentity(HttpServletRequest request) {
        String username = request.getParameter("username");
        String account = username == null ? "" : username.trim().toLowerCase();
        return account + "|" + request.getRemoteAddr();
    }
}
