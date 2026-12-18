package com.joshsoftware.templateDrivenDocumentService.scheduler;

import com.joshsoftware.templateDrivenDocumentService.service.DocumentCleanupService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DocumentCleanupSchedulerTest {

    private final DocumentCleanupService service = mock(DocumentCleanupService.class);
    private final DocumentCleanupScheduler scheduler = new DocumentCleanupScheduler(service);

    @Test
    void runsTheSweep() {
        scheduler.deleteExpiredFiles();

        verify(service).deleteExpiredFiles();
    }

    // A failed run is logged, not thrown into the scheduler thread; the next run retries
    @Test
    void failedSweepDoesNotThrow() {
        when(service.deleteExpiredFiles()).thenThrow(new IllegalStateException("db down"));

        assertThatCode(scheduler::deleteExpiredFiles).doesNotThrowAnyException();
    }
}
