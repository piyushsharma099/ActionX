package com.actionx.workqueue.domain;

import com.actionx.common.domain.BaseEntity;
import com.actionx.events.domain.Priority;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "work_queue_items")
public class WorkQueueItem extends BaseEntity {
    private String itemType;
    private String entityRef;
    private String title;
    @Enumerated(EnumType.STRING)
    private Priority priority;
    private String status;
    private String assignedTo;

    protected WorkQueueItem() {}
    public WorkQueueItem(String itemType, String entityRef, String title, Priority priority, String status, String assignedTo) {
        this.itemType = itemType;
        this.entityRef = entityRef;
        this.title = title;
        this.priority = priority;
        this.status = status;
        this.assignedTo = assignedTo;
    }
    public String getItemType() { return itemType; }
    public String getEntityRef() { return entityRef; }
    public String getTitle() { return title; }
    public Priority getPriority() { return priority; }
    public String getStatus() { return status; }
    public String getAssignedTo() { return assignedTo; }
    public void assign(String user) { this.assignedTo = user; }
    public void updateStatus(String status) { this.status = status; }
}
