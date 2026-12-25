package com.actionx.batch.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;

/**
 * Spring Batch JobExecutionListener for logging job lifecycle events and metrics.
 */
public class JobExecutionLoggingListener implements JobExecutionListener {
    private static final Logger log = LoggerFactory.getLogger(JobExecutionLoggingListener.class);

    @Override
    public void beforeJob(JobExecution jobExecution) {
        log.info("Starting Spring Batch Job: {} [ExecutionId={}] with parameters: {}",
                jobExecution.getJobInstance().getJobName(),
                jobExecution.getId(),
                jobExecution.getJobParameters());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        log.info("Finished Spring Batch Job: {} [ExecutionId={}] with Status: {} (ExitCode={})",
                jobExecution.getJobInstance().getJobName(),
                jobExecution.getId(),
                jobExecution.getStatus(),
                jobExecution.getExitStatus().getExitCode());
    }
}
