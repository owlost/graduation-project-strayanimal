<template>
  <div class="my-activities-container">
    <!-- 头部 -->
    <el-header class="header">
      <el-button
        type="text"
        @click="goBack"
        class="back-button"
      >
        <el-icon><ArrowLeft /></el-icon>
      </el-button>
      <span class="header-title">我的活动</span>
      <div class="header-placeholder"></div>
    </el-header>

    <!-- 标签页 -->
    <el-tabs v-model="activeTab" class="activity-tabs">
      <el-tab-pane label="已报名" name="enrolled">
        <div v-if="loading" class="loading-container">
          <el-skeleton :rows="3" animated />
        </div>
        <div v-else-if="enrolledActivities.length === 0" class="empty-container">
          <el-empty description="暂无已报名的活动" />
        </div>
        <div v-else class="activity-list">
          <div
            v-for="activity in enrolledActivities"
            :key="activity.id"
            class="activity-card"
            @click="goToActivityDetail(activity.id)"
          >
            <div class="activity-image">
              <img
                :src="getActivityImage(activity)"
                :alt="activity.title"
                class="activity-img"
              >
              <el-tag
                :type="getStatusTagType(activity.status)"
                class="status-tag"
              >
                {{ getStatusText(activity.status) }}
              </el-tag>
            </div>
            <div class="activity-content">
              <h3 class="activity-title">{{ activity.title }}</h3>
              <div class="activity-info">
                <div class="info-item">
                  <el-icon class="info-icon"><Calendar /></el-icon>
                  <span>{{ formatDateTime(activity.startTime) }}</span>
                </div>
                <div class="info-item">
                  <el-icon class="info-icon"><Location /></el-icon>
                  <span>{{ activity.locationText }}</span>
                </div>
                <div class="info-item">
                  <el-icon class="info-icon"><Clock /></el-icon>
                  <span>{{ activity.volunteerHoursCredit }}小时志愿时长</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="已完成" name="completed">
        <div v-if="loading" class="loading-container">
          <el-skeleton :rows="3" animated />
        </div>
        <div v-else-if="completedActivities.length === 0" class="empty-container">
          <el-empty description="暂无已完成的活动" />
        </div>
        <div v-else class="activity-list">
          <div
            v-for="activity in completedActivities"
            :key="activity.id"
            class="activity-card completed"
            @click="goToActivityDetail(activity.id)"
          >
            <div class="activity-image">
              <img
                :src="getActivityImage(activity)"
                :alt="activity.title"
                class="activity-img"
              >
              <el-tag type="success" class="status-tag">已完成</el-tag>
            </div>
            <div class="activity-content">
              <h3 class="activity-title">{{ activity.title }}</h3>
              <div class="activity-info">
                <div class="info-item">
                  <el-icon class="info-icon"><Calendar /></el-icon>
                  <span>{{ formatDateTime(activity.startTime) }}</span>
                </div>
                <div class="info-item">
                  <el-icon class="info-icon"><Location /></el-icon>
                  <span>{{ activity.locationText }}</span>
                </div>
                <div class="info-item completed-hours">
                  <el-icon class="info-icon"><SuccessFilled /></el-icon>
                  <span>已获得 {{ activity.volunteerHoursCredit }}小时</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import api from '@/api/request'
import { ArrowLeft, Calendar, Location, Clock, SuccessFilled } from '@element-plus/icons-vue'

const router = useRouter()
const activeTab = ref('enrolled')
const loading = ref(true)
const enrolledActivities = ref([])
const completedActivities = ref([])

const backendBaseUrl = 'http://localhost:8080'

const goBack = () => {
  router.back()
}

const goToActivityDetail = (activityId) => {
  router.push(`/activity/${activityId}`)
}

const getActivityImage = (activity) => {
  if (activity.imageUrls && activity.imageUrls.length > 0) {
    const url = activity.imageUrls[0]
    return url.startsWith('http') ? url : backendBaseUrl + url
  }
  return 'https://placehold.co/400x200?text=No+Image'
}

const formatDateTime = (dateTimeStr) => {
  if (!dateTimeStr) return '待定'
  const date = new Date(dateTimeStr)
  return date.toLocaleString('zh-CN', {
    month: 'long',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const getStatusTagType = (status) => {
  switch (status) {
    case 'UPCOMING': return 'primary'
    case 'ONGOING': return 'success'
    case 'ENDED': return 'info'
    case 'CANCELLED': return 'danger'
    default: return 'info'
  }
}

const getStatusText = (status) => {
  switch (status) {
    case 'UPCOMING': return '即将开始'
    case 'ONGOING': return '进行中'
    case 'ENDED': return '已结束'
    case 'CANCELLED': return '已取消'
    default: return '未知状态'
  }
}

const fetchMyActivities = async () => {
  loading.value = true
  try {
    // 获取已报名的活动
    const enrolledRes = await api.get('/activity_signup/myEnrollments')
    if (enrolledRes.success) {
      enrolledActivities.value = enrolledRes.data || []
    }

    // 获取已完成的活动（已签到的活动）
    const completedRes = await api.get('/activity_checkin/myCheckedInActivities')
    if (completedRes.success) {
      completedActivities.value = completedRes.data || []
    }
  } catch (error) {
    console.error('获取我的活动失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchMyActivities()
})
</script>

<style scoped>
.my-activities-container {
  max-width: 480px;
  margin: 0 auto;
  background-color: #f9fafb;
  min-height: 100vh;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #fff;
  border-bottom: 1px solid #e5e7eb;
  padding: 16px;
  height: auto;
}

.back-button {
  font-size: 20px;
  color: #374151;
  padding: 8px;
  transition: all 0.2s ease;
}

.back-button:hover {
  color: #111827;
  background-color: #f3f4f6;
}

.header-title {
  font-size: 18px;
  font-weight: 600;
  color: #111827;
}

.header-placeholder {
  width: 36px;
}

.activity-tabs {
  background: #fff;
  padding: 0 16px;
}

.activity-tabs :deep(.el-tabs__header) {
  margin: 0;
}

.activity-tabs :deep(.el-tabs__nav-wrap) {
  padding: 0;
}

.loading-container, .empty-container {
  padding: 40px 16px;
}

.activity-list {
  padding: 16px;
  background: #f9fafb;
}

.activity-card {
  background: #fff;
  border-radius: 12px;
  margin-bottom: 16px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  cursor: pointer;
  transition: all 0.2s ease;
}

.activity-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
}

.activity-card:active {
  transform: translateY(0);
}

.activity-card.completed {
  border: 1px solid #67c23a;
}

.activity-image {
  position: relative;
  height: 120px;
  overflow: hidden;
}

.activity-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.status-tag {
  position: absolute;
  top: 8px;
  right: 8px;
  border-radius: 4px;
  font-size: 12px;
}

.activity-content {
  padding: 16px;
}

.activity-title {
  font-size: 16px;
  font-weight: 600;
  color: #111827;
  margin: 0 0 12px 0;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  overflow: hidden;
}

.activity-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.info-item {
  display: flex;
  align-items: center;
  font-size: 13px;
  color: #6b7280;
}

.info-item.completed-hours {
  color: #67c23a;
  font-weight: 500;
}

.info-icon {
  margin-right: 6px;
  font-size: 14px;
}
</style>
