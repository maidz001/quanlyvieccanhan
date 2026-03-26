package com.taskmanager.service;

import com.taskmanager.model.Message;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

@Service
public class ChatService {

    private final JdbcTemplate jdbcTemplate;

    public ChatService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Message> messageRowMapper = (rs, rowNum) -> {
        Message msg = new Message();
        msg.setId(UUID.fromString(rs.getString("id")));
        msg.setUserId(UUID.fromString(rs.getString("user_id")));
        msg.setTaskId(UUID.fromString(rs.getString("task_id")));
        msg.setContent(rs.getString("content"));
        msg.setAi(rs.getBoolean("is_ai"));
        msg.setCreatedAt(rs.getTimestamp("created_at").toInstant().atOffset(java.time.ZoneOffset.UTC));
        return msg;
    };

    public List<Message> getMessagesByTask(UUID taskId, UUID userId) {
        return jdbcTemplate.query(
                "SELECT * FROM messages WHERE task_id = ? AND user_id = ? ORDER BY created_at ASC",
                messageRowMapper, taskId, userId
        );
    }

    public Message sendMessage(UUID userId, UUID taskId, String content, boolean isAi) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO messages (id, user_id, task_id, content, is_ai) VALUES (?, ?, ?, ?, ?)",
                id, userId, taskId, content, isAi
        );
        Message msg = new Message();
        msg.setId(id);
        msg.setUserId(userId);
        msg.setTaskId(taskId);
        msg.setContent(content);
        msg.setAi(isAi);
        return msg;
    }
}
