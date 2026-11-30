
package com.infrastructure.monitoring;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "issue_status_history")
public class IssueStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long issueId;

    private String previousStatus;

    private String newStatus;

    private Long changedByAdminId;

    private String changedByAdminName;

    private LocalDateTime changedAt;

    public IssueStatusHistory() {
    }

    public IssueStatusHistory(
            Long issueId,
            String previousStatus,
            String newStatus,
            Long changedByAdminId,
            String changedByAdminName) {

        this.issueId = issueId;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.changedByAdminId = changedByAdminId;
        this.changedByAdminName = changedByAdminName;
        this.changedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getIssueId() { return issueId; }
    public String getPreviousStatus() { return previousStatus; }
    public String getNewStatus() { return newStatus; }
    public Long getChangedByAdminId() { return changedByAdminId; }
    public String getChangedByAdminName() { return changedByAdminName; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
