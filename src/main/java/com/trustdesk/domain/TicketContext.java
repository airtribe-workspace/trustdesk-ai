package com.trustdesk.domain;

public record TicketContext(Ticket ticket, Customer customer, Order order) {}
