package com.trustdesk.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app")
public record TrustDeskProperties(
        @NotBlank String apiToken,
        @Valid @DefaultValue Refund refund,
        @Valid @DefaultValue Retrieval retrieval) {

    public record Refund(@Min(1) @DefaultValue("30") int windowDays) {}

    public record Retrieval(@Min(1) @DefaultValue("3") int maxDocuments) {}
}
