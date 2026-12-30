package com.trustdesk.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
public class DraftRepository {
    private final JdbcTemplate jdbc;

    public DraftRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void save(String id, String ticketId, String body, List<String> citations, Instant createdAt) {
        jdbc.update("INSERT INTO drafts(id,ticket_id,body,citation_ids,created_at) VALUES(?,?,?,?,?)",
                id, ticketId, body, String.join(",", citations), Timestamp.from(createdAt));
    }
}
