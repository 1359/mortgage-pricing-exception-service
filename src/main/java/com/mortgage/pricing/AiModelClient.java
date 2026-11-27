package com.mortgage.pricing;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AiModelClient {

    private final RestClient restClient;
    private final String model;
    private final boolean enabled;

    public AiModelClient(
            @Value("${ai.ollama.url}") String baseUrl,
            @Value("${ai.ollama.model}") String model,
            @Value("${ai.enabled}") boolean enabled) {

        this.model = model;
        this.enabled = enabled;

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(120));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String generate(String prompt) {

        if (!enabled) {
            throw new IllegalStateException(
                    "AI assessment is disabled.");
        }

        OllamaResponse response = restClient.post()
                .uri("/api/generate")
                .body(new OllamaRequest(model, prompt, false))
                .retrieve()
                .body(OllamaResponse.class);

        if (response == null
                || response.response() == null
                || response.response().isBlank()) {

            throw new IllegalStateException(
                    "AI returned an empty response.");
        }

        return response.response();
    }

    private record OllamaRequest(
            String model,
            String prompt,
            boolean stream) {
    }

    private record OllamaResponse(
            String response) {
    }
}