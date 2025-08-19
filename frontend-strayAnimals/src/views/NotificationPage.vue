<template>
  <div class="notification-page">
    <!-- 简单标题栏 -->
    <div class="page-header">
      <span class="page-title">Notifications</span>
      <div class="header-actions">
        <el-button
          v-if="notifications.length > 0"
          size="small"
          type="primary"
          @click="markAllAsRead"
          :loading="markingAll"
          :icon="Check"
        >
          Mark All Read
        </el-button>
        <el-button
          v-if="notifications.length > 0"
          size="small"
          type="danger"
          @click="clearAll"
          :loading="clearing"
          :icon="Delete"
        >
          Clear
        </el-button>
      </div>
    </div>

    <!-- 使用 el-card 包装通知列表 -->
    <el-card class="notifications-card" shadow="hover">
      <!-- 加载状态 -->
      <div v-if="loading" class="loading-container">
        <el-skeleton :rows="3" animated />
      </div>

      <!-- 空状态 -->
      <el-empty v-else-if="notifications.length === 0" description="No notifications">
        <template #image>
          <el-icon size="80" color="#C0C4CC">
            <Bell />
          </el-icon>
        </template>
        <template #description>
          <p>When you have new activity notifications, they will be displayed here</p>
        </template>
      </el-empty>

      <!-- 通知列表 -->
      <div v-else class="notifications-list">
        <el-card
          v-for="notification in notifications"
          :key="notification.notificationId"
          :class="['notification-item-card', { 'unread': !notification.isRead }]"
          shadow="hover"
          @click="markAsRead(notification.notificationId)"
        >
          <div class="notification-content-wrapper">
            <!-- 通知图标 -->
            <el-avatar :size="48" class="notification-avatar">
              <el-icon :size="24" :color="getNotificationColor(notification.type)">
                <component :is="getNotificationIcon(notification.type)" />
              </el-icon>
            </el-avatar>

            <!-- 通知内容 -->
            <div class="notification-content">
              <div class="notification-header">
                <span class="notification-title">{{ notification.title }}</span>
                <el-text class="notification-time" size="small" type="info">
                  {{ formatTime(notification.createTime) }}
                </el-text>
              </div>

              <el-text class="notification-message">{{ notification.content }}</el-text>

              <!-- 活动信息卡片 -->
              <el-card
                v-if="notification.extraData && notification.extraData.activityTitle"
                class="activity-info-card"
                shadow="never"
              >
                <div class="activity-info">
                  <div class="activity-detail">
                    <el-icon size="16" color="#67c23a"><Calendar /></el-icon>
                    <el-text size="small">{{ formatActivityTime(notification.extraData.startTime) }}</el-text>
                  </div>
                  <div v-if="notification.extraData.location" class="activity-detail">
                    <el-icon size="16" color="#67c23a"><Location /></el-icon>
                    <el-text size="small">{{ notification.extraData.location }}</el-text>
                  </div>
                </div>
              </el-card>

              <!-- 通知类型标签 -->
              <el-tag
                :type="getNotificationTypeTag(notification.type)"
                size="small"
                class="notification-tag"
              >
                {{ getNotificationTypeText(notification.type) }}
              </el-tag>
            </div>

            <!-- 删除按钮 -->
            <el-button
              class="notification-delete"
              size="small"
              type="danger"
              :icon="Close"
              circle
              @click.stop="deleteNotification(notification.notificationId)"
            />
          </div>
        </el-card>

        <!-- 加载更多 -->
        <div v-if="hasMore" class="load-more-container">
          <el-button
            @click="loadMore"
            :loading="loadingMore"
            type="primary"
            size="large"
            plain
          >
            {{ loadingMore ? 'Loading...' : 'Load More' }}
          </el-button>
        </div>
      </div>
    </el-card>

    <!-- 底部导航栏 -->
    <BottomNav active="notice" />
  </div>
</template>

