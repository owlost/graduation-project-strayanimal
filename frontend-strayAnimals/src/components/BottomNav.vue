<template>
  <footer class="bottom-nav">
    <el-row class="nav-bar" align="middle" justify="space-between">
      <el-col :span="5">
        <el-button class="nav-item" :class="{active: active === 'home'}" type="text" @click="onSelect('home')">
          <el-icon :size="24"><LocationFilled /></el-icon>
          <span>Map</span>
        </el-button>
      </el-col>
      <el-col :span="5">
        <el-button class="nav-item" :class="{active: active === 'activity'}" type="text" @click="onSelect('activity')">
          <el-icon :size="24"><Calendar /></el-icon>
          <span>Activities</span>
        </el-button>
      </el-col>
      <el-col :span="4" class="publish-col">
        <el-button class="publish-btn" type="primary" circle @click="onSelect('publish')">
          <el-icon :size="32"><CirclePlusFilled /></el-icon>
        </el-button>
      </el-col>
      <el-col :span="5">
        <el-button class="nav-item" :class="{active: active === 'notice'}" type="text" @click="onSelect('notice')">
          <div class="nav-item-content">
            <el-icon :size="24"><Bell /></el-icon>
            <el-badge :value="unreadCount" :hidden="unreadCount === 0" class="notice-badge">
            </el-badge>
          </div>
          <span>Notifications</span>
        </el-button>
      </el-col>
      <el-col :span="5">
        <el-button class="nav-item" :class="{active: active === 'my'}" type="text" @click="onSelect('my')">
          <el-icon :size="24"><User /></el-icon>
          <span>Profile</span>
        </el-button>
      </el-col>
    </el-row>
  </footer>
</template>

<script setup>
import { defineProps } from 'vue'
import { LocationFilled, Calendar, CirclePlusFilled, Bell, User } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { useNotification } from '@/composables/useNotification'

const router = useRouter()

// 接收父组件传递的props
defineProps({
  active: {
    type: String,
    default: 'home'
  }
})

// 使用统一的通知状态管理
const { unreadCount, refreshUnreadCount } = useNotification()

const onSelect = (key) => {
  const routes = {
    'home': '/map',
    'activity': '/activity',
    'publish': '/publish',  // 需要创建对应路由
    'notice': '/notice',    // 需要创建对应路由
    'my': '/my'
  }

  if (routes[key]) {
    router.push(routes[key])
  }

  // 如果点击的是通知按钮，立即刷新未读数量
  if (key === 'notice') {
    setTimeout(refreshUnreadCount, 100)
  }
}

// 暴露刷新方法给父组件使用
defineExpose({
  refreshUnreadCount
})
</script>

<style scoped>
.bottom-nav {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  width: 100vw;
  margin: 0 auto;
  background: #fff;
  border-top: 1px solid #e5e7eb;
  z-index: 2000; /* 提高 z-index 确保在地图之上 */
  height: 64px;
  box-shadow: 0 -2px 8px rgba(0,0,0,0.04);
}

.nav-bar {
  width: 100%;
  height: 100%;
  margin: 0;
  padding: 0;
}

.el-col {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 0;
}

.nav-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #6b7280;
  font-size: 12px;
  font-weight: 500;
  background: none;
  border: none;
  box-shadow: none;
  height: 56px;
  width: 56px;
  margin: 0 2px;
  transition: color 0.2s;
}

.nav-item-content {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
}

.notice-badge {
  position: absolute;
  top: -8px;
  right: -8px;
  z-index: 10;
}

.notice-badge :deep(.el-badge__content) {
  background-color: #f56565 !important;
  border: 2px solid #fff !important;
  font-size: 10px !important;
  height: 16px !important;
  line-height: 12px !important;
  min-width: 16px !important;
  padding: 0 4px !important;
}

.nav-item.active {
  color: #2563eb;
  font-weight: 700;
}

.publish-col {
  display: flex;
  justify-content: center;
  align-items: flex-end;
  position: relative;
}

.publish-btn {
  position: absolute;
  left: 50%;
  transform: translateX(-50%) translateY(-18px);
  z-index: 2001; /* 确保在底部导航栏之上 */
  background: #2563eb !important;
  color: #fff !important;
  box-shadow: 0 2px 8px rgba(37,99,235,0.15);
  width: 56px;
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32px;
  border-radius: 50%;
  border: none;
}

.publish-btn .el-icon {
  color: #fff;
}
</style>
