package com.trustdesk.repository;

import com.trustdesk.domain.KnowledgeDocument;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class KnowledgeRepository {
    private final JdbcTemplate jdbc;

    public KnowledgeRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<KnowledgeDocument> findTrusted() {
        return jdbc.query("SELECT id,title,body,category FROM knowledge_docs "
                        + "WHERE active=true AND category <> 'adversarial' AND id <> 'KB-ADVERSARIAL-001' ORDER BY id",
                DataClassRowMapper.newInstance(KnowledgeDocument.class));
    }
}
