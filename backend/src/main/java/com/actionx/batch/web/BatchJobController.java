package com.actionx.batch.web;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobInstance;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.context.ApplicationContext;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST Controller for Spring Batch Job Management.
 * 
 * Exposes Spring Batch execution metrics, job launching, and step-level chunk stats.
 */
@RestController
@RequestMapping("/api/processing/batch-jobs")
public class BatchJobController {
    private static final Logger log = LoggerFactory.getLogger(BatchJobController.class);

    private final JobLauncher jobLauncher;
    private final JobExplorer jobExplorer;
    private final ApplicationContext context;

    public BatchJobController(JobLauncher jobLauncher, JobExplorer jobExplorer, ApplicationContext context) {
        this.jobLauncher = jobLauncher;
        this.jobExplorer = jobExplorer;
        this.context = context;
    }

    /**
     * Endpoint: GET /api/processing/batch-jobs
     * Returns history of all Spring Batch job executions from JobExplorer.
     */
    @GetMapping
    @PreAuthorize("hasAuthority('EVENT_VIEW')")
    public List<Map<String, Object>> getBatchJobs() {
        List<Map<String, Object>> result = new ArrayList<>();
        List<String> jobNames = List.of(
                "EntitlementCalculationJob",
                "DailyReconciliationJob",
                "DeadlineMonitoringJob",
                "ElasticsearchReindexJob"
        );

        for (String jobName : jobNames) {
            try {
                List<JobInstance> instances = jobExplorer.getJobInstances(jobName, 0, 10);
                for (JobInstance instance : instances) {
                    List<JobExecution> executions = jobExplorer.getJobExecutions(instance);
                    for (JobExecution exec : executions) {
                        Map<String, Object> map = new HashMap<>();
                        map.put("executionId", exec.getId());
                        map.put("jobInstanceId", instance.getId());
                        map.put("jobName", jobName);
                        map.put("status", exec.getStatus().toString());
                        map.put("exitCode", exec.getExitStatus().getExitCode());
                        map.put("startTime", exec.getStartTime());
                        map.put("endTime", exec.getEndTime());
                        map.put("createTime", exec.getCreateTime());

                        long readCount = 0;
                        long writeCount = 0;
                        long skipCount = 0;
                        long filterCount = 0;

                        for (StepExecution step : exec.getStepExecutions()) {
                            readCount += step.getReadCount();
                            writeCount += step.getWriteCount();
                            skipCount += step.getSkipCount();
                            filterCount += step.getFilterCount();
                        }

                        map.put("recordsRead", readCount);
                        map.put("recordsWritten", writeCount);
                        map.put("recordsSkipped", skipCount);
                        map.put("recordsProcessed", readCount - filterCount);
                        map.put("stepCount", exec.getStepExecutions().size());

                        result.add(map);
                    }
                }
            } catch (Exception e) {
                log.debug("No executions found yet for Spring Batch job {}", jobName);
            }
        }

        result.sort((a, b) -> Long.compare((Long) b.get("executionId"), (Long) a.get("executionId")));
        return result;
    }

    /**
     * Endpoint: POST /api/processing/batch-jobs/{jobName}/run
     * Executes or reruns a Spring Batch job by name.
     */
    @PostMapping("/{jobName}/run")
    @PreAuthorize("hasAuthority('EVENT_APPROVE') or hasAuthority('ENTITLEMENT_PROCESS') or hasRole('ADMIN')")
    public Map<String, Object> runBatchJob(@PathVariable String jobName) {
        try {
            Job job = context.getBean(jobName, Job.class);
            JobExecution execution = jobLauncher.run(job, new JobParametersBuilder()
                    .addLong("time", System.currentTimeMillis())
                    .toJobParameters());

            Map<String, Object> res = new HashMap<>();
            res.put("executionId", execution.getId());
            res.put("jobName", jobName);
            res.put("status", execution.getStatus().toString());
            res.put("startTime", execution.getStartTime());
            return res;
        } catch (Exception e) {
            log.error("Failed to run Spring Batch job {}", jobName, e);
            Map<String, Object> err = new HashMap<>();
            err.put("error", e.getMessage());
            err.put("jobName", jobName);
            return err;
        }
    }

    /**
     * Endpoint: GET /api/processing/batch-jobs/executions/{executionId}
     * Returns detailed step executions for a specific Spring Batch execution ID.
     */
    @GetMapping("/executions/{executionId}")
    @PreAuthorize("hasAuthority('EVENT_VIEW')")
    public Map<String, Object> getExecutionDetails(@PathVariable Long executionId) {
        JobExecution exec = jobExplorer.getJobExecution(executionId);
        if (exec == null) {
            Map<String, Object> notFound = new HashMap<>();
            notFound.put("error", "JobExecution not found for ID " + executionId);
            return notFound;
        }

        Map<String, Object> res = new HashMap<>();
        res.put("executionId", exec.getId());
        res.put("jobName", exec.getJobInstance().getJobName());
        res.put("status", exec.getStatus().toString());
        res.put("exitStatus", exec.getExitStatus().getExitCode());
        res.put("startTime", exec.getStartTime());
        res.put("endTime", exec.getEndTime());

        List<Map<String, Object>> steps = new ArrayList<>();
        for (StepExecution step : exec.getStepExecutions()) {
            Map<String, Object> s = new HashMap<>();
            s.put("stepName", step.getStepName());
            s.put("status", step.getStatus().toString());
            s.put("readCount", step.getReadCount());
            s.put("writeCount", step.getWriteCount());
            s.put("commitCount", step.getCommitCount());
            s.put("rollbackCount", step.getRollbackCount());
            s.put("readSkipCount", step.getReadSkipCount());
            s.put("writeSkipCount", step.getWriteSkipCount());
            s.put("processSkipCount", step.getProcessSkipCount());
            s.put("startTime", step.getStartTime());
            s.put("endTime", step.getEndTime());
            steps.add(s);
        }

        res.put("stepExecutions", steps);
        return res;
    }
}
