package com.joshsoftware.templateDrivenDocumentService.service.impl;

import com.joshsoftware.templateDrivenDocumentService.constants.DocumentConstants;
import com.joshsoftware.templateDrivenDocumentService.repository.DocumentJobRepository;
import com.joshsoftware.templateDrivenDocumentService.service.DocumentExpiryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

// Not @Audit: that writes one row for one job, this marks a batch; the query writes each job's EXPIRE row itself
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentExpiryServiceImpl implements DocumentExpiryService {

    private final DocumentJobRepository documentJobRepository;
    private final Clock clock;

    @Override
    @Transactional
    public int markExpiredJobs() {
        long start = System.currentTimeMillis();
        int marked = documentJobRepository.markExpired(now(), DocumentConstants.EXPIRY_SWEEP_BATCH_SIZE);
        // Logged only when something changed, so an idle sweep adds no line every minute
        if (marked > 0) {
            log.info("[DocumentExpiryServiceImpl#markExpiredJobs] marked expired count={} durationMs={}",
                    marked, System.currentTimeMillis() - start);
        }
        return marked;
    }

    // Timestamp columns are TIMESTAMPTZ written as UTC (hibernate.jdbc.time_zone)
    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
    }
}
