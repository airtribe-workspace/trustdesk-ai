package com.trustdesk.service;

import com.trustdesk.domain.AuditTrace;
import com.trustdesk.repository.AuditTraceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
public class AuditService {
    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditTraceRepository traces;
    private final Clock clock;

    public AuditService(AuditTraceRepository traces, Clock clock) {
        this.traces = traces;
        this.clock = clock;
    }

    public List<AuditTrace> findAll() {
        return traces.findAll();
    }

    public void record(String ticketId, String runType, List<String> documentIds, List<String> toolActions,
                       String guardrailResult, String finalStatus) {
        traces.save(UUID.randomUUID().toString(), ticketId, runType, documentIds, toolActions,
                guardrailResult, finalStatus, clock.instant());
        log.info("audit ticketId={} runType={} guardrail={} status={}", ticketId, runType, guardrailResult, finalStatus);
    }
}
