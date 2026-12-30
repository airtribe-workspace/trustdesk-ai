package com.trustdesk.service;

import com.trustdesk.domain.Customer;
import com.trustdesk.domain.Order;
import com.trustdesk.domain.Ticket;
import com.trustdesk.domain.TicketContext;
import com.trustdesk.exception.ResourceNotFoundException;
import com.trustdesk.repository.TicketRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TicketService {
    private final TicketRepository tickets;

    public TicketService(TicketRepository tickets) {
        this.tickets = tickets;
    }

    public List<Ticket> findAll() {
        return tickets.findAll();
    }

    public Ticket get(String id) {
        return tickets.findById(id).orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
    }

    public TicketContext getContext(String id) {
        Ticket ticket = get(id);
        Customer customer = tickets.findCustomer(ticket.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        Order order = ticket.orderId() == null ? null : tickets.findOrder(ticket.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        return new TicketContext(ticket, customer, order);
    }
}
