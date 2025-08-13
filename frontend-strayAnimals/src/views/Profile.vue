<template>
  <el-container class="profile-container" v-if="user">
    <el-header class="header">
      <span class="header-title">我的</span>
      <el-button type="text" icon="el-icon-setting" circle></el-button>
    </el-header>
    <el-main>
      <el-card class="profile-card">
        <el-row align="middle">
          <el-col :span="6">
            <el-avatar :src="user.avatarUrl || defaultAvatar" :size="80" />
          </el-col>
          <el-col :span="18">
            <div class="profile-info">
              <div class="nickname">{{ user.username }}</div>
              <!-- 根据角色显示不同Tag -->
              <el-tag v-if="user.role === 'VOLUNTEER'" type="success" size="small" class="ml-1">认证志愿者</el-tag>
              <el-tag v-else-if="user.role === 'ADMIN'" type="warning" size="small" class="ml-1">管理员</el-tag>
              <el-tag v-else-if="user.role === 'REGULAR_USER'" type="info" size="small" class="ml-1">普通用户</el-tag>
              <el-tag v-else type="info" size="small" class="ml-1">普通用户</el-tag>
            </div>
          </el-col>
        </el-row>
      </el-card>
      <el-row :gutter="12" class="stats-row">
        <el-col :span="8">
          <el-card class="stat-item" shadow="never">
            <div class="stat-value">{{ userStats.volunteerHours || 0 }}h</div>
            <div class="stat-label">志愿时长</div>
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card class="stat-item" shadow="never">
            <div class="stat-value">{{ userStats.rescueCount || 0 }}</div>
            <div class="stat-label">完成救助</div>
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card class="stat-item clickable-stat" shadow="never" @click="navigateToMyActivities">
            <div class="stat-value">{{ userStats.activityCount || 0 }}</div>
            <div class="stat-label">已报名活动</div>
          </el-card>
        </el-col>
      </el-row>
      <el-card class="menu-list">
        <el-menu class="el-menu-vertical-demo" :default-active="''">
          <!-- 根据角色显示不同菜单项 -->
          <el-menu-item v-if="user.role === 'REGULAR_USER'" @click="navigateToBecomeVolunteer">
            <el-icon><UserFilled /></el-icon>
            <span>成为志愿者</span>
          </el-menu-item>
          <el-menu-item @click="onLogout">
            <el-icon><switch-button /></el-icon>
            <span>退出登录</span>
          </el-menu-item>
        </el-menu>
      </el-card>
    </el-main>
  </el-container>
</template>

<script setup>
import { ref, onMounted, defineEmits } from 'vue'
import { useRouter } from 'vue-router'
import api from '@/api/request' // 1. 导入标准api实例，替换axios
import defaultAvatar from '@/assets/defult_avatar.jpg'
import { Document, SwitchButton, UserFilled } from '@element-plus/icons-vue'
import { logout as authLogout } from '@/utils/authUtils'

const router = useRouter()
const emit = defineEmits(['logout'])
const user = ref(null)
const userStats = ref({ volunteerHours: 0, activityCount: 0, rescueCount: 0 })

const fetchUser = async () => {
  try {
    // 2. 使用标准api实例，并简化错误处理，因为它已经在拦截器中处理
    const res = await api.get('/user/me')
    if (res.success) {
      user.value = res.data
      // 3. 在这里打印获取到的用户数据
      console.log('【调试日志 - Profile.vue】: 获取到的用户数据:', user.value)

      // 获取用户统计信息
      await fetchUserStats()
    } else {
      // 拦截器已处理错误信息，这里可以只做登出
      emit('logout')
    }
  } catch (e) {
    // 拦截器会处理网络错误和401，这里主要是为了捕获意外情况
    console.error("fetchUser 失败:", e)
    emit('logout')
  }
}

const fetchUserStats = async () => {
  try {
    const res = await api.get('/user/stats')
    if (res.success) {
      userStats.value = res.data
      console.log('【调试日志 - Profile.vue】: 获取到的用户统计数据:', userStats.value)
    }
  } catch (error) {
    console.error('获取用户统计信息失败:', error)
  }
}

onMounted(fetchUser)

const navigateToBecomeVolunteer = () => {
  router.push('/become_volunteer')
}

const navigateToMyActivities = () => {
  router.push('/my-activities')
}

const onLogout = async () => {
  try {
    // 先调用后端登出接口
    await api.post('/user/logout')
  } catch (error) {
    // 即使后端调用失败，也要清理本地存储
    console.warn('后端登出失败，但继续清理本地存储:', error)
  }

  // 使用 authUtils 清理本地存储
  authLogout()
  emit('logout')
}
</script>

<style scoped>
.profile-container {
  max-width: 480px;
  margin: 0 auto;
  min-height: 100vh;
  background: #f9fafb;
  padding-bottom: 70px;
}
.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #fff;
  border-bottom: 1px solid #e5e7eb;
  font-size: 20px;
  font-weight: bold;
  color: #1f2937;
}
.header-title {
  font-size: 20px;
  font-weight: bold;
}
.profile-card {
  margin: 24px 0 16px 0;
}
.profile-info {
  margin-left: 8px;
  display: flex;
  align-items: center;
}
.nickname {
  font-size: 20px;
  font-weight: bold;
  color: #111827;
  margin-right: 8px;
}
.stats-row {
  margin-bottom: 16px;
}
.stat-item {
  text-align: center;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0,0,0,0.03);
  padding: 12px 0;
}

.clickable-stat {
  cursor: pointer;
  transition: all 0.2s ease;
}

.clickable-stat:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
}

.clickable-stat:active {
  transform: translateY(0);
}
.stat-value {
  font-size: 22px;
  font-weight: bold;
  color: #1f2937;
}
.stat-label {
  font-size: 12px;
  color: #6b7280;
  margin-top: 4px;
}
.menu-list {
  margin-top: 8px;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0,0,0,0.03);
  overflow: hidden;
}
.el-menu {
  border: none;
}
</style>
