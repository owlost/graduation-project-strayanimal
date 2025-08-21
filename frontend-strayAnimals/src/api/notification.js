import request from './request'

// get notifications list
export const getNotifications = () => {
  return request({
    method: 'GET',
    url: '/notifications/list'
  })
}

// get unread count
export const getUnreadCount = () => {
  return request({
    method: 'GET',
    url: '/notifications/unread-count'
  })
}

// mark as read
export const markAsRead = (notificationId = null) => {
  return request({
    method: 'POST',
    url: '/notifications/mark-read',
    params: notificationId ? { notificationId } : {}
  })
}

// delete notification
export const deleteNotification = (notificationId) => {
  return request({
    method: 'DELETE',
    url: `/notifications/delete?notificationId=${notificationId}`
  })
}

// clear all notifications
export const clearAllNotifications = () => {
  return request({
    method: 'DELETE',
    url: '/notifications/clear'
  })
}
