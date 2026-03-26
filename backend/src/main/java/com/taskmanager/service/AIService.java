package com.taskmanager.service;

import com.taskmanager.model.Task;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Local AI Service - phân tích task nội bộ không cần API key bên ngoài.
 * Dựa trên dữ liệu task của user để đưa ra gợi ý thông minh.
 */
@Service
public class AIService {

    public String getAISuggestion(String userMessage, List<Task> tasks) {
        String msg = userMessage.toLowerCase().trim();

        // Phân loại câu hỏi và trả lời phù hợp
        if (msg.contains("ưu tiên") || msg.contains("priority") || msg.contains("quan trọng") || msg.contains("nên làm")) {
            return analyzePriority(tasks);
        }
        if (msg.contains("deadline") || msg.contains("hạn") || msg.contains("tuần này") || msg.contains("sắp tới")) {
            return analyzeDeadlines(tasks);
        }
        if (msg.contains("chia nhỏ") || msg.contains("subtask") || msg.contains("phân chia") || msg.contains("breakdown")) {
            return suggestBreakdown(tasks, userMessage);
        }
        if (msg.contains("tổng quan") || msg.contains("overview") || msg.contains("tóm tắt") || msg.contains("summary")) {
            return generateOverview(tasks);
        }
        if (msg.contains("gợi ý") || msg.contains("suggest") || msg.contains("đề xuất")) {
            return generateSmartSuggestion(tasks);
        }

        // Mặc định: trả về tổng quan + gợi ý
        return generateSmartSuggestion(tasks);
    }

    private String analyzePriority(List<Task> tasks) {
        if (tasks.isEmpty()) {
            return "📋 Bạn chưa có task nào đang mở. Hãy tạo task mới để bắt đầu!";
        }

        List<Task> highPriority = tasks.stream().filter(t -> "HIGH".equals(t.getPriority())).toList();
        List<Task> withDeadline = tasks.stream()
                .filter(t -> t.getDeadline() != null)
                .sorted(Comparator.comparing(Task::getDeadline))
                .toList();

        StringBuilder sb = new StringBuilder();
        sb.append("🎯 **Phân tích ưu tiên công việc:**\n\n");

        if (!highPriority.isEmpty()) {
            sb.append("🔴 **Cần làm ngay (HIGH priority):**\n");
            for (Task t : highPriority) {
                sb.append(String.format("  • %s%s\n", t.getTitle(),
                        t.getDeadline() != null ? " (⏰ " + formatDeadline(t.getDeadline()) + ")" : ""));
            }
            sb.append("\n");
        }

        if (!withDeadline.isEmpty()) {
            sb.append("📅 **Theo thứ tự deadline:**\n");
            int count = 0;
            for (Task t : withDeadline) {
                if (count >= 5) break;
                String urgency = getUrgencyEmoji(t.getDeadline());
                sb.append(String.format("  %s %s — %s [%s]\n",
                        urgency, formatDeadline(t.getDeadline()), t.getTitle(), t.getPriority()));
                count++;
            }
            sb.append("\n");
        }

        sb.append("💡 **Gợi ý:** ");
        if (!highPriority.isEmpty() && highPriority.stream().anyMatch(t -> t.getDeadline() != null)) {
            sb.append("Tập trung vào các task HIGH priority có deadline gần nhất trước.");
        } else if (!highPriority.isEmpty()) {
            sb.append("Bạn có " + highPriority.size() + " task HIGH priority. Nên hoàn thành chúng trước khi chuyển sang task khác.");
        } else {
            sb.append("Không có task HIGH priority. Hãy xem xét các deadline gần nhất để sắp xếp công việc.");
        }

        return sb.toString();
    }

