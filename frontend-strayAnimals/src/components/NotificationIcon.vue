<template>
  <div class="notification-icon" @click="goToNotifications">
    <el-badge :value="unreadCount" :hidden="unreadCount === 0" :max="99">
      <el-icon size="20" color="#606266">
        <Bell />
      </el-icon>
    </el-badge>
  </div>
</template>

<script>
import { useRouter } from 'vue-router'
import { Bell } from '@element-plus/icons-vue'
import { useNotification } from '@/composables/useNotification'

export default {
  name: 'NotificationIcon',
  components: {
    Bell
  },
  setup() {
    const router = useRouter()
    const { unreadCount } = useNotification()

    // 跳转到通知页面
    const goToNotifications = () => {
      router.push('/notice')
    }

    return {
      unreadCount,
      goToNotifications
    }
  }
}
</script>

<style scoped>
.notification-icon {
  cursor: pointer;
  padding: 8px;
  border-radius: 4px;
  transition: background-color 0.3s ease;
}

.notification-icon:hover {
  background-color: #f5f7fa;
}
</style>
