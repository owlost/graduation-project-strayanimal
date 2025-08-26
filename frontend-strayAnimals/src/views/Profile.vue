<template>
  <el-container class="profile-container" v-if="user">
    <el-main>
      <el-card>
        <el-row align="middle">
          <el-col :span="6">
            <el-avatar :src="user.avatarUrl || defaultAvatar" :size="80" />
          </el-col>
          <el-col :span="18">
            <div style="display:flex; align-items:center; gap:8px;">
              <span style="font-size:18px; font-weight:600;">{{ user.username }}</span>
              <el-tag v-if="user.role === 'VOLUNTEER'" type="success" size="small">Certified Volunteer</el-tag>
              <el-tag v-else-if="user.role === 'ADMIN'" type="warning" size="small">Administrator</el-tag>
              <el-tag v-else type="info" size="small">Regular User</el-tag>
            </div>
          </el-col>
        </el-row>
      </el-card>

      <el-row :gutter="12" style="margin-top:12px;">
        <el-col :span="8">
          <el-card shadow="never">
            <div style="text-align:center;">
              <div style="font-size:20px; font-weight:600;">{{ userStats.volunteerHours || 0 }}h</div>
              <div style="font-size:12px; color:#606266;">Volunteer Hours Credit</div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card shadow="never">
            <div style="text-align:center;">
              <div style="font-size:20px; font-weight:600;">{{ userStats.rescueCount || 0 }}</div>
              <div style="font-size:12px; color:#606266;">Completed Rescues</div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="8">
          <el-card shadow="never">
            <div style="text-align:center;">
              <div style="font-size:20px; font-weight:600;">{{ userStats.activityCount || 0 }}</div>
              <div style="font-size:12px; color:#606266;">Registered Activities</div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <el-card style="margin-top:12px;">
        <el-menu :default-active="''">
          <el-menu-item v-if="user.role === 'REGULAR_USER'" @click="navigateToBecomeVolunteer">
            <el-icon><UserFilled /></el-icon>
            <span>Become a Volunteer</span>
          </el-menu-item>
          <el-menu-item @click="onLogout">
            <el-icon><switch-button /></el-icon>
            <span>Logout</span>
          </el-menu-item>
        </el-menu>
      </el-card>
    </el-main>
  </el-container>
</template>

<script setup>
import { ref, onMounted, defineEmits } from 'vue'
import { useRouter } from 'vue-router'
import api from '@/api/request'
import defaultAvatar from '@/assets/defult_avatar.jpg'
import { SwitchButton, UserFilled } from '@element-plus/icons-vue'
import { logout as authLogout } from '@/utils/authUtils'

const router = useRouter()
const emit = defineEmits(['logout'])
const user = ref(null)
const userStats = ref({ volunteerHours: 0, activityCount: 0, rescueCount: 0 })

const fetchUser = async () => {
  try {
    const res = await api.get('/user/me')
    if (res.success) {
      user.value = res.data
      await fetchUserStats()
    } else {
      emit('logout')
    }
  } catch (e) {
    emit('logout')
  }
}

const fetchUserStats = async () => {
  try {
    const res = await api.get('/user/stats')
    if (res.success) {
      userStats.value = res.data
    }
  } catch (error) {
    // ignore
  }
}

onMounted(fetchUser)

const navigateToBecomeVolunteer = () => {
  router.push('/become_volunteer')
}

const onLogout = async () => {
  try {
    await api.post('/user/logout')
  } catch (error) {
    // ignore
  }

  authLogout()
  emit('logout')
}
</script>

<style scoped>
.profile-container {
  max-width: 480px;
  margin: 0 auto;
  padding: 12px;
}
</style>
