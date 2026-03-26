import { useState, useEffect, useRef, FormEvent } from 'react'
import api from '../lib/api'
import { useRealtime, ChatMessage } from '../hooks/useRealtime'
import { X, Send, Bot } from 'lucide-react'

interface Props {
  taskId: string
  taskTitle: string
  onClose: () => void
}

export default function ChatBox({ taskId, taskTitle, onClose }: Props) {
  const { messages, setMessages } = useRealtime(taskId)
  const [input, setInput] = useState('')
  const [sending, setSending] = useState(false)
  const messagesEndRef = useRef<HTMLDivElement>(null)

  // Load existing messages
  useEffect(() => {
    const loadMessages = async () => {
      try {
        const { data } = await api.get(`/api/chat/${taskId}`)
        setMessages(data.map((m: any) => ({
          id: m.id,
          user_id: m.userId,
          task_id: m.taskId,
          content: m.content,
          is_ai: m.ai || m.isAi,
          created_at: m.createdAt,
        })))
      } catch (err) {
        console.error('Failed to load messages:', err)
      }
    }
    loadMessages()
  }, [taskId])

  // Auto-scroll to bottom
  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  const handleSend = async (e: FormEvent) => {
    e.preventDefault()
    if (!input.trim() || sending) return

    const content = input.trim()
    setInput('')
    setSending(true)

    try {
      await api.post(`/api/chat/${taskId}`, { content })
      // If it's an /ai command, wait a bit for AI response to come through realtime
      if (content.startsWith('/ai ')) {
        // AI response will arrive via realtime subscription
        await new Promise(resolve => setTimeout(resolve, 1000))
        // Refresh messages to get AI response
        const { data } = await api.get(`/api/chat/${taskId}`)
        setMessages(data.map((m: any) => ({
          id: m.id,
          user_id: m.userId,
          task_id: m.taskId,
          content: m.content,
          is_ai: m.ai || m.isAi,
          created_at: m.createdAt,
        })))
      }
    } catch (err) {
      console.error('Failed to send message:', err)
    } finally {
      setSending(false)
    }
  }

  return (
    <div className="chat-panel">
      <div className="chat-header">
        <h3>💬 {taskTitle}</h3>
        <button className="btn-icon" onClick={onClose}>
          <X size={18} />
        </button>
      </div>

      <div className="chat-messages">
        {messages.length === 0 && (
          <div className="empty-state">
            <Bot size={32} />
            <span>Chưa có tin nhắn</span>
            <span style={{ fontSize: '0.75rem' }}>Gõ /ai + câu hỏi để hỏi AI</span>
          </div>
        )}

        {messages.map(msg => (
          <div key={msg.id} className={`chat-message ${msg.is_ai ? 'ai' : 'user'}`}>
            <div className="msg-label">
              {msg.is_ai ? '🤖 AI Assistant' : '👤 Bạn'}
            </div>
            <div style={{ whiteSpace: 'pre-wrap' }}>{msg.content}</div>
          </div>
        ))}
        <div ref={messagesEndRef} />
      </div>

      <div className="chat-hint">
        💡 Gõ <strong>/ai</strong> + câu hỏi để nhận gợi ý AI. Ví dụ: <em>/ai Gợi ý cách chia nhỏ task này</em>
      </div>

      <form className="chat-input-area" onSubmit={handleSend}>
        <input
          className="chat-input"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="Nhập tin nhắn hoặc /ai ..."
          disabled={sending}
        />
        <button className="chat-send" type="submit" disabled={sending}>
          {sending ? <div className="spinner" /> : <Send size={16} />}
        </button>
      </form>
    </div>
  )
}
