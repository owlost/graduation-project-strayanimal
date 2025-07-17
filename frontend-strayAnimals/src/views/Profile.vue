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
            <el-avatar :src="user.avatar || defaultAvatar" :size="80" />
          </el-col>
          <el-col :span="18">
            <div class="profile-info">
              <div class="nickname">{{ user.nickname || user.username }}</div>
              <el-tag type="success" size="small" class="ml-1">认证志愿者</el-tag>
            </div>
          </el-col>
        </el-row>
      </el-card>
      <el-row :gutter="12" class="stats-row">
        <el-col :span="8">
          <el-card class="stat-item" shadow="never">
            <div class="stat-value">{{ user.volunteerHours || 0 }}h</div>
            <div class="stat-label">志愿时长</div>
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card class="stat-item" shadow="never">
            <div class="stat-value">{{ user.rescueCount || 0 }}</div>
            <div class="stat-label">完成救助</div>
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card class="stat-item" shadow="never">
            <div class="stat-value">{{ user.activityCount || 0 }}</div>
            <div class="stat-label">已参与活动</div>
          </el-card>
        </el-col>
      </el-row>
      <el-card class="menu-list">
        <el-menu class="el-menu-vertical-demo" :default-active="''">
          <el-menu-item @click="onQuiz">
            <el-icon><document /></el-icon>
            <span>志愿者答题</span>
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
import defaultAvatar from '@/assets/defult_avatar.jpg'
import axios from 'axios'
import { Document, SwitchButton } from '@element-plus/icons-vue'

const emit = defineEmits(['logout'])
const user = ref(null)

const fetchUser = async () => {
  try {
    const token = localStorage.getItem('token')
    if (!token) throw new Error('no token')
    const res = await axios.get('/api/user/me', {
      headers: { Authorization: token }
    })
    if (res.data && res.data.success && res.data.data) {
      user.value = res.data.data
    } else {
      throw new Error('not login')
    }
  } catch (e) {
    localStorage.removeItem('token')
    emit('logout')
  }
}

onMounted(fetchUser)

const onQuiz = () => {
  // 跳转到志愿者答题页面（待实现）
  alert('跳转到志愿者答题页面')
}
const onLogout = async () => {
  const token = localStorage.getItem('token')
  try {
    await axios.post('/api/user/logout', {}, { headers: { Authorization: token } })
  } catch {}
  localStorage.removeItem('token')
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