package com.ajmayen.softwaregazehr.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SupportTicketSchemaCompatibility {

    private final JdbcTemplate jdbcTemplate;

    @EventListener(ApplicationReadyEvent.class)
    public void makeSupportTicketPrioritySupportSideOnly() {
        try {
            jdbcTemplate.execute("ALTER TABLE support_tickets ADD COLUMN IF NOT EXISTS priority VARCHAR(255)");
            jdbcTemplate.execute("ALTER TABLE support_tickets ALTER COLUMN priority DROP NOT NULL");
            log.info("Verified support_tickets.priority exists and allows client-created tickets without priority");
        } catch (DataAccessException ex) {
            log.warn("Could not verify support_tickets.priority compatibility. "
                    + "Ticket creation may fail until the priority column is nullable.", ex);
        }
    }
}
