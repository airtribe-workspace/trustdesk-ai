package com.trustdesk.domain;

public record TriageResult(String ticketId, String category, String priority, boolean escalate, String reason) {}
