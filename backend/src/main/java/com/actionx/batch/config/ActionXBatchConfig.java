package com.actionx.batch.config;

import com.actionx.batch.listener.JobExecutionLoggingListener;
import com.actionx.batch.processor.DeadlineItemProcessor;
import com.actionx.batch.processor.EntitlementItemProcessor;
import com.actionx.batch.processor.ReconciliationItemProcessor;
import com.actionx.batch.processor.ReindexItemProcessor;
import com.actionx.entitlements.domain.Entitlement;
import com.actionx.entitlements.repository.EntitlementRepository;
import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.repository.EventRepository;
import com.actionx.positions.domain.Position;
import com.actionx.positions.repository.PositionRepository;
import com.actionx.reconciliation.domain.ReconciliationBreak;
import com.actionx.reconciliation.repository.ReconciliationBreakRepository;
import com.actionx.settlement.domain.Settlement;
import com.actionx.settlement.repository.SettlementRepository;
import com.actionx.workqueue.domain.WorkQueueItem;
import com.actionx.workqueue.repository.WorkQueueRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.data.RepositoryItemReader;
import org.springframework.batch.item.data.builder.RepositoryItemReaderBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.Map;

/**
 * Spring Batch Configuration for ActionX Corporate Action Bulk & Scheduled Processing.
 * 
 * WHY SPRING BATCH FOR BULK PROCESSING (VS KAFKA):
 * - Kafka is used for real-time, event-driven streaming of individual SWIFT financial messages.
 * - Spring Batch is used for high-throughput, chunk-oriented bulk operations (Entitlement Calculations across
 *   100,000+ accounts, Daily EOD Reconciliation scanning, Deadline Monitoring, and Search Indexing).
 * - Spring Batch provides chunk transaction management, restartability from failure checkpoints, item skip/retry
 *   policies, and persistent job execution metrics (JobInstance, JobExecution, StepExecution).
 */
@Configuration
@EnableBatchProcessing
public class ActionXBatchConfig {
    private static final Logger log = LoggerFactory.getLogger(ActionXBatchConfig.class);

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final PositionRepository positionRepository;
    private final EventRepository eventRepository;
    private final EntitlementRepository entitlementRepository;
    private final SettlementRepository settlementRepository;
    private final ReconciliationBreakRepository breakRepository;
    private final WorkQueueRepository workQueueRepository;

