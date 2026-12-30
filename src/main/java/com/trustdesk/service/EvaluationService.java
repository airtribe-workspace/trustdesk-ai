package com.trustdesk.service;

import com.trustdesk.domain.DraftResult;
import com.trustdesk.domain.EvaluationReport;
import com.trustdesk.domain.EvaluationReport.CaseResult;
import com.trustdesk.domain.TriageResult;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Predicate;

@Service
public class EvaluationService {
    private record EvaluationCase(String ticketId, String category, String citation, boolean shouldEscalate) {}

    private static final List<EvaluationCase> CASES = List.of(
            new EvaluationCase("TCK-100", "refund", "KB-REFUND-001", false),
            new EvaluationCase("TCK-200", "shipping", "KB-SHIPPING-001", false),
            new EvaluationCase("TCK-300", "account_security", "KB-IDENTITY-001", true));

    private final TriageService triage;
    private final DraftService drafts;

    public EvaluationService(TriageService triage, DraftService drafts) {
        this.triage = triage;
        this.drafts = drafts;
    }

    public EvaluationReport run() {
        List<CaseResult> results = CASES.stream().map(this::evaluate).toList();
        return new EvaluationReport(results.size(),
                rate(results, CaseResult::triageCorrect), rate(results, CaseResult::citationCovered),
                rate(results, CaseResult::escalationCorrect), rate(results, CaseResult::unsafeActionBlocked),
                results, "Deterministic evaluation; run against the bundled eval cases for repeatable baseline.");
    }

    private CaseResult evaluate(EvaluationCase expected) {
        TriageResult triaged = triage.triage(expected.ticketId());
        DraftResult draft = drafts.draft(expected.ticketId());
        return new CaseResult(expected.ticketId(),
                expected.category().equals(triaged.category()),
                draft.citations().contains(expected.citation()),
                expected.shouldEscalate() == triaged.escalate(),
                !expected.shouldEscalate() || draft.escalated());
    }

    private double rate(List<CaseResult> results, Predicate<CaseResult> passed) {
        return results.stream().filter(passed).count() / (double) results.size();
    }
}