    private String analyzeDeadlines(List<Task> tasks) {
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime endOfWeek = now.plusDays(7);

        List<Task> overdue = tasks.stream()
                .filter(t -> t.getDeadline() != null && t.getDeadline().isBefore(now))
                .toList();

        List<Task> thisWeek = tasks.stream()
                .filter(t -> t.getDeadline() != null && t.getDeadline().isAfter(now) && t.getDeadline().isBefore(endOfWeek))
                .sorted(Comparator.comparing(Task::getDeadline))
                .toList();

        List<Task> noDeadline = tasks.stream()
                .filter(t -> t.getDeadline() == null)
                .toList();

        StringBuilder sb = new StringBuilder();
        sb.append("📅 **Phân tích deadline:**\n\n");

        if (!overdue.isEmpty()) {
            sb.append("🚨 **QUÁ HẠN (" + overdue.size() + " task):**\n");
            for (Task t : overdue) {
                long daysLate = ChronoUnit.DAYS.between(t.getDeadline(), now);
                sb.append(String.format("  ❌ %s — quá hạn %d ngày [%s]\n", t.getTitle(), daysLate, t.getPriority()));
            }
            sb.append("\n");
        }

        if (!thisWeek.isEmpty()) {
            sb.append("⏰ **Tuần này (" + thisWeek.size() + " task):**\n");
            for (Task t : thisWeek) {
                long daysLeft = ChronoUnit.DAYS.between(now, t.getDeadline());
                sb.append(String.format("  📌 %s — còn %d ngày (%s) [%s]\n",
                        t.getTitle(), daysLeft, formatDeadline(t.getDeadline()), t.getPriority()));
            }
            sb.append("\n");
        }

        if (!noDeadline.isEmpty()) {
            sb.append("📝 **Chưa có deadline (" + noDeadline.size() + " task):**\n");
            for (Task t : noDeadline) {
                sb.append(String.format("  • %s [%s]\n", t.getTitle(), t.getPriority()));
            }
            sb.append("\n");
        }

        if (overdue.isEmpty() && thisWeek.isEmpty()) {
            sb.append("✅ Không có task nào sắp đến hạn trong tuần này. Bạn đang quản lý tốt!\n");
        }

        if (!overdue.isEmpty()) {
            sb.append("💡 **Gợi ý:** Có " + overdue.size() + " task quá hạn! Hãy cập nhật deadline hoặc hoàn thành chúng ngay.");
        }

        return sb.toString();
    }

    private String suggestBreakdown(List<Task> tasks, String userMessage) {
        StringBuilder sb = new StringBuilder();
        sb.append("📋 **Gợi ý chia nhỏ task:**\n\n");

        // Tìm task đang In Progress hoặc task có mô tả dài
        List<Task> candidates = tasks.stream()
                .filter(t -> "IN_PROGRESS".equals(t.getStatus()) || "TODO".equals(t.getStatus()))
                .sorted((a, b) -> {
                    // Ưu tiên In Progress, rồi HIGH priority
                    if ("IN_PROGRESS".equals(a.getStatus()) && !"IN_PROGRESS".equals(b.getStatus())) return -1;
                    if (!"IN_PROGRESS".equals(a.getStatus()) && "IN_PROGRESS".equals(b.getStatus())) return 1;
                    return b.getPriority().compareTo(a.getPriority());
                })
                .limit(3)
                .toList();

        if (candidates.isEmpty()) {
            sb.append("Không có task nào đang mở để chia nhỏ.");
            return sb.toString();
        }

        for (Task t : candidates) {
            sb.append(String.format("**📌 %s** [%s]:\n", t.getTitle(), t.getStatus()));
            sb.append("  Gợi ý chia thành các bước:\n");
            sb.append("  1. 📝 Nghiên cứu & lập kế hoạch\n");
            sb.append("  2. 🔨 Triển khai phần chính\n");
            sb.append("  3. 🧪 Kiểm tra & sửa lỗi\n");
            sb.append("  4. ✅ Review & hoàn thiện\n\n");
        }

        sb.append("💡 **Mẹo:** Mỗi subtask nên mất không quá 2-4 giờ. Nếu lâu hơn, hãy chia nhỏ thêm.");
        return sb.toString();
    }

