package com.taskmanager.controller;

import com.taskmanager.model.Task;
import com.taskmanager.service.AIService;
import com.taskmanager.service.TaskService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai")
public class AIController {

    private final AIService aiService;
    private final TaskService taskService;

    public AIController(AIService aiService, TaskService taskService) {
        this.aiService = aiService;
        this.taskService = taskService;
    }

    @PostMapping("/suggest")
    public ResponseEntity<Map<String, String>> suggest(@RequestBody Map<String, String> body,
                                                        Authentication auth) {
        UUID userId = UUID.fromString(auth.getPrincipal().toString());
        String message = body.get("message");

        try {
            List<Task> tasks = taskService.getTasksByUserForAI(userId);
            String suggestion = aiService.getAISuggestion(message, tasks);
            return ResponseEntity.ok(Map.of("suggestion", suggestion));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "AI Error: " + e.getMessage()));
        }
    }
}
