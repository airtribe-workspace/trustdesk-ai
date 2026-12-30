package com.trustdesk.domain;

import java.util.List;

public record DraftResult(String draftId, String ticketId, String body, List<String> citations, boolean escalated) {}
