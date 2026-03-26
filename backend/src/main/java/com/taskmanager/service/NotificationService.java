package com.taskmanager.service;

import com.taskmanager.model.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final JavaMailSender mailSender;
    private final TaskService taskService;

    @Value("${app.notification.email:}")
    private String notificationEmail;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    public NotificationService(JavaMailSender mailSender, TaskService taskService) {
        this.mailSender = mailSender;
        this.taskService = taskService;
    }

    public void sendDeadlineReminders() {
        List<Task> upcomingTasks = taskService.getTasksWithUpcomingDeadlines();

        if (upcomingTasks.isEmpty()) {
            log.info("No upcoming deadlines in the next 24 hours.");
            return;
        }

        log.info("Found {} tasks with upcoming deadlines", upcomingTasks.size());

        if (notificationEmail == null || notificationEmail.isBlank()) {
            log.warn("No notification email configured. Logging deadlines only.");
            upcomingTasks.forEach(t ->
                    log.warn("⚠️ DEADLINE SOON: \"{}\" - Due: {}", t.getTitle(), t.getDeadline()));
            return;
        }

        StringBuilder body = new StringBuilder();
        body.append("🔔 Nhắc nhở deadline - Các task sắp đến hạn:\n\n");

        for (Task task : upcomingTasks) {
            body.append(String.format("📌 %s\n   Priority: %s | Deadline: %s | Status: %s\n\n",
                    task.getTitle(), task.getPriority(), task.getDeadline(), task.getStatus()));
        }

        body.append("Hãy hoàn thành các task trên trước deadline nhé! 💪");

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(notificationEmail);
            message.setSubject("🔔 Task Manager - Nhắc nhở deadline");
            message.setText(body.toString());
            mailSender.send(message);
            log.info("✅ Deadline reminder email sent to {}", notificationEmail);
        } catch (Exception e) {
            log.error("❌ Failed to send deadline email: {}", e.getMessage());
            // Still log the deadlines
            upcomingTasks.forEach(t ->
                    log.warn("⚠️ DEADLINE SOON: \"{}\" - Due: {}", t.getTitle(), t.getDeadline()));
        }
    }
}
