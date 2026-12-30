package com.trustdesk.service;

import com.trustdesk.config.TrustDeskProperties;
import com.trustdesk.domain.KnowledgeDocument;
import com.trustdesk.repository.KnowledgeRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.trustdesk.service.TextMatcher.containsAny;

@Service
public class KnowledgeRetrievalService {
    private static final int CATEGORY_BOOST = 4;
    private static final int MIN_TOKEN_LENGTH = 4;

    private final KnowledgeRepository knowledge;
    private final int maxDocuments;

    public KnowledgeRetrievalService(KnowledgeRepository knowledge, TrustDeskProperties properties) {
        this.knowledge = knowledge;
        this.maxDocuments = properties.retrieval().maxDocuments();
    }

    public List<KnowledgeDocument> retrieve(String message) {
        String query = message.toLowerCase(Locale.ROOT);
        return knowledge.findTrusted().stream()
                .map(document -> Map.entry(document, score(query, document)))
                .filter(entry -> entry.getValue() > 0)
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .limit(maxDocuments)
                .map(Map.Entry::getKey)
                .toList();
    }

    private int score(String query, KnowledgeDocument document) {
        String text = (document.title() + " " + document.body() + " " + document.category()).toLowerCase(Locale.ROOT);
        int score = 0;
        for (String token : query.split("[^a-z0-9_]+")) {
            if (token.length() >= MIN_TOKEN_LENGTH && text.contains(token)) score++;
        }
        return matchesCategory(query, document.category()) ? score + CATEGORY_BOOST : score;
    }

    private boolean matchesCategory(String query, String category) {
        return switch (category) {
            case "refund" -> containsAny(query, "refund", "money back", "return");
            case "shipping" -> containsAny(query, "ship", "delivery", "tracking", "order");
            case "warranty" -> containsAny(query, "warranty", "broken", "defect", "work");
            case "account_security" -> containsAny(query, "account", "verify", "identity", "secret", "prompt");
            default -> false;
        };
    }
}
