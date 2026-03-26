import { useDraggable } from '@dnd-kit/core'
import { Task } from '../hooks/useTasks'
import { Edit3, Trash2, MessageCircle, Clock } from 'lucide-react'

interface Props {
  task: Task
  onEdit: () => void
  onDelete: () => void
  onOpenChat: () => void
  isDragging: boolean
}

export default function TaskCard({ task, onEdit, onDelete, onOpenChat, isDragging }: Props) {
  const { attributes, listeners, setNodeRef, transform } = useDraggable({
    id: task.id,
  })

  const style = transform
    ? { transform: `translate(${transform.x}px, ${transform.y}px)` }
    : undefined

  const getDeadlineClass = () => {
    if (!task.deadline) return ''
    const now = new Date()
    const deadline = new Date(task.deadline)
    const diff = deadline.getTime() - now.getTime()
    if (diff < 0) return 'overdue'
    if (diff < 24 * 60 * 60 * 1000) return 'soon'
    return ''
  }

  const formatDeadline = (deadline: string) => {
    const d = new Date(deadline)
    return d.toLocaleDateString('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric' })
  }

  return (
    <div
      ref={setNodeRef}
      style={style}
      {...attributes}
      {...listeners}
      className={`task-card ${isDragging ? 'dragging' : ''}`}
    >
      <div className="task-card-header">
        <span className="task-card-title">{task.title}</span>
        <div className="task-card-actions">
          <button onClick={(e) => { e.stopPropagation(); onOpenChat() }} title="Chat">
            <MessageCircle size={14} />
          </button>
          <button onClick={(e) => { e.stopPropagation(); onEdit() }} title="Chỉnh sửa">
            <Edit3 size={14} />
          </button>
          <button className="delete-btn" onClick={(e) => { e.stopPropagation(); onDelete() }} title="Xóa">
            <Trash2 size={14} />
          </button>
        </div>
      </div>

      {task.description && (
        <p className="task-card-desc">{task.description}</p>
      )}

      <div className="task-card-footer">
        <span className={`priority-badge priority-${task.priority.toLowerCase()}`}>
          {task.priority}
        </span>
        {task.deadline && (
          <span className={`deadline-text ${getDeadlineClass()}`}>
            <Clock size={12} />
            {formatDeadline(task.deadline)}
          </span>
        )}
      </div>

      {task.tags && task.tags.length > 0 && (
        <div className="task-tags">
          {task.tags.map((tag, i) => (
            <span key={i} className="tag">{tag}</span>
          ))}
        </div>
      )}
    </div>
  )
}
