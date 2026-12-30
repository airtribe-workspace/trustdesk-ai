package com.trustdesk.service;

import com.trustdesk.config.TrustDeskProperties;
import com.trustdesk.domain.Approval;
import com.trustdesk.domain.ApprovalStatus;
import com.trustdesk.domain.Order;
import com.trustdesk.domain.TicketContext;
import com.trustdesk.exception.BusinessRuleException;
import com.trustdesk.exception.ResourceNotFoundException;
import com.trustdesk.repository.ApprovalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class RefundReviewService {
    private static final String ACTION = "start_refund_review";
    private static final String EXECUTED_RESULT =
            "Refund review created for the linked order. This action records a review request only; it does not move money.";

    private final TicketService tickets;
    private final ApprovalRepository approvals;
    private final AuditService audit;
    private final Clock clock;
    private final int windowDays;

    public RefundReviewService(TicketService tickets, ApprovalRepository approvals, AuditService audit,
                               Clock clock, TrustDeskProperties properties) {
        this.tickets = tickets;
        this.approvals = approvals;
        this.audit = audit;
        this.clock = clock;
        this.windowDays = properties.refund().windowDays();
    }

    @Transactional
    public Approval request(String ticketId, String idempotencyKey) {
        TicketContext context = tickets.getContext(ticketId);
        requireEligible(context);

        Order order = context.order();
        Approval approval = new Approval(UUID.randomUUID().toString(), ticketId, ACTION,
                ApprovalStatus.PENDING_APPROVAL, idempotencyKey, null);
        String payload = "{\"orderId\":\"" + order.id() + "\",\"amount\":\"" + order.total() + "\"}";
        if (!approvals.insertIfAbsent(approval, payload, clock.instant())) {
            return existingRequest(ticketId, idempotencyKey);
        }
        audit.record(ticketId, "tool_request", List.of("KB-REFUND-001"), List.of(ACTION + ":pending_approval"),
                "APPROVAL_REQUIRED", approval.status().name());
        return approval;
    }

    @Transactional
    public Approval approve(String approvalId) {
        Approval approval = get(approvalId);
        if (approvals.markExecuted(approvalId, EXECUTED_RESULT, clock.instant())) {
            audit.record(approval.ticketId(), "tool_execute", List.of(), List.of(ACTION + ":executed"),
                    "HUMAN_APPROVED", "EXECUTED");
        }
        return get(approvalId);
    }

    private void requireEligible(TicketContext context) {
        if (!context.customer().verified()) {
            throw new BusinessRuleException("Customer identity must be verified before refund review.");
        }
        Order order = context.order();
        if (order == null || order.deliveredAt() == null) {
            throw new BusinessRuleException("A delivered order is required.");
        }
        long days = ChronoUnit.DAYS.between(order.deliveredAt().toLocalDate(), context.ticket().createdAt().toLocalDate());
        if (days > windowDays) {
            throw new BusinessRuleException("Refund review window has expired.");
        }
    }

    private Approval existingRequest(String ticketId, String idempotencyKey) {
        Approval existing = approvals.findByIdempotencyKey(idempotencyKey)
                .orElseThrow(() -> new BusinessRuleException("Refund review request could not be recorded."));
        if (!existing.ticketId().equals(ticketId)) {
            throw new BusinessRuleException("Idempotency-Key has already been used for another ticket.");
        }
        return existing;
    }

    private Approval get(String approvalId) {
        return approvals.findById(approvalId).orElseThrow(() -> new ResourceNotFoundException("Approval not found"));
    }
}
