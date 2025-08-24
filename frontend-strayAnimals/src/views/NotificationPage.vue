<template>
  <div>
    <div>
      <h1>Notifications</h1>
      <div class="header-actions">
        <el-button v-if="notifications.length > 0" size="small" type="primary" @click="markAllAsRead">
          Mark All Read
        </el-button>
        <el-button v-if="notifications.length > 0" size="small" type="danger" @click="clearAll">
          Clear All
        </el-button>
      </div>
    </div>

    <div>
      <el-empty v-if="notifications.length === 0" description="You don't have any notifications yet." />

      <div v-else>
        <div v-for="notification in notifications" :key="notification.notificationId" class="notification-item">
          <div class="notification-content">
            <div class="notification-header">
              <span class="notification-title" :class="{ 'is-read': notification.isRead }">{{ notification.title
                }}</span>
              <el-text class="notification-time">
                {{ formatTime(notification.createTime) }}
              </el-text>
            </div>
            <el-text>{{ notification.content }}</el-text>

            <div v-if="notification.extraData && notification.extraData.activityTitle" class="activity-details">
              <el-text size="small">
                <strong>Time:</strong> {{ formatActivityTime(notification.extraData.startTime) }}
              </el-text>
              <el-text v-if="notification.extraData.location" size="small">
                <strong>Location:</strong> {{ notification.extraData.location }}
              </el-text>
            </div>
          </div>

          <div class="action-buttons">
            <el-button v-if="!notification.isRead" type="success" size="small"
              @click.stop="markAsRead(notification.notificationId)">
              Mark Read
            </el-button>

            <el-button type="danger" size="small" @click.stop="deleteNotification(notification.notificationId)">
              Delete
            </el-button>
          </div>
        </div>
      </div>
    </div>
    <BottomNav active="notice" />
  </div>
</template>

<script>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getNotifications,
  markAsRead as markAsReadApi,
  deleteNotification as deleteNotificationApi,
  clearAllNotifications,
} from '@/api/notification'

import { notificationUpdated } from '@/composables/useNotification'
import BottomNav from '@/components/BottomNav.vue'

export default {
  name: 'NotificationPage',
  components: {
    BottomNav,
  },
  setup() {
    const notifications = ref([])
    const triggerNotificationUpdate = () => {
      notificationUpdated()
    }

    const loadNotifications = async () => {
      try {
        const response = await getNotifications()
        if (response.success) {
          notifications.value = response.data || []
        }
      } catch (error) {
        console.error('Load notifications:', error)
      }
    }

    const markAsRead = async (notificationId) => {
      try {
        const notification = notifications.value.find(n => n.notificationId === notificationId);
        if (notification && !notification.isRead) {
          const response = await markAsReadApi(notificationId)
          if (response.success) {
            notification.isRead = true
            triggerNotificationUpdate()
          }
        }
      } catch (error) {
        console.error('Mark notification:', error)
      }
    }

    const markAllAsRead = async () => {
      try {
        const response = await markAsReadApi()
        if (response.success) {
          notifications.value.forEach(notification => {
            notification.isRead = true
          })
          triggerNotificationUpdate()
          ElMessage.success('All notifications marked as read')
        }
      } catch (error) {
        console.error('Mark all notifications:', error)
      }
    }

    const deleteNotification = async (notificationId) => {
      try {
        await ElMessageBox.confirm('Are you sure you want to delete this notification?', 'Confirm', {
          confirmButtonText: 'Delete',
          cancelButtonText: 'Cancel',
          type: 'warning'
        })
        const response = await deleteNotificationApi(notificationId)
        if (response.success) {
          notifications.value = notifications.value.filter(n => n.notificationId !== notificationId)
          triggerNotificationUpdate()
          ElMessage.success('Deleted successfully')
        }
      } catch (error) {
        console.error('Delete notification:', error)
      }
    }

    const clearAll = async () => {
      try {
        await ElMessageBox.confirm('Are you sure you want to clear all notifications?', 'Warning', {
          confirmButtonText: 'Clear All',
          cancelButtonText: 'Cancel',
          type: 'warning'
        })
        const response = await clearAllNotifications()
        if (response.success) {
          notifications.value = []
          triggerNotificationUpdate()
          ElMessage.success('All notifications cleared')
        }
      } catch (error) {
        console.error('Clear notifications:', error)
      }
    }

    const formatTime = (timeString) => {
      if (!timeString) return ''
      const date = new Date(timeString)
      const now = new Date()
      const diff = now - date
      if (diff < 60000) { return 'Just now' }
      else if (diff < 3600000) { return Math.floor(diff / 60000) + ' minutes ago' }
      else if (diff < 86400000) { return Math.floor(diff / 3600000) + ' hours ago' }
      else { return date.toLocaleDateString() }
    }

    const formatActivityTime = (timeString) => {
      if (!timeString) return ''
      const date = new Date(timeString);
      if (date.toDateString() === new Date().toDateString()) {
        return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
      }
      return date.toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' });
    }

    onMounted(() => {
      loadNotifications()
    })

    return {
      notifications,
      markAsRead,
      markAllAsRead,
      deleteNotification,
      clearAll,
      formatTime,
      formatActivityTime
    }
  },
}
</script>

<style scoped>
.header-actions {
  display: flex;
  gap: 10px;
}

.notification-item {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 16px 8px;
  border-bottom: 1px solid #e4e7ed;
}

.notification-content {
  flex-grow: 1;
  min-width: 0;
}

.notification-header {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 8px;
  margin-bottom: 4px;
}

.notification-title {
  font-size: 16px;
  /* Slightly larger for better hierarchy */
  font-weight: 500;
}

/* Added to prevent the time from wrapping awkwardly */
.notification-time {
  white-space: nowrap;
  font-size: 12px;
}

.activity-details {
  margin-top: 10px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-weight: normal;
  padding-left: 8px;
  border-left: 2px solid #f0f2f5;
}

.action-buttons {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}

</style>