package com.taskmanager.service;

import com.taskmanager.model.Task;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class TaskService {

    private final JdbcTemplate jdbcTemplate;

    public TaskService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Task> taskRowMapper = (rs, rowNum) -> {
        Task task = new Task();
        task.setId(UUID.fromString(rs.getString("id")));
        task.setUserId(UUID.fromString(rs.getString("user_id")));
        task.setTitle(rs.getString("title"));
        task.setDescription(rs.getString("description"));
        task.setStatus(rs.getString("status"));
        task.setPriority(rs.getString("priority"));

        Timestamp deadline = rs.getTimestamp("deadline");
        if (deadline != null) {
            task.setDeadline(deadline.toInstant().atOffset(java.time.ZoneOffset.UTC));
        }

        Array tagsArray = rs.getArray("tags");
        if (tagsArray != null) {
            String[] tags = (String[]) tagsArray.getArray();
            task.setTags(Arrays.asList(tags));
        } else {
            task.setTags(List.of());
        }

        task.setCreatedAt(rs.getTimestamp("created_at").toInstant().atOffset(java.time.ZoneOffset.UTC));
        return task;
    };

    public List<Task> getTasksByUser(UUID userId) {
        return jdbcTemplate.query(
                "SELECT * FROM tasks WHERE user_id = ? ORDER BY created_at DESC",
                taskRowMapper, userId
        );
    }

    public Task createTask(Task task) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO tasks (id, user_id, title, description, status, priority, deadline, tags) VALUES (?, ?, ?, ?, ?::task_status, ?::task_priority, ?, ?)",
                id, task.getUserId(), task.getTitle(), task.getDescription(),
                task.getStatus() != null ? task.getStatus() : "TODO",
                task.getPriority() != null ? task.getPriority() : "MEDIUM",
                task.getDeadline() != null ? Timestamp.from(task.getDeadline().toInstant()) : null,
                task.getTags() != null ? task.getTags().toArray(new String[0]) : new String[]{}
        );
        task.setId(id);
        return task;
    }

    public void updateTaskStatus(UUID taskId, UUID userId, String status) {
        jdbcTemplate.update(
                "UPDATE tasks SET status = ?::task_status WHERE id = ? AND user_id = ?",
                status, taskId, userId
        );
    }

    public void updateTask(UUID taskId, UUID userId, Task task) {
        jdbcTemplate.update(
                "UPDATE tasks SET title = ?, description = ?, priority = ?::task_priority, deadline = ?, tags = ? WHERE id = ? AND user_id = ?",
                task.getTitle(), task.getDescription(),
                task.getPriority(),
                task.getDeadline() != null ? Timestamp.from(task.getDeadline().toInstant()) : null,
                task.getTags() != null ? task.getTags().toArray(new String[0]) : new String[]{},
                taskId, userId
        );
    }

    public void deleteTask(UUID taskId, UUID userId) {
        jdbcTemplate.update("DELETE FROM tasks WHERE id = ? AND user_id = ?", taskId, userId);
    }

    public List<Task> getTasksWithUpcomingDeadlines() {
        return jdbcTemplate.query(
                "SELECT * FROM tasks WHERE deadline IS NOT NULL AND deadline BETWEEN NOW() AND NOW() + INTERVAL '24 hours' AND status != 'DONE'",
                taskRowMapper
        );
    }

    public List<Task> getTasksByUserForAI(UUID userId) {
        return jdbcTemplate.query(
                "SELECT * FROM tasks WHERE user_id = ? AND status != 'DONE' ORDER BY priority DESC, deadline ASC",
                taskRowMapper, userId
        );
    }
}
