/**
 * mamage unread count
 */
import { ref, onMounted, onUnmounted } from 'vue'
import { getUnreadCount } from '@/api/notification'

const unreadCount = ref(0)
const isPolling = ref(false)
let pollInterval = null //定时器的编号
let subscribers = new Set() //订阅者


// get unread count
const fetchUnreadCount = async () => {
  try {
    //check login status
    const token = localStorage.getItem('token')
    if (!token) {
      unreadCount.value = 0
      return
    }

    const response = await getUnreadCount()
    if (response.success) {
      const newCount = response.data || 0
      //if update unread count, notify subscribers
      if (unreadCount.value !== newCount) {
        unreadCount.value = newCount
        notifySubscribers()
      }
    }
  } catch (error) {
    console.log(error)
  }
}

// notify subscribers 调用所有回调
const notifySubscribers = () => {
  //traverse subscribers and notify them
  subscribers.forEach(callback => {
    try {
      //callback is every subscriber
      //unreadCount.value pass to subscriber, let themself deside what to do
      callback(unreadCount.value) //unreadCount.value是回调函数的参数
    } catch (error) {
      console.error('notify subscribers failed:', error)
    }
  })
}

// start polling
const startPolling = () => {
  //if already polling, do nothing
  if (isPolling.value) return
  isPolling.value = true
  fetchUnreadCount() //immediately get once
  pollInterval = setInterval(fetchUnreadCount, 30000) //30s polling
}

// stop polling
const stopPolling = () => {
  if (pollInterval) {
    clearInterval(pollInterval)
    pollInterval = null
  }
  isPolling.value = false
}

// refresh unread count
const refreshUnreadCount = () => {
  fetchUnreadCount()
}


// subscribe unread count change
//compponent find this function to subscribe, and callback is component's address
const subscribe = (callback) => {
  //add callback(component) to subscribers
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
//遥控器 remote control
  onMounted(() => {
    if (!isPolling.value) {
      startPolling()
    }
    // 调用 subscribe
    //当 notifySubscribers 执行 callback(unreadCount.value) 时，unreadCount.value 的值就会被传给 count
    unsubscribe = subscribe((count) => { //count是形参
      console.log('Notification组件收到未读数:', count)
    })
  })
  onUnmounted(() => {
    // 组件卸载时取消订阅
    if (unsubscribe) {
      unsubscribe()
    }
  })

  return {
    unreadCount,
    refreshUnreadCount,
    fetchUnreadCount
  }
}

// 用于通知页面触发更新的函数
export const notificationUpdated = () => {
  refreshUnreadCount()
}

// 导出状态，供需要的组件直接使用
export { unreadCount }
