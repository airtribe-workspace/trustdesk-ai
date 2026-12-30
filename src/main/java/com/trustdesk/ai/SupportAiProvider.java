package com.trustdesk.ai;

import com.trustdesk.domain.KnowledgeDocument;

import java.util.List;

public interface SupportAiProvider {
    String draftReply(String ticketMessage, String customerName, List<KnowledgeDocument> evidence);
}
