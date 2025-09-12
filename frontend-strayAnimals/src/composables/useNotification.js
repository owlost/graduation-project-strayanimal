/**
 * mamage unread count
 */
import { ref, onMounted, onUnmounted } from 'vue'
import { getUnreadCount } from '@/api/notification'

const unreadCount = ref(0)
const isPolling = ref(false)
let pollInterval = null //timer id
let subscribers = new Set() //subscribers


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

// notify subscribers call all callbacks
const notifySubscribers = () => {
  //traverse subscribers and notify them
  subscribers.forEach(callback => {
    try {
      //callback is every subscriber
      //unreadCount.value pass to subscriber, let themself deside what to do
      callback(unreadCount.value) //unreadCount.value is the parameter of the callback function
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

  // return unsubscribe function
  return () => {
    subscribers.delete(callback)

    // if no subscribers stop polling
    if (subscribers.size === 0) {
      stopPolling()
    }
  }
}

// main Composable function
export const useNotification = () => {
  let unsubscribe = null
//遥控器
  onMounted(() => {
    if (!isPolling.value) {
      startPolling()
    }
    // call subscribe
    //when notifySubscribers execute callback(unreadCount.value) ,unreadCount.value is passed to count
    unsubscribe = subscribe((count) => { //count是形参
      console.log('Notification组件收到未读数:', count)
    })
  })
  onUnmounted(() => {
    // when component unmount, unsubscribe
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

// function to notify page to update
export const notificationUpdated = () => {
  refreshUnreadCount()
}

// export state, for components to use directly
export { unreadCount }
