package com.trustdesk.web;

import com.trustdesk.domain.Approval;
import com.trustdesk.domain.DraftResult;
import com.trustdesk.domain.Ticket;
import com.trustdesk.domain.TicketContext;
import com.trustdesk.domain.TriageResult;
import com.trustdesk.service.DraftService;
import com.trustdesk.service.RefundReviewService;
import com.trustdesk.service.TicketService;
import com.trustdesk.service.TriageService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {
    private final TicketService tickets;
    private final TriageService triage;
    private final DraftService drafts;
    private final RefundReviewService refunds;

    public TicketController(TicketService tickets, TriageService triage, DraftService drafts, RefundReviewService refunds) {
        this.tickets = tickets;
        this.triage = triage;
        this.drafts = drafts;
        this.refunds = refunds;
    }

    @GetMapping
    public List<Ticket> list() {
        return tickets.findAll();
    }

    @GetMapping("/{id}")
    public Ticket get(@PathVariable String id) {
        return tickets.get(id);
    }

    @GetMapping("/{id}/context")
    public TicketContext context(@PathVariable String id) {
        return tickets.getContext(id);
    }

    @PostMapping("/{id}/triage")
    public TriageResult triage(@PathVariable String id) {
        return triage.triage(id);
    }

    @PostMapping("/{id}/draft")
    public DraftResult draft(@PathVariable String id) {
        return drafts.draft(id);
    }

    @PostMapping("/{id}/refund-review")
    @ResponseStatus(HttpStatus.CREATED)
    public Approval requestRefundReview(@PathVariable String id,
                                        @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 160) String idempotencyKey) {
        return refunds.request(id, idempotencyKey);
    }
}
