package com.trustdesk.repository;

import com.trustdesk.domain.Customer;
import com.trustdesk.domain.Order;
import com.trustdesk.domain.Ticket;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TicketRepository {
    private static final String TICKET_COLUMNS = "id,customer_id,order_id,subject,message,status,created_at";

    private final JdbcTemplate jdbc;

    public TicketRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Ticket> findAll() {
        return jdbc.query("SELECT " + TICKET_COLUMNS + " FROM tickets ORDER BY created_at DESC",
                DataClassRowMapper.newInstance(Ticket.class));
    }

    public Optional<Ticket> findById(String id) {
        return jdbc.query("SELECT " + TICKET_COLUMNS + " FROM tickets WHERE id=?",
                DataClassRowMapper.newInstance(Ticket.class), id).stream().findFirst();
    }

    public Optional<Customer> findCustomer(String id) {
        return jdbc.query("SELECT id,name,email,verified FROM customers WHERE id=?",
                DataClassRowMapper.newInstance(Customer.class), id).stream().findFirst();
    }

    public Optional<Order> findOrder(String id) {
        return jdbc.query("SELECT id,status,total,currency,ordered_at,delivered_at,item_name FROM orders WHERE id=?",
                DataClassRowMapper.newInstance(Order.class), id).stream().findFirst();
    }
}
