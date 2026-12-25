package com.actionx.workqueue;

import com.actionx.audit.service.AuditService;
import com.actionx.workqueue.domain.WorkQueueItem;
import com.actionx.workqueue.repository.WorkQueueRepository;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * =====================================================================================
 * ActionX Work Queue Exceptions Controller
 * =====================================================================================
 * Manages operational exception work items, assignment to operators, and status resolution.
 * =====================================================================================
 */
@RestController
@RequestMapping("/api/work-queue")
public class WorkQueueController {

    private static final Logger log = LoggerFactory.getLogger(WorkQueueController.class);

    private final WorkQueueRepository workQueue;
    private final AuditService audit;

    public WorkQueueController(WorkQueueRepository workQueue, AuditService audit) {
        this.workQueue = workQueue;
        this.audit = audit;
    }

    /**
     * Lists all operational work queue items.
     */
    @GetMapping
    @PreAuthorize("hasAuthority('EVENT_VIEW')")
    List<WorkQueueItem> items() {
        long start = System.currentTimeMillis();
        log.info("[WorkQueueController] Fetching all work queue items");
        List<WorkQueueItem> list = workQueue.findAll();
        log.info("[WorkQueueController] Fetched {} work items in {} ms", list.size(), System.currentTimeMillis() - start);
        return list;
    }

    /**
     * Assigns a work queue item to a specified operator username.
     */
    @PutMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('EVENT_EDIT')")
    WorkQueueItem assign(@PathVariable UUID id, @RequestBody AssignPayload payload) {
        log.info("[WorkQueueController] Assigning work item {} to user '{}'", id, payload.assignedTo());
        WorkQueueItem item = workQueue.findById(id).orElseThrow();
        item.assign(payload.assignedTo());
        audit.record("WORK_QUEUE", id.toString(), "WORK_ITEM_ASSIGNED", null, payload.assignedTo(), "Work item assigned", "workqueue-service");
        return workQueue.save(item);
    }

    /**
     * Updates the resolution status of a work queue item.
     */
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('EVENT_EDIT')")
    WorkQueueItem updateStatus(@PathVariable UUID id, @RequestBody StatusPayload payload) {
        log.info("[WorkQueueController] Updating work item {} status to '{}'", id, payload.status());
        WorkQueueItem item = workQueue.findById(id).orElseThrow();
        String oldStatus = item.getStatus();
        item.updateStatus(payload.status());
        audit.record("WORK_QUEUE", id.toString(), "WORK_ITEM_STATUS_UPDATED", oldStatus, payload.status(), "Work item status transition", "workqueue-service");
        return workQueue.save(item);
    }

    public record AssignPayload(String assignedTo) {}
    public record StatusPayload(String status) {}
}
