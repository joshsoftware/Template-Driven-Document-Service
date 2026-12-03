package com.joshsoftware.templateDrivenDocumentService.scheduler;

import com.joshsoftware.templateDrivenDocumentService.service.DocumentExpiryService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DocumentExpirySchedulerTest {

    private final DocumentExpiryService service = mock(DocumentExpiryService.class);
    private final DocumentExpiryScheduler scheduler = new DocumentExpiryScheduler(service);

    @Test
    void runsTheSweep() {
        scheduler.markExpiredJobs();

        verify(service).markExpiredJobs();
    }

    // A failed run is logged, not thrown into the scheduler thread; the next run retries
    @Test
    void failedSweepDoesNotThrow() {
        when(service.markExpiredJobs()).thenThrow(new IllegalStateException("db down"));

        assertThatCode(scheduler::markExpiredJobs).doesNotThrowAnyException();
    }
}
