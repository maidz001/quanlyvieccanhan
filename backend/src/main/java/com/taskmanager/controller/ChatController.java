package com.taskmanager.controller;

import com.taskmanager.model.Message;
import com.taskmanager.service.AIService;
import com.taskmanager.service.ChatService;
import com.taskmanager.service.TaskService;
import com.taskmanager.model.Task;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final AIService aiService;
    private final TaskService taskService;

    public ChatController(ChatService chatService, AIService aiService, TaskService taskService) {
        this.chatService = chatService;
        this.aiService = aiService;
        this.taskService = taskService;
    }

    private UUID getUserId(Authentication auth) {
        return UUID.fromString(auth.getPrincipal().toString());
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<List<Message>> getMessages(@PathVariable UUID taskId, Authentication auth) {
        return ResponseEntity.ok(chatService.getMessagesByTask(taskId, getUserId(auth)));
    }

    @PostMapping("/{taskId}")
    public ResponseEntity<Message> sendMessage(@PathVariable UUID taskId,
                                                @RequestBody Map<String, String> body,
                                                Authentication auth) {
        UUID userId = getUserId(auth);
        String content = body.get("content");

        // Save user message
        Message userMsg = chatService.sendMessage(userId, taskId, content, false);

        // Check if message starts with /ai command
        if (content.startsWith("/ai ")) {
            String aiQuestion = content.substring(4);
            try {
                List<Task> tasks = taskService.getTasksByUserForAI(userId);
                String aiResponse = aiService.getAISuggestion(aiQuestion, tasks);
                chatService.sendMessage(userId, taskId, aiResponse, true);
            } catch (Exception e) {
                chatService.sendMessage(userId, taskId, "❌ Lỗi AI: " + e.getMessage(), true);
            }
        }

        return ResponseEntity.ok(userMsg);
    }
}
