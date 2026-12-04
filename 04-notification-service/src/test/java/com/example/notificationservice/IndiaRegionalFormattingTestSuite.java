package com.example.notificationservice;

import com.example.notificationservice.client.AccountServiceClient;
import com.example.notificationservice.client.AuthServiceClient;
import com.example.notificationservice.client.ProfileServiceClient;
import com.example.notificationservice.event.FundsTransferredEvent;
import com.example.notificationservice.job.DailyBalanceSummaryJob;
import com.example.notificationservice.repository.NotificationRecordRepository;
import com.example.notificationservice.service.NotificationProviderService;
import com.example.notificationservice.service.TransactionAlertListener;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IndiaRegionalFormattingTestSuite {

    @Test
    void dailySummaryFormatsBalanceAsIndianRupeesAndFiresAtEightIst() {
        ProfileServiceClient profile = mock(ProfileServiceClient.class);
        AccountServiceClient account = mock(AccountServiceClient.class);
        NotificationProviderService provider = mock(NotificationProviderService.class);
        NotificationRecordRepository records = mock(NotificationRecordRepository.class);
        Clock clock = Clock.fixed(Instant.parse("2024-01-15T02:30:00Z"), ZoneOffset.UTC);

        when(profile.getAllUsersForDailySummary()).thenReturn(List.of(
                new ProfileServiceClient.UserPreferenceResponse(
                        1L, new BigDecimal("100.00"), true, 8, "Asia/Kolkata", "india@example.com")));
        when(account.getAggregateBalancesBatch(List.of(1L))).thenReturn(List.of(
                new AccountServiceClient.UserAggregateBalanceResponse(1L, new BigDecimal("1234567.89"))));
        when(provider.dispatchEmail(anyString(), anyString(), anyString())).thenReturn(true);

        new DailyBalanceSummaryJob(profile, account, provider, records, clock).processDailySummaries();

        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(provider).dispatchEmail(eq("india@example.com"), anyString(), body.capture());
        assertThat(body.getValue()).contains("\u20B912,34,567.89");
    }

    @Test
    void dailySummaryDoesNotFireAtEightThirtyIst() {
        ProfileServiceClient profile = mock(ProfileServiceClient.class);
        AccountServiceClient account = mock(AccountServiceClient.class);
        NotificationProviderService provider = mock(NotificationProviderService.class);
        NotificationRecordRepository records = mock(NotificationRecordRepository.class);
        Clock clock = Clock.fixed(Instant.parse("2024-01-15T03:00:00Z"), ZoneOffset.UTC);

        when(profile.getAllUsersForDailySummary()).thenReturn(List.of(
                new ProfileServiceClient.UserPreferenceResponse(
                        1L, new BigDecimal("100.00"), true, 8, "Asia/Kolkata", "india@example.com")));

        new DailyBalanceSummaryJob(profile, account, provider, records, clock).processDailySummaries();

        verify(provider, never()).dispatchEmail(anyString(), anyString(), anyString());
    }

    @Test
    void transactionAlertFormatsAmountAsIndianRupees() {
        ProfileServiceClient profile = mock(ProfileServiceClient.class);
        AccountServiceClient account = mock(AccountServiceClient.class);
        AuthServiceClient auth = mock(AuthServiceClient.class);
        NotificationProviderService provider = mock(NotificationProviderService.class);
        NotificationRecordRepository records = mock(NotificationRecordRepository.class);
        when(profile.getUserPreferences(1L)).thenReturn(
                new ProfileServiceClient.UserPreferenceResponse(
                        1L, new BigDecimal("100.00"), false, 8, "Asia/Kolkata", "india@example.com"));
        when(provider.dispatchEmail(anyString(), anyString(), anyString())).thenReturn(true);

        TransactionAlertListener listener =
                new TransactionAlertListener(profile, account, auth, provider, records);
        listener.consumeTransferEvent(new FundsTransferredEvent(
                1L, 123456789L, 987654321L, new BigDecimal("123456.78"), UUID.randomUUID()));

        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(provider).dispatchEmail(eq("india@example.com"), anyString(), body.capture());
        assertThat(body.getValue()).contains("\u20B91,23,456.78");
    }
}
