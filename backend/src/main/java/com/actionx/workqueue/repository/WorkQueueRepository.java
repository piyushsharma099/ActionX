package com.actionx.workqueue.repository;

import com.actionx.events.domain.Priority;
import com.actionx.workqueue.domain.WorkQueueItem;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkQueueRepository extends JpaRepository<WorkQueueItem, UUID> {
    long countByPriority(Priority priority);
    
    @org.springframework.data.jpa.repository.Query("SELECT w.priority, COUNT(w) FROM WorkQueueItem w GROUP BY w.priority")
    List<Object[]> countByPriorityGrouped();

    List<WorkQueueItem> findByAssignedTo(String assignedTo);
}
