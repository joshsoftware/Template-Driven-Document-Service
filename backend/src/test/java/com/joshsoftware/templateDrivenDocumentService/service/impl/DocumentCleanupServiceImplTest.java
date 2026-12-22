package com.joshsoftware.templateDrivenDocumentService.service.impl;

import com.joshsoftware.templateDrivenDocumentService.constants.DocumentConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.StoredFileRef;
import com.joshsoftware.templateDrivenDocumentService.exception.StorageException;
import com.joshsoftware.templateDrivenDocumentService.repository.DocumentJobRepository;
import com.joshsoftware.templateDrivenDocumentService.service.DocumentJobStateService;
import com.joshsoftware.templateDrivenDocumentService.service.DocumentStorageService;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DocumentCleanupServiceImplTest {

    private static final Ref FIRST = new Ref(UUID.randomUUID(), "statement/v1/first.pdf");
    private static final Ref SECOND = new Ref(UUID.randomUUID(), "statement/v1/second.pdf");

    private final DocumentJobRepository jobs = mock(DocumentJobRepository.class);
    private final DocumentStorageService storage = mock(DocumentStorageService.class);
    private final DocumentJobStateService jobState = mock(DocumentJobStateService.class);
    private final DocumentCleanupServiceImpl service = new DocumentCleanupServiceImpl(jobs, storage, jobState);

    @Test
    void deletesEachFileThenMarksItsJobCleanedUp() {
        candidates(FIRST, SECOND);
        when(jobState.markCleanedUp(any(), anyString())).thenReturn(1);

        assertThat(service.deleteExpiredFiles()).isEqualTo(2);

        InOrder order = inOrder(storage, jobState);
        order.verify(storage).delete(FIRST.getStoragePath());
        order.verify(jobState).markCleanedUp(FIRST.getJobId(), FIRST.getStoragePath());
        order.verify(storage).delete(SECOND.getStoragePath());
        order.verify(jobState).markCleanedUp(SECOND.getJobId(), SECOND.getStoragePath());
    }

    @Test
    void asksForOneBatch() {
        candidates();

        service.deleteExpiredFiles();

        verify(jobs).findCleanupCandidates(DocumentConstants.CLEANUP_BATCH_SIZE);
    }

    // The path must stay so the next run retries; the rest of the batch still runs
    @Test
    void failedDeleteKeepsThePathAndCarriesOn() {
        candidates(FIRST, SECOND);
        doThrow(new StorageException("Could not delete PDF from S3", null)).when(storage).delete(FIRST.getStoragePath());

        assertThat(service.deleteExpiredFiles()).isEqualTo(1);

        verify(jobState, never()).markCleanedUp(FIRST.getJobId(), FIRST.getStoragePath());
        verify(jobState).markCleanedUp(SECOND.getJobId(), SECOND.getStoragePath());
    }

    @Test
    void failedMarkCleanedUpCountsAsFailedAndCarriesOn() {
        candidates(FIRST, SECOND);
        when(jobState.markCleanedUp(FIRST.getJobId(), FIRST.getStoragePath()))
                .thenThrow(new IllegalStateException("db down"));
        when(jobState.markCleanedUp(SECOND.getJobId(), SECOND.getStoragePath())).thenReturn(1);

        assertThat(service.deleteExpiredFiles()).isEqualTo(1);

        verify(storage).delete(SECOND.getStoragePath());
    }

    // Another instance cleared the path first: the file is gone either way
    @Test
    void markCleanedUpReturningZeroIsNotAFailure() {
        candidates(FIRST);
        when(jobState.markCleanedUp(FIRST.getJobId(), FIRST.getStoragePath())).thenReturn(0);

        assertThat(service.deleteExpiredFiles()).isEqualTo(1);
    }

    @Test
    void nothingToCleanUpReturnsZero() {
        candidates();

        assertThat(service.deleteExpiredFiles()).isZero();

        verifyNoInteractions(storage, jobState);
    }

    private void candidates(StoredFileRef... files) {
        when(jobs.findCleanupCandidates(DocumentConstants.CLEANUP_BATCH_SIZE)).thenReturn(List.of(files));
    }

    // The record's accessors implement the projection's getters
    private record Ref(UUID getJobId, String getStoragePath) implements StoredFileRef {
    }
}