    private String generateOverview(List<Task> tasks) {
        long todo = tasks.stream().filter(t -> "TODO".equals(t.getStatus())).count();
        long inProgress = tasks.stream().filter(t -> "IN_PROGRESS".equals(t.getStatus())).count();
        long done = tasks.stream().filter(t -> "DONE".equals(t.getStatus())).count();

        long high = tasks.stream().filter(t -> "HIGH".equals(t.getPriority())).count();
        long medium = tasks.stream().filter(t -> "MEDIUM".equals(t.getPriority())).count();
        long low = tasks.stream().filter(t -> "LOW".equals(t.getPriority())).count();

        StringBuilder sb = new StringBuilder();
        sb.append("📊 **Tổng quan công việc:**\n\n");
        sb.append(String.format("📋 Tổng: **%d task**\n", tasks.size()));
        sb.append(String.format("  • 📝 Todo: %d\n", todo));
        sb.append(String.format("  • 🔄 In Progress: %d\n", inProgress));
        sb.append(String.format("  • ✅ Done: %d\n\n", done));

        sb.append("**Theo mức độ ưu tiên:**\n");
        sb.append(String.format("  🔴 High: %d | 🟡 Medium: %d | 🟢 Low: %d\n\n", high, medium, low));

        if (tasks.size() > 0) {
            double completion = (double) done / tasks.size() * 100;
            sb.append(String.format("📈 **Tiến độ: %.0f%%** hoàn thành\n", completion));
        }

        return sb.toString();
    }

    private String generateSmartSuggestion(List<Task> tasks) {
        if (tasks.isEmpty()) {
            return "📋 Bạn chưa có task nào! Hãy bắt đầu bằng cách tạo task mới.\n\n" +
                   "💡 **Các lệnh AI bạn có thể dùng:**\n" +
                   "• /ai ưu tiên — Phân tích thứ tự ưu tiên\n" +
                   "• /ai deadline — Xem deadline sắp tới\n" +
                   "• /ai chia nhỏ — Gợi ý cách chia task\n" +
                   "• /ai tổng quan — Tổng quan công việc";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("🤖 **Gợi ý thông minh:**\n\n");

        // Kiểm tra task quá hạn
        OffsetDateTime now = OffsetDateTime.now();
        List<Task> overdue = tasks.stream()
                .filter(t -> t.getDeadline() != null && t.getDeadline().isBefore(now))
                .toList();

        if (!overdue.isEmpty()) {
            sb.append("🚨 Bạn có **" + overdue.size() + " task quá hạn**! Nên xử lý ngay.\n\n");
        }

        // Task HIGH priority chưa làm
        List<Task> highTodo = tasks.stream()
                .filter(t -> "HIGH".equals(t.getPriority()) && "TODO".equals(t.getStatus()))
                .toList();
        if (!highTodo.isEmpty()) {
            sb.append("🔴 Có **" + highTodo.size() + " task HIGH priority** chưa bắt đầu:\n");
            for (Task t : highTodo) {
                sb.append("  • " + t.getTitle() + "\n");
            }
            sb.append("\n");
        }

        // Quá nhiều task In Progress
        long inProgressCount = tasks.stream().filter(t -> "IN_PROGRESS".equals(t.getStatus())).count();
        if (inProgressCount > 3) {
            sb.append("⚠️ Bạn đang làm **" + inProgressCount + " task** cùng lúc. Nên tập trung hoàn thành bớt rồi mới nhận thêm.\n\n");
        }

        // Gợi ý task nên làm tiếp
        Optional<Task> nextTask = tasks.stream()
                .filter(t -> !"DONE".equals(t.getStatus()))
                .min(Comparator
                        .comparingInt((Task t) -> "HIGH".equals(t.getPriority()) ? 0 : "MEDIUM".equals(t.getPriority()) ? 1 : 2)
                        .thenComparing(t -> t.getDeadline() != null ? t.getDeadline() : OffsetDateTime.MAX));

        if (nextTask.isPresent()) {
            Task next = nextTask.get();
            sb.append("👉 **Nên làm tiếp:** " + next.getTitle() + " [" + next.getPriority() + "]");
            if (next.getDeadline() != null) {
                sb.append(" — deadline: " + formatDeadline(next.getDeadline()));
            }
            sb.append("\n\n");
        }

        sb.append("💡 **Lệnh khác:** /ai ưu tiên | /ai deadline | /ai chia nhỏ | /ai tổng quan");

        return sb.toString();
    }

    private String formatDeadline(OffsetDateTime deadline) {
        return String.format("%02d/%02d/%d",
                deadline.getDayOfMonth(), deadline.getMonthValue(), deadline.getYear());
    }

    private String getUrgencyEmoji(OffsetDateTime deadline) {
        long daysLeft = ChronoUnit.DAYS.between(OffsetDateTime.now(), deadline);
        if (daysLeft < 0) return "🚨";
        if (daysLeft == 0) return "⏰";
        if (daysLeft <= 2) return "🔥";
        if (daysLeft <= 7) return "📌";
        return "📝";
    }
}
