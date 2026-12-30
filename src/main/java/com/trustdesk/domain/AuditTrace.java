package com.trustdesk.domain;

import java.time.LocalDateTime;

public record AuditTrace(String id, String ticketId, String runType, String retrievedDocIds, String toolActions,
                         String guardrailResult, String finalStatus, LocalDateTime createdAt) {}
