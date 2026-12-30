package com.trustdesk.repository;

import com.trustdesk.domain.Approval;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

@Repository
public class ApprovalRepository {
    private static final String SELECT =
            "SELECT id AS approval_id,ticket_id,action_type,status,idempotency_key,result FROM approvals ";

    private final JdbcTemplate jdbc;

    public ApprovalRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Approval> findById(String id) {
        return jdbc.query(SELECT + "WHERE id=?", DataClassRowMapper.newInstance(Approval.class), id)
                .stream().findFirst();
    }

    public Optional<Approval> findByIdempotencyKey(String key) {
        return jdbc.query(SELECT + "WHERE idempotency_key=?", DataClassRowMapper.newInstance(Approval.class), key)
                .stream().findFirst();
    }

    public boolean insertIfAbsent(Approval approval, String payload, Instant createdAt) {
        return jdbc.update("INSERT INTO approvals(id,ticket_id,action_type,status,idempotency_key,payload,created_at) "
                        + "VALUES(?,?,?,?,?,?,?) ON CONFLICT DO NOTHING",
                approval.approvalId(), approval.ticketId(), approval.actionType(), approval.status().name(),
                approval.idempotencyKey(), payload, Timestamp.from(createdAt)) == 1;
    }

    public boolean markExecuted(String id, String result, Instant approvedAt) {
        return jdbc.update("UPDATE approvals SET status='APPROVED_EXECUTED',result=?,approved_at=? "
                + "WHERE id=? AND status='PENDING_APPROVAL'", result, Timestamp.from(approvedAt), id) == 1;
    }
}
