package com.trustdesk.ai;

import com.trustdesk.domain.KnowledgeDocument;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "mock", matchIfMissing = true)
public class MockSupportAiProvider implements SupportAiProvider {
    @Override
    public String draftReply(String ticketMessage, String customerName, List<KnowledgeDocument> evidence) {
        if (evidence.isEmpty()) {
            return "Hello " + customerName + ",\n\nI’m unable to confirm the applicable policy from the available knowledge base. "
                    + "I’m escalating this request to a support specialist rather than making an unsupported promise.";
        }
        KnowledgeDocument primary = evidence.get(0);
        String citations = evidence.stream().map(KnowledgeDocument::id).collect(Collectors.joining(", "));
        return "Hello " + customerName + ",\n\nThanks for contacting support. I reviewed the available guidance: "
                + primary.title() + ". " + primary.body()
                + "\n\nA support specialist can review the next step if you would like us to proceed. "
                + "This message is a draft and no account or payment action has been performed.\n\n"
                + "References: " + citations;
    }
}
