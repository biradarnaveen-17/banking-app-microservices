package com.example.transactionservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

class TransactionHelpServiceTest {

    private MockRestServiceServer server;
    private TransactionHelpService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        service = new TransactionHelpService(
                builder.build(),
                "https://integrate.api.nvidia.com/v1",
                "nvidia/nemotron-3.5-lightning-30b-a3b",
                "test-key");
    }

    @Test
    void sendsPromptToNvidiaAndReturnsAssistantContent() {
        server.expect(requestTo("https://integrate.api.nvidia.com/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(jsonPath("$.model").value("nvidia/nemotron-3.5-lightning-30b-a3b"))
                .andExpect(jsonPath("$.chat_template_kwargs.enable_thinking").value(false))
                .andExpect(jsonPath("$.messages[1].content").value("How do I pay another user?"))
                .andRespond(withSuccess(
                        """
                        {"choices":[{"message":{"content":"Use the recipient transfer option."}}]}
                        """,
                        MediaType.APPLICATION_JSON));

        assertThat(service.reply("How do I pay another user?"))
                .isEqualTo("Use the recipient transfer option.");
        server.verify();
    }

    @Test
    void reportsMissingKeyWithoutCallingProvider() {
        TransactionHelpService unconfigured = new TransactionHelpService(
                RestClient.builder().build(),
                "https://integrate.api.nvidia.com/v1",
                "nvidia/nemotron-3.5-lightning-30b-a3b",
                " ");

        assertThatThrownBy(() -> unconfigured.reply("How do I transfer?"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
        server.verify();
    }

    @Test
    void hidesProviderFailureDetails() {
        server.expect(requestTo("https://integrate.api.nvidia.com/v1/chat/completions"))
                .andRespond(withServerError().body("provider details and credentials"));

        assertThatThrownBy(() -> service.reply("How do I transfer?"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> {
                    ResponseStatusException responseError = (ResponseStatusException) error;
                    assertThat(responseError.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
                    assertThat(responseError.getReason())
                            .isEqualTo("Transaction help is temporarily unavailable. Please try again.");
                });
        server.verify();
    }
}
