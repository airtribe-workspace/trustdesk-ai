package com.trustdesk.domain;

public record Approval(String approvalId, String ticketId, String actionType, ApprovalStatus status,
                       String idempotencyKey, String result) {}
