package com.swiftride.util;

import com.swiftride.entity.AuditLog;
import com.swiftride.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuditLogger {

    private static final Logger log = LoggerFactory.getLogger(AuditLogger.class);
    private final AuditLogRepository auditLogRepository;

    public void log(String action, String description) {
        String performedBy = "anonymousUser";
        Object principal = SecurityContextHolder.getContext().getAuthentication() != null 
                ? SecurityContextHolder.getContext().getAuthentication().getPrincipal() 
                : null;

        if (principal instanceof UserDetails) {
            performedBy = ((UserDetails) principal).getUsername();
        } else if (principal instanceof String) {
            performedBy = (String) principal;
        }

        log(action, performedBy, description);
    }

    public void log(String action, String performedBy, String description) {
        log.info("Audit Action: [{}] by [{}]. Details: {}", action, performedBy, description);
        
        try {
            AuditLog auditLog = AuditLog.builder()
                    .action(action)
                    .performedBy(performedBy)
                    .description(description)
                    .build();
            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            log.error("Failed to persist audit log to database: ", e);
        }
    }
}
