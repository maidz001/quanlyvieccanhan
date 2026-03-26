import { useState, useEffect, useCallback } from 'react'
import api from '../lib/api'

export interface Task {
  id: string
  userId: string
  title: string
  description: string
  status: 'TODO' | 'IN_PROGRESS' | 'DONE'
  priority: 'LOW' | 'MEDIUM' | 'HIGH'
  deadline: string | null
  tags: string[]
  createdAt: string
}

export function useTasks() {
  const [tasks, setTasks] = useState<Task[]>([])
  const [loading, setLoading] = useState(true)

  const fetchTasks = useCallback(async () => {
    try {
      setLoading(true)
      const { data } = await api.get<Task[]>('/api/tasks')
      setTasks(data)
    } catch (err) {
      console.error('Failed to fetch tasks:', err)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchTasks()
  }, [fetchTasks])

  const createTask = async (task: Partial<Task>) => {
    try {
      const { data } = await api.post<Task>('/api/tasks', task)
      setTasks(prev => [data, ...prev])
      return data
    } catch (err) {
      console.error('Failed to create task:', err)
      throw err
    }
  }

  const updateTaskStatus = async (taskId: string, status: string) => {
    try {
      await api.patch(`/api/tasks/${taskId}/status`, { status })
      setTasks(prev => prev.map(t => t.id === taskId ? { ...t, status: status as Task['status'] } : t))
    } catch (err) {
      console.error('Failed to update task status:', err)
      throw err
    }
  }

  const updateTask = async (taskId: string, task: Partial<Task>) => {
    try {
      await api.put(`/api/tasks/${taskId}`, task)
      setTasks(prev => prev.map(t => t.id === taskId ? { ...t, ...task } : t))
    } catch (err) {
      console.error('Failed to update task:', err)
      throw err
    }
  }

  const deleteTask = async (taskId: string) => {
    try {
      await api.delete(`/api/tasks/${taskId}`)
      setTasks(prev => prev.filter(t => t.id !== taskId))
    } catch (err) {
      console.error('Failed to delete task:', err)
      throw err
    }
  }

  return { tasks, loading, fetchTasks, createTask, updateTaskStatus, updateTask, deleteTask }
}
