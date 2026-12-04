package com.example.transactionservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class TransactionHelpService {

    private static final String SYSTEM_PROMPT = """
            You are the transaction-help assistant for a banking demo application.
            Explain how to use the app's transfer screens and explain statuses in plain language.
            The app supports transfers between the user's own accounts, transfers to another
            platform user by account number, and simulated external wire submissions. Both parties
            need approved KYC for a transfer to another platform user. Do not claim that external
            wires connect to a real bank or that demo funds are real money.
            Never ask for passwords, verification codes, full account numbers, card numbers, or
            other secrets. Never initiate, approve, or submit a transfer; direct the user to the
            app's transfer form, where they can review and confirm it themselves. Do not provide
            personalized financial, investment, tax, or legal advice. If asked about unrelated
            topics, briefly redirect to transaction help.
            """;

    private final RestClient restClient;
    private final String baseUrl;
    private final String model;
    private final String apiKey;

    public TransactionHelpService(
            RestClient restClient,
            @Value("${application.nvidia.base-url:https://integrate.api.nvidia.com/v1}") String baseUrl,
            @Value("${application.nvidia.model:nvidia/nemotron-3.5-lightning-30b-a3b}") String model,
            @Value("${application.nvidia.api-key:}") String apiKey) {
        this.restClient = restClient;
        this.baseUrl = baseUrl;
        this.model = model;
        this.apiKey = apiKey;
    }

    public String reply(String question) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Transaction help is not configured. Set NVIDIA_API_KEY in the backend environment.");
        }

        Map<String, Object> request = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT),
                        Map.of("role", "user", "content", question)),
                "chat_template_kwargs", Map.of("enable_thinking", false),
                "max_tokens", 400,
                "temperature", 0.3);

        try {
            JsonNode response = restClient.post()
                    .uri(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .body(request)
                    .retrieve()
                    .body(JsonNode.class);
            JsonNode content = response == null ? null : response.path("choices").path(0).path("message").path("content");
            if (content == null || !content.isTextual() || content.asText().isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY, "The transaction-help provider returned an empty response.");
            }
            return content.asText();
        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Transaction help is temporarily unavailable. Please try again.");
        }
    }
}
