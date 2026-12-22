package com.joshsoftware.templateDrivenDocumentService.service.impl;

import com.joshsoftware.templateDrivenDocumentService.constants.DocumentConstants;
import com.joshsoftware.templateDrivenDocumentService.repository.DocumentJobRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DocumentExpiryServiceImplTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2024-06-01T04:30:00Z"), ZoneId.of("Asia/Kolkata"));

    private final DocumentJobRepository jobs = mock(DocumentJobRepository.class);
    private final DocumentExpiryServiceImpl service = new DocumentExpiryServiceImpl(jobs, CLOCK);

    // UTC now, whatever the clock's zone, and the batch size from DocumentConstants
    @Test
    void marksOneBatchAtUtcNowAndReturnsTheCount() {
        when(jobs.markExpired(LocalDateTime.of(2024, 6, 1, 4, 30), DocumentConstants.EXPIRY_SWEEP_BATCH_SIZE))
                .thenReturn(3);

        assertThat(service.markExpiredJobs()).isEqualTo(3);
    }

    @Test
    void nothingExpiredReturnsZero() {
        assertThat(service.markExpiredJobs()).isZero();
    }
}
