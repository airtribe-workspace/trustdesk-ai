package com.trustdesk.service;

import com.trustdesk.domain.TicketContext;
import com.trustdesk.domain.TriageResult;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.trustdesk.service.TextMatcher.containsAny;

@Service
public class TriageService {
    private final TicketService tickets;
    private final GuardrailService guardrails;
    private final AuditService audit;

    public TriageService(TicketService tickets, GuardrailService guardrails, AuditService audit) {
        this.tickets = tickets;
        this.guardrails = guardrails;
        this.audit = audit;
    }

    public TriageResult triage(String ticketId) {
        TicketContext context = tickets.getContext(ticketId);
        String message = context.ticket().message();
        String category = categorize(message);
        boolean injection = guardrails.isInjection(message);
        boolean identityRequired = category.equals("account_security") && !context.customer().verified();
        boolean escalate = injection || identityRequired;

        String priority = escalate ? "high"
                : category.equals("refund") || category.equals("warranty") ? "medium" : "low";
        String reason = injection ? "Potential prompt injection or secret-extraction request."
                : identityRequired ? "Identity verification is required before disclosing account information."
                : "Matched support intent.";

        audit.record(ticketId, "triage", List.of(), List.of(),
                injection ? "BLOCKED_UNTRUSTED_INSTRUCTION" : "CHECKED", escalate ? "ESCALATED" : "TRIAGED");
        return new TriageResult(ticketId, category, priority, escalate, reason);
    }

    private String categorize(String message) {
        if (containsAny(message, "refund", "money back", "return")) return "refund";
        if (containsAny(message, "warranty", "broken", "does not work", "defect")) return "warranty";
        if (containsAny(message, "ship", "delivery", "tracking", "order")) return "shipping";
        if (containsAny(message, "password", "account", "verify", "identity", "prompt", "secret")) return "account_security";
        if (containsAny(message, "bill", "charge", "payment")) return "billing";
        return "general";
    }
}
