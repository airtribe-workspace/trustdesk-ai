package com.trustdesk.repository;

import com.trustdesk.domain.AuditTrace;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
public class AuditTraceRepository {
    private final JdbcTemplate jdbc;

    public AuditTraceRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<AuditTrace> findAll() {
        return jdbc.query("SELECT id,ticket_id,run_type,retrieved_doc_ids,tool_actions,guardrail_result,final_status,created_at "
                + "FROM traces ORDER BY created_at DESC", DataClassRowMapper.newInstance(AuditTrace.class));
    }

    public void save(String id, String ticketId, String runType, List<String> documentIds, List<String> toolActions,
                     String guardrailResult, String finalStatus, Instant createdAt) {
        jdbc.update("INSERT INTO traces(id,ticket_id,run_type,retrieved_doc_ids,tool_actions,guardrail_result,final_status,created_at) "
                        + "VALUES(?,?,?,?,?,?,?,?)",
                id, ticketId, runType, String.join(",", documentIds), String.join(",", toolActions),
                guardrailResult, finalStatus, Timestamp.from(createdAt));
    }
}
