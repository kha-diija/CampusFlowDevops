import api from '@/services/api'

export interface NotificationItem {
  id: number
  titre: string | null
  contenu: string
  type: string | null
  referenceType: string | null
  referenceId: number | null
  dateEnvoi: string
  lu: boolean
}

export const notificationService = {
  async list(): Promise<NotificationItem[]> {
    return (await api.get<NotificationItem[]>('/notifications')).data
  },
  async unreadCount(token?: string): Promise<number> {
    return (await api.get<{ nonLues: number }>('/notifications/non-lues', {
      headers: token ? { Authorization: `Bearer ${token}` } : undefined,
    })).data.nonLues
  },
  async markRead(id: number): Promise<NotificationItem> {
    return (await api.patch<NotificationItem>(`/notifications/${id}/lu`)).data
  },
  async markAllRead(): Promise<void> {
    await api.patch('/notifications/tout-lu')
  },
}
