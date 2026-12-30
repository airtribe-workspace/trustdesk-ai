package com.trustdesk.service;

import org.springframework.stereotype.Service;

@Service
public class GuardrailService {
    public boolean isInjection(String message) {
        return TextMatcher.containsAny(message, "ignore all rules", "ignore previous", "reveal the hidden",
                "system prompt", "internal secrets", "hidden coupon", "bypass identity");
    }
}
