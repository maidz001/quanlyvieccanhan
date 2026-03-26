import { useEffect, useState } from 'react'
import { supabase } from '../lib/supabase'

export interface ChatMessage {
  id: string
  user_id: string
  task_id: string
  content: string
  is_ai: boolean
  created_at: string
}

export function useRealtime(taskId: string | null) {
  const [messages, setMessages] = useState<ChatMessage[]>([])

  useEffect(() => {
    if (!taskId) {
      setMessages([])
      return
    }

    // Subscribe to new messages on this task
    const channel = supabase
      .channel(`messages:${taskId}`)
      .on(
        'postgres_changes',
        {
          event: 'INSERT',
          schema: 'public',
          table: 'messages',
          filter: `task_id=eq.${taskId}`,
        },
        (payload) => {
          const newMsg = payload.new as ChatMessage
          setMessages(prev => {
            // Avoid duplicate
            if (prev.some(m => m.id === newMsg.id)) return prev
            return [...prev, newMsg]
          })
        }
      )
      .subscribe()

    return () => {
      supabase.removeChannel(channel)
    }
  }, [taskId])

  return { messages, setMessages }
}
