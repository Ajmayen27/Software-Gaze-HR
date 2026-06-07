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
        ensureRoleConstraintSupportsAllRoles("app_users", "role", "app_users_role_check");
        ensureRoleConstraintSupportsAllRoles("ticket_messages", "sender_role", "ticket_messages_sender_role_check");
    }

    private void ensureRoleConstraintSupportsAllRoles(String tableName, String columnName, String constraintName) {
        try {
            List<String> constraints = jdbcTemplate.queryForList("""
                    SELECT c.conname
                    FROM pg_constraint c
                    JOIN pg_class t ON t.oid = c.conrelid
                    WHERE t.relname = ?
                      AND c.contype = 'c'
                      AND pg_get_constraintdef(c.oid) ILIKE ?
                      AND pg_get_constraintdef(c.oid) ILIKE '%ROLE_%'
                    """, String.class, tableName, "%" + columnName + "%");

            constraints.forEach(constraint ->
                    jdbcTemplate.execute("ALTER TABLE " + quoteIdentifier(tableName)
                            + " DROP CONSTRAINT IF EXISTS " + quoteIdentifier(constraint)));
            jdbcTemplate.execute("ALTER TABLE " + quoteIdentifier(tableName)
                    + " DROP CONSTRAINT IF EXISTS " + quoteIdentifier(constraintName));

            String allowedRoles = Arrays.stream(Role.values())
                    .map(role -> "'" + role.name() + "'")
                    .collect(Collectors.joining(", "));

            jdbcTemplate.execute("ALTER TABLE " + quoteIdentifier(tableName)
                    + " ADD CONSTRAINT " + quoteIdentifier(constraintName)
                    + " CHECK (" + quoteIdentifier(columnName) + " IN (" + allowedRoles + "))");
            log.info("Verified {}.{} check constraint supports roles: {}", tableName, columnName, allowedRoles);
        } catch (DataAccessException ex) {
            log.warn("Could not verify {}.{} role check constraint. New role inserts may fail until the schema is updated.",
                    tableName, columnName, ex);
        }
    }

    private String quoteIdentifier(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
