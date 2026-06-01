package com.scoreverse.media.application;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class MediaAsyncProcessor {

    private static final Logger log = LoggerFactory.getLogger(MediaAsyncProcessor.class);

    private final MediaJobExecutor jobExecutor;

    public MediaAsyncProcessor(MediaJobExecutor jobExecutor) {
        this.jobExecutor = jobExecutor;
    }

    @Async("mediaTaskExecutor")
    public void processPdfPreviewJob(UUID jobId) {
        try {
            jobExecutor.runPdfPreviewJob(jobId);
        } catch (Exception e) {
            log.error("PDF preview job {} failed", jobId, e);
            try {
                jobExecutor.markJobFailed(jobId, e.getMessage());
            } catch (Exception ex) {
                log.error("Failed to mark job {} as failed", jobId, ex);
            }
        }
    }

    @Async("mediaTaskExecutor")
    public void processAudioPreviewTrimJob(UUID jobId) {
        try {
            jobExecutor.runAudioPreviewTrimJob(jobId);
        } catch (Exception e) {
            log.error("Audio preview trim job {} failed", jobId, e);
            try {
                jobExecutor.markJobFailed(jobId, e.getMessage());
            } catch (Exception ex) {
                log.error("Failed to mark job {} as failed", jobId, ex);
            }
        }
    }
}
