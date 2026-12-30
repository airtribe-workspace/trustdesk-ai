package com.trustdesk.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Order(String id, String status, BigDecimal total, String currency,
                    LocalDateTime orderedAt, LocalDateTime deliveredAt, String itemName) {}
