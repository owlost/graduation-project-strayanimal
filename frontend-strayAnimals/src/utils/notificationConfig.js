/**
 * 通知类型配置
 * 统一管理所有通知类型的显示配置
 */

export const NOTIFICATION_TYPES = {
  // 活动相关通知
  SIGNUP_SUCCESS: {
    text: '报名成功',
    tag: 'success',
    icon: 'SuccessFilled',
    color: '#67C23A'
  },
  ACTIVITY_REMINDER_24H: {
    text: '活动提醒',
    tag: 'warning',
    icon: 'Bell',
    color: '#409EFF'
  },
  ACTIVITY_REMINDER_2H: {
    text: '活动提醒',
    tag: 'warning',
    icon: 'Bell',
    color: '#E6A23C'
  },
  ACTIVITY_REMINDER_30MIN: {
    text: '紧急提醒',
    tag: 'danger',
    icon: 'Warning',
    color: '#F56C6C'
  },
  ACTIVITY_REMINDER_IMMEDIATE: {
    text: '立即提醒',
    tag: 'danger',
    icon: 'Warning',
    color: '#F56C6C'
  },
  ACTIVITY_CANCELLED: {
    text: '活动取消',
    tag: 'danger',
    icon: 'CircleClose',
    color: '#F56C6C'
  },
  ACTIVITY_TIME_CHANGED: {
    text: '时间变更',
    tag: 'info',
    icon: 'InfoFilled',
    color: '#409EFF'
  },
  ACTIVITY_THANK_YOU: {
    text: '感谢',
    tag: 'success',
    icon: 'SuccessFilled',
    color: '#67C23A'
  },

  // 测试通知
  TEST_NOTIFICATION: {
    text: '测试通知',
    tag: 'info',
    icon: 'InfoFilled',
    color: '#909399'
  },
  DELAYED_TEST_NOTIFICATION: {
    text: '延时测试',
    tag: 'info',
    icon: 'Bell',
    color: '#409EFF'
  }
}

/**
 * 获取通知类型配置
 */
export const getNotificationConfig = (type) => {
  return NOTIFICATION_TYPES[type] || {
    text: '通知',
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
