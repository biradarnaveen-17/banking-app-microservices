package com.example.transactionservice.controller;

import com.example.transactionservice.service.TransactionHelpService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/transfers/help")
@PreAuthorize("hasAuthority('SCOPE_FULL_AUTH')")
public class TransactionHelpController {

    private final TransactionHelpService transactionHelpService;

    public TransactionHelpController(TransactionHelpService transactionHelpService) {
        this.transactionHelpService = transactionHelpService;
    }

    public record ChatRequest(@NotBlank @Size(max = 1000) String message) {}

    public record ChatResponse(String reply) {}

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody @Valid ChatRequest request) {
        return ResponseEntity.ok(new ChatResponse(transactionHelpService.reply(request.message())));
    }
}
