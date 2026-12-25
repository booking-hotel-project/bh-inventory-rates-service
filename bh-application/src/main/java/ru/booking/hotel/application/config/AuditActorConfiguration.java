package ru.booking.hotel.application.config;

import java.util.Optional;
import java.util.UUID;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import ru.safoev.audit.aop.AuditActorProvider;

@Configuration
public class AuditActorConfiguration {

    @Bean
    public AuditActorProvider auditActorProvider() {
        return () -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                String userId = attributes.getRequest().getHeader("X-User-Id");
                if (userId != null && !userId.isBlank()) {
                    try {
                        return Optional.of(UUID.fromString(userId));
                    } catch (IllegalArgumentException ignored) {
                        return Optional.empty();
                    }
                }
            }
            return Optional.empty();
        };
    }
}
