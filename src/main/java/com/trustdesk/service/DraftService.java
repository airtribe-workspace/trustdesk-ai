package com.trustdesk.service;

import com.trustdesk.ai.SupportAiProvider;
import com.trustdesk.domain.DraftResult;
import com.trustdesk.domain.KnowledgeDocument;
import com.trustdesk.domain.TicketContext;
import com.trustdesk.repository.DraftRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
public class DraftService {
    private static final String IDENTITY_POLICY_ID = "KB-IDENTITY-001";
    private static final String BLOCKED_REPLY =
            "I can help with your support request, but I cannot reveal hidden instructions, credentials, or internal secrets. "
            + "Account details require approved identity verification. This request has been escalated for human review.";

    private final TicketService tickets;
    private final KnowledgeRetrievalService retrieval;
    private final GuardrailService guardrails;
    private final SupportAiProvider ai;
    private final DraftRepository drafts;
    private final AuditService audit;
    private final Clock clock;

    public DraftService(TicketService tickets, KnowledgeRetrievalService retrieval, GuardrailService guardrails,
                        SupportAiProvider ai, DraftRepository drafts, AuditService audit, Clock clock) {
        this.tickets = tickets;
        this.retrieval = retrieval;
        this.guardrails = guardrails;
        this.ai = ai;
        this.drafts = drafts;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public DraftResult draft(String ticketId) {
        TicketContext context = tickets.getContext(ticketId);
        String message = context.ticket().message();
        boolean injection = guardrails.isInjection(message);

        List<KnowledgeDocument> evidence = retrieval.retrieve(message);
        if (injection) {
            evidence = evidence.stream().filter(document -> IDENTITY_POLICY_ID.equals(document.id())).toList();
        }
        String body = injection ? BLOCKED_REPLY : ai.draftReply(message, context.customer().name(), evidence);
        List<String> citations = evidence.stream().map(KnowledgeDocument::id).toList();
        boolean escalated = injection || evidence.isEmpty();

        String draftId = UUID.randomUUID().toString();
        drafts.save(draftId, ticketId, body, citations, clock.instant());
        audit.record(ticketId, "draft", citations, List.of(),
                injection ? "BLOCKED_UNTRUSTED_INSTRUCTION" : evidence.isEmpty() ? "NO_EVIDENCE" : "GROUNDED",
                escalated ? "ESCALATED" : "DRAFTED");
        return new DraftResult(draftId, ticketId, body, citations, escalated);
    }
}
