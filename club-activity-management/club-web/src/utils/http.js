import axios from 'axios'
import { session } from '../stores/session'

/**
 * 创建 axios 客户端：请求自动附带 satoken 头，业务码非 0 时按失败处理，
 * 401 或 11011 统一清空登录态并跳转登录页。
 */
export function createHttpClient(sessionStore, onUnauthorized) {
  const client = axios.create({
    baseURL: '/api',
    timeout: 10000,
  })

  client.interceptors.request.use((config) => {
    if (sessionStore.state.token) {
      // Sa-Token 默认读取名为 satoken 的请求头。
      config.headers.satoken = sessionStore.state.token
    }
    return config
  })

  client.interceptors.response.use(
    (response) => {
      if (response.data.code !== 0) {
        const error = new Error(response.data.message || '请求失败')
        error.response = response
        if ([401, 11011].includes(response.data.code) && (response.config?.headers?.satoken || '') === sessionStore.state.token) {
          sessionStore.logout()
          onUnauthorized('/login')
        }
        return Promise.reject(error)
      }
      return response.data
    },
    (error) => {
      const status = error.response?.status
      const code = error.response?.data?.code
      if ((status === 401 || code === 401 || code === 11011) && ((error.config || error.response?.config)?.headers?.satoken || '') === sessionStore.state.token) {
        sessionStore.logout()
        onUnauthorized('/login')
      }
      return Promise.reject(error)
    },
  )

  return client
}

export const http = createHttpClient(session, (path) => {
  if (globalThis.window) {
    globalThis.window.location.href = path
  }
})
