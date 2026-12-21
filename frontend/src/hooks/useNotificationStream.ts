import { useEffect, useRef } from 'react'
import { API_BASE_URL } from '@/services/api'
import type { NotificationItem } from '@/services/notificationService'

/**
 * Notifications temps réel (Server-Sent Events) via fetch : contrairement à EventSource,
 * fetch permet d'envoyer l'en-tête Authorization (jeton JWT). Reconnexion automatique.
 */
export function useNotificationStream(token: string | null, onNotification: (n: NotificationItem) => void) {
  const handlerRef = useRef(onNotification)
  useEffect(() => {
    handlerRef.current = onNotification
  }, [onNotification])

  useEffect(() => {
    if (!token) return
    const controller = new AbortController()
    let retryTimer: ReturnType<typeof setTimeout> | undefined

    const handleBlock = (block: string) => {
      let event = 'message'
      const data: string[] = []
      for (const line of block.split('\n')) {
        if (line.startsWith('event:')) event = line.slice(6).trim()
        else if (line.startsWith('data:')) data.push(line.slice(5).trimStart())
      }
      if (event === 'notification' && data.length > 0) {
        try {
          handlerRef.current(JSON.parse(data.join('\n')) as NotificationItem)
        } catch {
          // message illisible : ignoré
        }
      }
    }

    const connect = async () => {
      try {
        const response = await fetch(`${API_BASE_URL}/notifications/stream`, {
          headers: { Authorization: `Bearer ${token}`, Accept: 'text/event-stream' },
          signal: controller.signal,
        })
        if (response.status === 401 || response.status === 403) return // jeton invalide : pas de reconnexion
        if (!response.ok || !response.body) throw new Error(`SSE ${response.status}`)

        const reader = response.body.getReader()
        const decoder = new TextDecoder()
        let buffer = ''
        for (;;) {
          const { done, value } = await reader.read()
          if (done) break
          buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, '\n')
          let index: number
          while ((index = buffer.indexOf('\n\n')) >= 0) {
            handleBlock(buffer.slice(0, index))
            buffer = buffer.slice(index + 2)
          }
        }
      } catch {
        if (controller.signal.aborted) return
      }
      if (!controller.signal.aborted) {
        retryTimer = setTimeout(() => void connect(), 3000) // flux coupé : on se reconnecte
      }
    }

    void connect()
    return () => {
      controller.abort()
      if (retryTimer) clearTimeout(retryTimer)
    }
  }, [token])
}
