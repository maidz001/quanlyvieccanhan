package com.taskmanager.model;

import java.time.OffsetDateTime;
import java.util.UUID;

public class Message {
    private UUID id;
    private UUID userId;
    private UUID taskId;
    private String content;
    private boolean isAi;
    private OffsetDateTime createdAt;

    public Message() {}

    public Message(UUID id, UUID userId, UUID taskId, String content, boolean isAi, OffsetDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.taskId = taskId;
        this.content = content;
        this.isAi = isAi;
        this.createdAt = createdAt;
    }

    // Getters and Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public UUID getTaskId() { return taskId; }
    public void setTaskId(UUID taskId) { this.taskId = taskId; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public boolean isAi() { return isAi; }
    public void setAi(boolean ai) { isAi = ai; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
