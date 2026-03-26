package com.taskmanager.controller;

import com.taskmanager.model.Task;
import com.taskmanager.service.TaskService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    private UUID getUserId(Authentication auth) {
        return UUID.fromString(auth.getPrincipal().toString());
    }

    @GetMapping
    public ResponseEntity<List<Task>> getTasks(Authentication auth) {
        return ResponseEntity.ok(taskService.getTasksByUser(getUserId(auth)));
    }

    @PostMapping
    public ResponseEntity<Task> createTask(@RequestBody Task task, Authentication auth) {
        task.setUserId(getUserId(auth));
        return ResponseEntity.ok(taskService.createTask(task));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> updateStatus(@PathVariable UUID id,
                                              @RequestBody Map<String, String> body,
                                              Authentication auth) {
        taskService.updateTaskStatus(id, getUserId(auth), body.get("status"));
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateTask(@PathVariable UUID id,
                                           @RequestBody Task task,
                                           Authentication auth) {
        taskService.updateTask(id, getUserId(auth), task);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable UUID id, Authentication auth) {
        taskService.deleteTask(id, getUserId(auth));
        return ResponseEntity.ok().build();
    }
}
