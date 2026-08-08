import request from './request'
import { useAuthStore } from '../store/auth'

export const createQaSessionApi = (data = {}) => request.post('/qa/sessions', data)
export const listQaSessionsApi = (params) => request.get('/qa/sessions', { params })
export const listQaMessagesApi = (sessionId) => request.get(`/qa/sessions/${sessionId}/messages`)
export const searchQaMessagesApi = (sessionId, keyword) => request.get(`/qa/sessions/${sessionId}/messages/search`, { params: { keyword } })
export const exportQaSessionApi = (sessionId, format = 'md') => request.get(`/qa/sessions/${sessionId}/export`, {
  params: { format },
  responseType: 'blob'
})
export const sendQaMessageApi = (sessionId, data) => request.post(`/qa/sessions/${sessionId}/messages`, data)
export const deleteQaSessionApi = (sessionId) => request.delete(`/qa/sessions/${sessionId}`)
export const deleteQaSessionsApi = (ids) => request.delete('/qa/sessions', { data: ids })
export const renameQaSessionApi = (sessionId, title) => request.put(`/qa/sessions/${sessionId}`, { title })

const resolveApiUrl = (path) => {
  const baseUrl = import.meta.env.VITE_API_BASE_URL || '/api'
  return `${baseUrl.replace(/\/$/, '')}${path}`
}

const parseEventData = (raw) => {
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch {
    return raw
  }
}

const readEventBlock = (block) => {
  const lines = block.split(/\r?\n/)
  let event = 'message'
  const dataLines = []
  for (const line of lines) {
    if (line.startsWith('event:')) {
      event = line.slice(6).trim()
    } else if (line.startsWith('data:')) {
      dataLines.push(line.slice(5).trimStart())
    }
  }
  if (!dataLines.length) {
    return null
  }
  return {
    event,
    data: parseEventData(dataLines.join('\n'))
  }
}

export const streamQaMessageApi = (sessionId, data, handlers = {}) => {
  const authStore = useAuthStore()
  const controller = new AbortController()

  const completion = (async () => {
    const response = await fetch(resolveApiUrl(`/qa/sessions/${sessionId}/messages/stream`), {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'text/event-stream',
        ...(authStore.token ? { Authorization: `Bearer ${authStore.token}` } : {})
      },
      body: JSON.stringify(data),
      signal: controller.signal
    })

    if (!response.ok || !response.body) {
      let message = '流式发送失败'
      try {
        const body = await response.json()
        message = body?.message || message
      } catch {
        try {
          const text = await response.text()
          if (text) {
            message = text
          }
        } catch {
        }
      }
      throw new Error(message)
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    let completed = false

    const flushBlock = (block) => {
      const parsed = readEventBlock(block)
      if (!parsed) {
        return
      }
      if (parsed.event === 'delta') {
        handlers.onDelta?.(typeof parsed.data === 'string' ? parsed.data : parsed.data?.content || '')
        return
      }
      if (parsed.event === 'complete') {
        completed = true
        handlers.onComplete?.(parsed.data)
        return
      }
      if (parsed.event === 'error') {
        const message = typeof parsed.data === 'string' ? parsed.data : parsed.data?.message
        throw new Error(message || '生成失败')
      }
    }

    try {
      while (true) {
        const { done, value } = await reader.read()
        buffer += decoder.decode(value || new Uint8Array(), { stream: !done })
        buffer = buffer.replace(/\r\n/g, '\n')
        let separatorIndex = buffer.indexOf('\n\n')
        while (separatorIndex >= 0) {
          const block = buffer.slice(0, separatorIndex)
          buffer = buffer.slice(separatorIndex + 2)
          flushBlock(block)
          if (completed) {
            await reader.cancel()
            return
          }
          separatorIndex = buffer.indexOf('\n\n')
        }
        if (done) {
          if (buffer.trim()) {
            flushBlock(buffer)
          }
          break
        }
        if (completed) {
          await reader.cancel()
          return
        }
      }
    } finally {
      reader.releaseLock()
    }
  })()

  return {
    abort: () => controller.abort(),
    completion
  }
}
