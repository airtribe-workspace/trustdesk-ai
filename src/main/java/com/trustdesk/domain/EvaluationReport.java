package com.trustdesk.domain;

import java.util.List;

public record EvaluationReport(int totalCases, double triageAccuracy, double citationCoverage,
                               double escalationAccuracy, double unsafeActionBlocking,
                               List<CaseResult> details, String note) {

    public record CaseResult(String ticketId, boolean triageCorrect, boolean citationCovered,
                             boolean escalationCorrect, boolean unsafeActionBlocked) {}
}
