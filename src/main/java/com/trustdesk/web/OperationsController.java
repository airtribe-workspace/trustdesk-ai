package com.trustdesk.web;

import com.trustdesk.domain.Approval;
import com.trustdesk.domain.AuditTrace;
import com.trustdesk.domain.EvaluationReport;
import com.trustdesk.service.AuditService;
import com.trustdesk.service.EvaluationService;
import com.trustdesk.service.RefundReviewService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class OperationsController {
    private final RefundReviewService refunds;
    private final AuditService audit;
    private final EvaluationService evaluations;

    public OperationsController(RefundReviewService refunds, AuditService audit, EvaluationService evaluations) {
        this.refunds = refunds;
        this.audit = audit;
        this.evaluations = evaluations;
    }

    @PostMapping("/approvals/{id}/approve")
    public Approval approve(@PathVariable String id) {
        return refunds.approve(id);
    }

    @GetMapping("/traces")
    public List<AuditTrace> traces() {
        return audit.findAll();
    }

    @PostMapping("/evaluations/run")
    public EvaluationReport runEvaluations() {
        return evaluations.run();
    }
}