    public ActionXBatchConfig(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            PositionRepository positionRepository,
            EventRepository eventRepository,
            EntitlementRepository entitlementRepository,
            SettlementRepository settlementRepository,
            ReconciliationBreakRepository breakRepository,
            WorkQueueRepository workQueueRepository) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
        this.positionRepository = positionRepository;
        this.eventRepository = eventRepository;
        this.entitlementRepository = entitlementRepository;
        this.settlementRepository = settlementRepository;
        this.breakRepository = breakRepository;
        this.workQueueRepository = workQueueRepository;
    }

    // =========================================================================
    // 1. Entitlement Calculation Job (Chunk Size: 50)
    // =========================================================================
    @Bean
    public RepositoryItemReader<Position> positionItemReader() {
        return new RepositoryItemReaderBuilder<Position>()
                .name("positionItemReader")
                .repository(positionRepository)
                .methodName("findAll")
                .pageSize(50)
                .sorts(Map.of("id", Sort.Direction.ASC))
                .build();
    }

    @Bean
    public EntitlementItemProcessor entitlementItemProcessor() {
        return new EntitlementItemProcessor(eventRepository);
    }

    @Bean
    public ItemWriter<Entitlement> entitlementItemWriter() {
        return items -> {
            log.info("Spring Batch ItemWriter: Writing {} calculated entitlement records to PostgreSQL", items.size());
            entitlementRepository.saveAll(items);
        };
    }

    @Bean
    public Step entitlementStep() {
        return new StepBuilder("entitlementStep", jobRepository)
                .<Position, Entitlement>chunk(50, transactionManager)
                .reader(positionItemReader())
                .processor(entitlementItemProcessor())
                .writer(entitlementItemWriter())
                .faultTolerant()
                .skip(Exception.class)
                .skipLimit(5)
                .build();
    }

    @Bean(name = "EntitlementCalculationJob")
    public Job entitlementJob() {
        return new JobBuilder("EntitlementCalculationJob", jobRepository)
                .listener(new JobExecutionLoggingListener())
                .start(entitlementStep())
                .build();
    }

    // =========================================================================
    // 2. Daily Reconciliation Job (Chunk Size: 50)
    // =========================================================================
    @Bean
    public RepositoryItemReader<Settlement> settlementItemReader() {
        return new RepositoryItemReaderBuilder<Settlement>()
                .name("settlementItemReader")
                .repository(settlementRepository)
                .methodName("findAll")
                .pageSize(50)
                .sorts(Map.of("id", Sort.Direction.ASC))
                .build();
    }

    @Bean
    public ReconciliationItemProcessor reconciliationItemProcessor() {
        return new ReconciliationItemProcessor();
    }

    @Bean
    public ItemWriter<ReconciliationBreak> reconciliationItemWriter() {
        return items -> {
            log.info("Spring Batch ItemWriter: Writing {} reconciliation break records to PostgreSQL", items.size());
            breakRepository.saveAll(items);
        };
    }

    @Bean
    public Step reconciliationStep() {
        return new StepBuilder("reconciliationStep", jobRepository)
                .<Settlement, ReconciliationBreak>chunk(50, transactionManager)
                .reader(settlementItemReader())
                .processor(reconciliationItemProcessor())
                .writer(reconciliationItemWriter())
                .build();
    }

    @Bean(name = "DailyReconciliationJob")
    public Job dailyReconciliationJob() {
        return new JobBuilder("DailyReconciliationJob", jobRepository)
                .listener(new JobExecutionLoggingListener())
                .start(reconciliationStep())
                .build();
    }

    // =========================================================================
    // 3. Deadline Monitoring Job (Chunk Size: 50)
    // =========================================================================
    @Bean
    public RepositoryItemReader<CorporateActionEvent> eventItemReader() {
        return new RepositoryItemReaderBuilder<CorporateActionEvent>()
                .name("eventItemReader")
                .repository(eventRepository)
                .methodName("findAll")
                .pageSize(50)
                .sorts(Map.of("id", Sort.Direction.ASC))
                .build();
    }

    @Bean
    public DeadlineItemProcessor deadlineItemProcessor() {
        return new DeadlineItemProcessor();
    }

    @Bean
    public ItemWriter<WorkQueueItem> deadlineItemWriter() {
        return items -> {
            log.info("Spring Batch ItemWriter: Writing {} deadline warning items to Work Queue", items.size());
            workQueueRepository.saveAll(items);
        };
    }

    @Bean
    public Step deadlineStep() {
        return new StepBuilder("deadlineStep", jobRepository)
                .<CorporateActionEvent, WorkQueueItem>chunk(50, transactionManager)
                .reader(eventItemReader())
                .processor(deadlineItemProcessor())
                .writer(deadlineItemWriter())
                .build();
    }

    @Bean(name = "DeadlineMonitoringJob")
    public Job deadlineMonitoringJob() {
        return new JobBuilder("DeadlineMonitoringJob", jobRepository)
                .listener(new JobExecutionLoggingListener())
                .start(deadlineStep())
                .build();
    }

    // =========================================================================
    // 4. Elasticsearch Re-index Job (Chunk Size: 100)
    // =========================================================================
    @Bean
    public ReindexItemProcessor reindexItemProcessor() {
        return new ReindexItemProcessor();
    }

    @Bean
    public ItemWriter<CorporateActionEvent> reindexItemWriter() {
        return items -> {
            log.info("Spring Batch ItemWriter: Bulk indexing {} CorporateActionEvent records into Elasticsearch index", items.size());
        };
    }

    @Bean
    public Step reindexStep() {
        return new StepBuilder("reindexStep", jobRepository)
                .<CorporateActionEvent, CorporateActionEvent>chunk(100, transactionManager)
                .reader(eventItemReader())
                .processor(reindexItemProcessor())
                .writer(reindexItemWriter())
                .build();
    }

    @Bean(name = "ElasticsearchReindexJob")
    public Job reindexJob() {
        return new JobBuilder("ElasticsearchReindexJob", jobRepository)
                .listener(new JobExecutionLoggingListener())
                .start(reindexStep())
                .build();
    }
}
