package com.example.nosqllab2.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletRequestEvent;
import jakarta.servlet.ServletRequestListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.boot.web.servlet.FilterRegistration;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Component
@FilterRegistration(order = SecurityFilterProperties.DEFAULT_FILTER_ORDER - 1)
public class ApiRequestJournalFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(ApiRequestJournalFilter.class);
    private static final String CAPTURE_ATTRIBUTE = ApiRequestJournalFilter.class.getName() + ".capture";
    private static final String STARTED_AT_ATTRIBUTE = ApiRequestJournalFilter.class.getName() + ".startedAtNanos";
    private static final String API_PREFIX = "/api/";
    private static final Set<String> COMPONENTS = Set.of("auth", "categories", "movies", "notifications", "roles");

    // Заглушка до подключения сервиса журнала.
    private final Consumer<HttpRequestEvent> journalService = event -> log.info("HTTP journal probe: {}", event);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !pathWithinApplication(request).startsWith(API_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String component = component(pathWithinApplication(request));
        String httpMethod = request.getMethod();
        try {
            filterChain.doFilter(request, response);
        } finally {
            Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            String routeTemplate = pattern instanceof String route && route.startsWith(API_PREFIX) ? route : null;
            request.setAttribute(CAPTURE_ATTRIBUTE,
                    new RequestCapture(component, httpMethod, routeTemplate, response));
        }
    }
    
    @Bean
    ServletRequestListener journalRequestCompletion() {
        return new ServletRequestListener() {

            @Override
            public void requestInitialized(ServletRequestEvent event) {
                event.getServletRequest().setAttribute(STARTED_AT_ATTRIBUTE, System.nanoTime());
            }

            @Override
            public void requestDestroyed(ServletRequestEvent event) {
                ServletRequest request = event.getServletRequest();
                Object startedAt = request.getAttribute(STARTED_AT_ATTRIBUTE);
                request.removeAttribute(STARTED_AT_ATTRIBUTE);
                if (startedAt instanceof Long startedAtNanos
                        && request.getAttribute(CAPTURE_ATTRIBUTE) instanceof RequestCapture capture) {
                    request.removeAttribute(CAPTURE_ATTRIBUTE);
                    long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNanos);
                    journalService.accept(new HttpRequestEvent(UUID.randomUUID(), Instant.now(), capture.component(),
                            capture.httpMethod(), capture.routeTemplate(), capture.response().getStatus(), durationMs));
                }
            }

        };
    }

    private static String pathWithinApplication(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    private static String component(String path) {
        int nextSlash = path.indexOf('/', API_PREFIX.length());
        String segment = nextSlash < 0 ? path.substring(API_PREFIX.length())
                : path.substring(API_PREFIX.length(), nextSlash);
        return COMPONENTS.contains(segment) ? segment : "unknown";
    }

    private record RequestCapture(String component, String httpMethod, String routeTemplate,
                                  HttpServletResponse response) {
    }

    private record HttpRequestEvent(UUID eventId, Instant eventAt, String component, String httpMethod,
                                    String routeTemplate, int statusCode, long durationMs) {
    }
}
