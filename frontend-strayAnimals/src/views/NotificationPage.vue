<template>
  <div class="notification-page">
    <div class="page-header">
      <span class="page-title">Notifications</span>
      <div class="header-actions">
        <el-button
          v-if="notifications.length > 0"
          size="small"
          type="primary"
          @click="markAllAsRead"
          :loading="markingAll"
        >
          Mark All Read
        </el-button>
        <el-button
          v-if="notifications.length > 0"
          size="small"
          type="danger"
          @click="clearAll"
          :loading="clearing"
        >
          Clear All
        </el-button>
      </div>
    </div>

    <el-card class="notifications-card" shadow="hover" v-loading="loading">
      <el-empty
        v-if="!loading && notifications.length === 0"
        :image-size="0"
        description="You don't have any notifications yet."
      />

      <div v-else class="notifications-list">
        <div
          v-for="notification in notifications"
          :key="notification.notificationId"
          :class="['notification-item', { 'unread': !notification.isRead }]"
          @click="markAsRead(notification.notificationId)"
        >
          <div class="notification-content">
            <div class="notification-header">
              <span class="notification-title">{{ notification.title }}</span>
              <el-text class="notification-time" size="small" type="info">
                {{ formatTime(notification.createTime) }}
              </el-text>
            </div>
            <el-text class="notification-message">{{ notification.content }}</el-text>

            <div
              v-if="notification.extraData && notification.extraData.activityTitle"
              class="activity-details"
            >
              <el-text size="small">
                <strong>Time:</strong> {{ formatActivityTime(notification.extraData.startTime) }}
              </el-text>
              <el-text v-if="notification.extraData.location" size="small">
                <strong>Location:</strong> {{ notification.extraData.location }}
              </el-text>
            </div>
          </div>

          <el-button
            size="small"
            type="danger"
            text
            @click.stop="deleteNotification(notification.notificationId)"
          >
            Delete
          </el-button>
        </div>
      </div>
    </el-card>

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
import {
  getNotificationTypeTag,
  getNotificationTypeText,
} from '@/utils/notificationConfig'
import { notificationUpdated } from '@/composables/useNotification'
import BottomNav from '@/components/BottomNav.vue'

export default {
  name: 'NotificationPage',
  components: {
    BottomNav,
  },
  setup() {
    const notifications = ref([])
    const loading = ref(false)
    const markingAll = ref(false)
    const clearing = ref(false)

    const handleApiError = (error, operation) => {
      console.error(`${operation} failed:`, error)
      ElMessage.error(`${operation} failed, please try again later`)
    }

    const triggerNotificationUpdate = () => {
      notificationUpdated()
    }

    const loadNotifications = async () => {
      try {
        loading.value = true
        const response = await getNotifications()
        if (response.success) {
          notifications.value = response.data || []
        }
      } catch (error) {
        handleApiError(error, 'Load notifications')
      } finally {
        loading.value = false
      }
    }

    const markAsRead = async (notificationId) => {
      try {
        // Find the notification first to avoid API call if already read
        const notification = notifications.value.find(n => n.notificationId === notificationId);
        if (notification && !notification.isRead) {
          const response = await markAsReadApi(notificationId)
          if (response.success) {
            notification.isRead = true
            triggerNotificationUpdate()
          }
        }
      } catch (error) {
        handleApiError(error, 'Mark notification')
      }
    }

    const markAllAsRead = async () => {
      try {
        markingAll.value = true
        const response = await markAsReadApi()
        if (response.success) {
          notifications.value.forEach(notification => {
            notification.isRead = true
          })
          triggerNotificationUpdate()
          ElMessage.success('All notifications marked as read')
        }
      } catch (error) {
        handleApiError(error, 'Mark all notifications')
      } finally {
        markingAll.value = false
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
        if (error !== 'cancel') {
          handleApiError(error, 'Delete notification')
        }
      }
    }

    const clearAll = async () => {
      try {
        await ElMessageBox.confirm('Are you sure you want to clear all notifications?', 'Warning', {
          confirmButtonText: 'Clear All',
          cancelButtonText: 'Cancel',
          type: 'warning'
        })
        clearing.value = true
        const response = await clearAllNotifications()
        if (response.success) {
          notifications.value = []
          triggerNotificationUpdate()
          ElMessage.success('All notifications cleared')
        }
      } catch (error) {
        if (error !== 'cancel') {
          handleApiError(error, 'Clear notifications')
        }
      } finally {
        clearing.value = false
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
      loading,
      markingAll,
      clearing,
      markAsRead,
      markAllAsRead,
      deleteNotification,
      clearAll,
      formatTime,
      formatActivityTime,
      getNotificationTypeTag,
      getNotificationTypeText,
    }
  },
}
</script>

<style scoped>
.notification-page {
  min-height: 100vh;
  background: #f5f7fa;
  padding: 16px;
  box-sizing: border-box;
}
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.page-title {
  font-size: 20px;
  font-weight: 600;
}
.notifications-card {
  margin-bottom: 80px;
}
.notification-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 8px;
  border-bottom: 1px solid #e4e7ed;
  cursor: pointer;
}
.notifications-list .notification-item:last-child {
  border-bottom: none;
}
.notification-item.unread {
  background-color: #f5f7fa;
  font-weight: 600;
}
.notification-content {
  flex: 1;
}
.notification-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}
.notification-title {
  font-size: 14px;
}
.notification-message {
  margin-top: 4px;
  color: #606266;
  font-weight: normal; /* Unread text shouldn't be bold */
}
.activity-details {
  margin-top: 10px;
  padding: 8px;
  border-radius: 4px;
  background-color: #f9f9f9;
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-weight: normal; /* Unread text shouldn't be bold */
}
</style>