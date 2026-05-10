package com.ajmayen.softwaregazehr.config;

import com.ajmayen.softwaregazehr.model.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class  RoleSchemaCompatibility {

    private final JdbcTemplate jdbcTemplate;

    @EventListener(ApplicationReadyEvent.class)
    public void ensureAppUserRoleConstraintSupportsAllRoles() {
        try {
            List<String> constraints = jdbcTemplate.queryForList("""
                    SELECT c.conname
                    FROM pg_constraint c
                    JOIN pg_class t ON t.oid = c.conrelid
                    WHERE t.relname = 'app_users'
                      AND c.contype = 'c'
                      AND pg_get_constraintdef(c.oid) ILIKE '%role%'
                      AND pg_get_constraintdef(c.oid) ILIKE '%ROLE_%'
                    """, String.class);

            constraints.forEach(constraint ->
                    jdbcTemplate.execute("ALTER TABLE app_users DROP CONSTRAINT IF EXISTS " + quoteIdentifier(constraint)));

            String allowedRoles = Arrays.stream(Role.values())
                    .map(role -> "'" + role.name() + "'")
                    .collect(Collectors.joining(", "));

            jdbcTemplate.execute("ALTER TABLE app_users ADD CONSTRAINT app_users_role_check CHECK (role IN (" + allowedRoles + "))");
            log.info("Verified app_users.role check constraint supports roles: {}", allowedRoles);
        } catch (DataAccessException ex) {
            log.warn("Could not verify app_users.role check constraint. Client role inserts may fail until the schema is updated.", ex);
        }
    }

    private String quoteIdentifier(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
