/**
 * 通知状态管理 Composable
 * 统一管理未读通知数量，避免重复轮询
 */
import { ref, onMounted, onUnmounted } from 'vue'
import { getUnreadCount } from '@/api/notification'

// 全局状态
const unreadCount = ref(0)
const isPolling = ref(false)
let pollInterval = null
let subscribers = new Set()

// 统一的错误处理
const handleError = (error, operation = '获取未读数量') => {
  console.error(`${operation}失败:`, error)
}

// 获取未读数量
const fetchUnreadCount = async () => {
  try {
    const token = localStorage.getItem('token')
    if (!token) {
      unreadCount.value = 0
      return
    }

    const response = await getUnreadCount()
    if (response.success) {
      const newCount = response.data || 0
      if (unreadCount.value !== newCount) {
        unreadCount.value = newCount
        // 通知所有订阅者
        notifySubscribers()
      }
    }
  } catch (error) {
    handleError(error)
    unreadCount.value = 0
  }
}

// 通知所有订阅者
const notifySubscribers = () => {
  subscribers.forEach(callback => {
    try {
      callback(unreadCount.value)
    } catch (error) {
      console.error('通知订阅者失败:', error)
    }
  })
}

// 开始轮询（全局只有一个）
const startPolling = () => {
  if (isPolling.value) return

  isPolling.value = true
  fetchUnreadCount() // 立即获取一次
  pollInterval = setInterval(fetchUnreadCount, 15000) // 15秒轮询
}

// 停止轮询
const stopPolling = () => {
  if (pollInterval) {
    clearInterval(pollInterval)
    pollInterval = null
  }
  isPolling.value = false
}

// 立即刷新未读数量
const refreshUnreadCount = () => {
  fetchUnreadCount()
}

// 订阅未读数量变化
const subscribe = (callback) => {
  subscribers.add(callback)

  // 返回取消订阅函数
  return () => {
    subscribers.delete(callback)

    // 如果没有订阅者了，停止轮询
    if (subscribers.size === 0) {
      stopPolling()
    }
  }
}

// 主要的 Composable 函数
export const useNotification = () => {
  let unsubscribe = null

  // 组件挂载时
  onMounted(() => {
    // 如果还没开始轮询，启动轮询
    if (!isPolling.value) {
      startPolling()
    }

    // 订阅变化（可选，如果组件需要响应变化）
    unsubscribe = subscribe(() => {
      // 这里可以添加组件特定的逻辑
    })
  })

  // 组件卸载时
  onUnmounted(() => {
    if (unsubscribe) {
      unsubscribe()
    }
  })

  return {
    unreadCount, // 响应式的未读数量
    refreshUnreadCount, // 手动刷新函数
    fetchUnreadCount // 直接获取函数
  }
}

// 用于通知页面触发更新的函数
export const notificationUpdated = () => {
  refreshUnreadCount()
}

// 导出状态，供需要的组件直接使用
export { unreadCount }
