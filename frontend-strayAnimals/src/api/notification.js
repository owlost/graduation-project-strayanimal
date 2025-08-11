import request from './request'

/**
 * 通知相关API
 */

// 获取通知列表
export const getNotifications = (offset = 0, limit = 20) => {
  return request({
    method: 'GET',
    url: '/notifications/list',
    params: {
      offset,
      limit
    }
  })
}

// 获取未读通知数量
export const getUnreadCount = () => {
  return request({
    method: 'GET',
    url: '/notifications/unread-count'
  })
}

// 标记通知为已读
export const markAsRead = (notificationId = null) => {
  return request({
    method: 'POST',
    url: '/notifications/mark-read',
    params: notificationId ? { notificationId } : {}
  })
}

// 删除通知
export const deleteNotification = (notificationId) => {
  return request({
    method: 'DELETE',
    url: `/notifications/delete?notificationId=${notificationId}`
  })
}

// 清空所有通知
export const clearAllNotifications = () => {
  return request({
    method: 'DELETE',
    url: '/notifications/clear'
  })
}
