package vn.homecare.identity.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.common.storage.FileStorageService;
import vn.homecare.identity.config.IdentityProperties;
import vn.homecare.identity.dto.response.DataExportResponse;
import vn.homecare.identity.entity.Account;
import vn.homecare.identity.entity.DataExportRequest;
import vn.homecare.identity.repository.DataExportRequestRepository;
import vn.homecare.identity.service.AccountService;

/** US-14-004: a presigned download link of "Tải dữ liệu của tôi" lives at most 5 minutes. */
class DataExportLinkTest {

    @Test
    @DisplayName("TC-US-14-004-2: link tải dữ liệu là presigned ≤ 5 phút, file vẫn còn tới hạn 7 ngày")
    void presignedLinkIsShortLived() {
        Instant now = Instant.parse("2026-12-01T00:00:00Z");
        DataExportRequestRepository exports = mock(DataExportRequestRepository.class);
        AccountService accounts = mock(AccountService.class);
        FileStorageService storage = mock(FileStorageService.class);
        IdentityProperties properties = mock(IdentityProperties.class);
        when(properties.export()).thenReturn(new IdentityProperties.Export("private", Duration.ofDays(7)));
        Account account = mock(Account.class);
        UUID accountId = UUID.randomUUID();
        when(account.getId()).thenReturn(accountId);
        when(accounts.resolveCurrent(any())).thenReturn(account);
        DataExportRequest ready = new DataExportRequest(accountId);
        ready.ready("exports/" + accountId + ".zip", now.plus(Duration.ofDays(7)));
        when(exports.findFirstByAccountIdOrderByCreatedAtDesc(accountId)).thenReturn(Optional.of(ready));
        when(storage.presignedGetUrl(any(), any(), any())).thenReturn("https://storage.test/link");

        DataExportServiceImpl service = new DataExportServiceImpl(
                exports,
                null,
                null,
                null,
                null,
                accounts,
                null,
                storage,
                null,
                null,
                null,
                properties,
                Clock.fixed(now, ZoneOffset.UTC));
        DataExportResponse response = service.latest(mock(Jwt.class));

        ArgumentCaptor<Duration> validity = ArgumentCaptor.forClass(Duration.class);
        verify(storage).presignedGetUrl(eq("private"), eq("exports/" + accountId + ".zip"), validity.capture());
        assertThat(validity.getValue()).isEqualTo(Duration.ofMinutes(5));
        assertThat(response.downloadUrl()).isEqualTo("https://storage.test/link");
        assertThat(response.expiresAt()).isEqualTo(now.plus(Duration.ofDays(7)));
    }
}
