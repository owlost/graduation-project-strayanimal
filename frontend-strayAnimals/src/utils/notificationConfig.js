/**
 * 通知类型配置
 * 统一管理所有通知类型的显示配置
 */

export const NOTIFICATION_TYPES = {
  // 基础通知
  SIGNUP_SUCCESS: {
    text: 'Registration Success',
    tag: 'success',
    icon: 'SuccessFilled',
    color: '#67C23A'
  },

  // 活动提醒（仅保留24小时、30分钟和立即提醒）
  ACTIVITY_REMINDER_24H: {
    text: 'Activity Reminder',
    tag: 'warning',
    icon: 'Bell',
    color: '#409EFF'
  },
  ACTIVITY_REMINDER_30MIN: {
    text: 'Urgent Reminder',
    tag: 'danger',
    icon: 'Warning',
    color: '#F56C6C'
  },
  ACTIVITY_REMINDER_IMMEDIATE: {
    text: 'Immediate Reminder',
    tag: 'danger',
    icon: 'Warning',
    color: '#F56C6C'
  }
}

/**
 * 获取通知类型配置
 */
export const getNotificationConfig = (type) => {
  return NOTIFICATION_TYPES[type] || {
    text: 'Notification',
    tag: 'info',
    icon: 'InfoFilled',
    color: '#909399'
  }
}

/**
 * 获取通知类型文本
 */
export const getNotificationTypeText = (type) => {
  return getNotificationConfig(type).text
}

/**
 * 获取通知类型标签颜色
 */
export const getNotificationTypeTag = (type) => {
  return getNotificationConfig(type).tag
}

/**
 * 获取通知图标
 */
export const getNotificationIcon = (type) => {
  return getNotificationConfig(type).icon
}

/**
 * 获取通知颜色
 */
export const getNotificationColor = (type) => {
  return getNotificationConfig(type).color
}