<script>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Calendar,
  Location,
  InfoFilled,
  Bell,
  Check,
  Delete,
  Close,
  Warning,
  SuccessFilled,
  CircleClose
} from '@element-plus/icons-vue'
import {
  getNotifications,
  markAsRead as markAsReadApi,
  deleteNotification as deleteNotificationApi,
  clearAllNotifications
} from '@/api/notification'
import {
  getNotificationTypeTag,
  getNotificationTypeText,
  getNotificationIcon,
  getNotificationColor
} from '@/utils/notificationConfig'
import { notificationUpdated } from '@/composables/useNotification'
import BottomNav from '@/components/BottomNav.vue'

export default {
  name: 'NotificationPage',
  components: {
    Calendar,
    Location,
    InfoFilled,
    Bell,
    Check,
    Delete,
    Close,
    Warning,
    SuccessFilled,
    CircleClose,
    BottomNav
  },
  setup() {
    const notifications = ref([])
    const loading = ref(false)
    const loadingMore = ref(false)
    const markingAll = ref(false)
    const clearing = ref(false)
    const hasMore = ref(true)
    const currentOffset = ref(0)
    const pageSize = 20

    // 统一错误处理
    const handleApiError = (error, operation) => {
      console.error(`${operation} failed:`, error)
      ElMessage.error(`${operation} failed, please try again later`)
    }

    // 触发通知状态更新
    const triggerNotificationUpdate = () => {
      notificationUpdated()
    }

    // 加载通知列表
    const loadNotifications = async (offset = 0, append = false) => {
      try {
        if (!append) {
          loading.value = true
        } else {
          loadingMore.value = true
        }

        const response = await getNotifications(offset, pageSize)
        if (response.success) {
          const newNotifications = response.data || []

          if (append) {
            notifications.value = [...notifications.value, ...newNotifications]
          } else {
            notifications.value = newNotifications
          }

          // 如果返回的数据少于页面大小，说明没有更多了
          hasMore.value = newNotifications.length === pageSize
          currentOffset.value = offset + newNotifications.length
        }
      } catch (error) {
        handleApiError(error, 'Load notifications')
      } finally {
        loading.value = false
        loadingMore.value = false
      }
    }

    // 加载更多
    const loadMore = () => {
      loadNotifications(currentOffset.value, true)
    }

    // 标记单个通知为已读
    const markAsRead = async (notificationId) => {
      try {
        const response = await markAsReadApi(notificationId)
        if (response.success) {
          // 更新本地状态
          const notification = notifications.value.find(n => n.notificationId === notificationId)
          if (notification) {
            notification.isRead = true
          }
          // 立即触发通知状态更新
          triggerNotificationUpdate()
        }
      } catch (error) {
        handleApiError(error, 'Mark notification')
      }
    }

    // 标记所有通知为已读
    const markAllAsRead = async () => {
      try {
        markingAll.value = true
        const response = await markAsReadApi()
        if (response.success) {
          // 更新本地状态
          notifications.value.forEach(notification => {
            notification.isRead = true
          })
          // 立即触发通知状态更新
          triggerNotificationUpdate()
          ElMessage.success('All notifications marked as read')
        }
      } catch (error) {
        handleApiError(error, 'Mark all notifications')
      } finally {
        markingAll.value = false
      }
    }

    // 删除通知
    const deleteNotification = async (notificationId) => {
      try {
        await ElMessageBox.confirm('Are you sure you want to delete this notification?', 'Confirm', {
          confirmButtonText: 'Delete',
          cancelButtonText: 'Cancel',
          type: 'warning'
        })

        const response = await deleteNotificationApi(notificationId)
        if (response.success) {
          // 从本地列表中移除
          notifications.value = notifications.value.filter(n => n.notificationId !== notificationId)
          // 立即触发通知状态更新
          triggerNotificationUpdate()
          ElMessage.success('Deleted successfully')
        }
      } catch (error) {
        if (error !== 'cancel') {
          handleApiError(error, 'Delete notification')
        }
      }
    }

    // 清空所有通知
    const clearAll = async () => {
      try {
        await ElMessageBox.confirm('Are you sure you want to clear all notifications? This action cannot be undone!', 'Warning', {
          confirmButtonText: 'Clear All',
          cancelButtonText: 'Cancel',
          type: 'warning'
        })

        clearing.value = true
        const response = await clearAllNotifications()
        if (response.success) {
          notifications.value = []
          // 立即触发通知状态更新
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

    // 格式化时间
    const formatTime = (timeString) => {
      if (!timeString) return ''
      const date = new Date(timeString)
      const now = new Date()
      const diff = now - date

      if (diff < 60000) { // 1分钟内
        return 'Just now'
      } else if (diff < 3600000) { // 1小时内
        return Math.floor(diff / 60000) + ' minutes ago'
      } else if (diff < 86400000) { // 24小时内
        return Math.floor(diff / 3600000) + ' hours ago'
      } else {
        return date.toLocaleDateString() + ' ' + date.toLocaleTimeString().slice(0, 5)
      }
    }

    // 格式化活动时间
    const formatActivityTime = (timeString) => {
      if (!timeString) return ''
      const date = new Date(timeString)
      const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']
      return months[date.getMonth()] + ' ' + date.getDate() + ' ' +
             date.getHours() + ':' + String(date.getMinutes()).padStart(2, '0')
    }

    onMounted(() => {
      loadNotifications()
    })

    return {
      notifications,
      loading,
      loadingMore,
      markingAll,
      clearing,
      hasMore,
      loadMore,
      markAsRead,
      markAllAsRead,
      deleteNotification,
      clearAll,
      formatTime,
      formatActivityTime,
      getNotificationTypeTag,
      getNotificationTypeText,
      getNotificationIcon,
      getNotificationColor
    }
  }
}
</script>

<style scoped>
/* 页面主容器 */
.notification-page {
  min-height: 100vh;
  background: #f5f7fa;
  padding: 16px;
  box-sizing: border-box;
}

/* 简单标题栏 */
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}

.header-actions {
  display: flex;
  gap: 8px;
}

/* 通知列表卡片 */
.notifications-card {
  margin-bottom: 80px; /* 为底部导航栏留出空间 */
}

/* 通知项卡片 */
.notification-item-card {
  margin-bottom: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.notification-item-card:hover {
  transform: translateY(-2px);
}

.notification-item-card.unread {
  border-left: 4px solid #409eff;
  background: linear-gradient(135deg, #f0f9ff 0%, #e0f2fe 100%);
}

/* 通知内容布局 */
.notification-content-wrapper {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  position: relative;
}

.notification-avatar {
  flex-shrink: 0;
  background: #f5f7fa;
}

.notification-content {
  flex: 1;
  min-width: 0;
}

.notification-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 8px;
}

.notification-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  line-height: 1.4;
}

.notification-time {
  margin-left: 12px;
  white-space: nowrap;
}

.notification-message {
  margin: 8px 0;
  line-height: 1.6;
}

/* 活动信息卡片 */
.activity-info-card {
  margin: 12px 0;
  background: #f8f9fa;
  border-left: 3px solid #67c23a;
}

.activity-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.activity-detail {
  display: flex;
  align-items: center;
  gap: 6px;
}

/* 通知标签 */
.notification-tag {
  margin-top: 8px;
}

/* 删除按钮 */
.notification-delete {
  position: absolute;
  top: 0;
  right: 0;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.notification-item-card:hover .notification-delete {
  opacity: 1;
}

/* 加载更多容器 */
.load-more-container {
  text-align: center;
  padding: 16px;
}

/* 加载状态 */
.loading-container {
  padding: 40px;
  text-align: center;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .notification-page {
    padding: 12px;
  }

  .page-header {
    /* 保持水平布局，让标题和按钮在同一行 */
    flex-direction: row;
    align-items: center;
    gap: 8px;
  }

  .page-title {
    font-size: 16px;
    flex: 1; /* 让标题占据剩余空间 */
  }

  .header-actions {
    justify-content: flex-end;
    gap: 6px; /* 移动端按钮间距稍小一些 */
  }

  .notification-content-wrapper {
    gap: 8px;
  }

  .notification-title {
    font-size: 13px;
  }
}
</style>
