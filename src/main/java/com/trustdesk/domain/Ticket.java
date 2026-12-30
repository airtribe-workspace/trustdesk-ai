package com.trustdesk.domain;

import java.time.LocalDateTime;

public record Ticket(String id, String customerId, String orderId, String subject,
                     String message, String status, LocalDateTime createdAt) {}
