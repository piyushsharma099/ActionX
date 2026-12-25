package com.actionx.batch.processor;

import com.actionx.events.domain.CorporateActionEvent;
import com.actionx.events.domain.Priority;
import com.actionx.workqueue.domain.WorkQueueItem;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemProcessor;

/**
 * Spring Batch ItemProcessor for Deadline Monitoring.
 * 
 * Process:
 * - Scans active CorporateActionEvents for upcoming election/payment deadlines within 3 days.
 * - Creates a WorkQueueItem for operational staff to take priority action before market cut-off.
 */
public class DeadlineItemProcessor implements ItemProcessor<CorporateActionEvent, WorkQueueItem> {
    private static final Logger log = LoggerFactory.getLogger(DeadlineItemProcessor.class);

    @Override
    public WorkQueueItem process(CorporateActionEvent event) throws Exception {
        if (event == null || event.getEventRef() == null) {
            return null;
        }

        LocalDate today = LocalDate.now();
        LocalDate deadline = event.getElectionDeadline();

        if (deadline != null && !deadline.isBefore(today) && deadline.isBefore(today.plusDays(3))) {
            log.info("Upcoming election cut-off deadline detected for event {}: Deadline={}",
                    event.getEventRef(), deadline);

            return new WorkQueueItem(
                    "DEADLINE_EXPIRED_WARNING",
                    event.getEventRef(),
                    "Election cut-off deadline approaching on " + deadline + " for " + event.getSecurityName(),
                    Priority.CRITICAL,
                    "OPEN",
                    "supervisor"
            );
        }

        return null;
    }
}
