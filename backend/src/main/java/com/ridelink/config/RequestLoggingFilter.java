package com.ridelink.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

// Logs each API request: method, path, status, and time taken.
// Request bodies are never logged, because they can hold personal data.
@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            long millis = (System.nanoTime() - start) / 1_000_000;
            int status = response.getStatus();
            String message = "{} {} -> {} ({} ms)";
            if (status >= 500) {
                log.error(message, request.getMethod(), request.getRequestURI(), status, millis);
            } else if (status >= 400) {
                log.warn(message, request.getMethod(), request.getRequestURI(), status, millis);
            } else {
                log.info(message, request.getMethod(), request.getRequestURI(), status, millis);
            }
        }
    }
}
