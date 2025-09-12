<template>
  <footer class="bottom-nav">
    <div class="nav-bar">
      <div class="nav-slot">
        <el-button class="nav-item" :class="{active: active === 'home'}" type="text" @click="onSelect('home')">
          <el-icon :size="24"><LocationFilled /></el-icon>
          <span>Map</span>
        </el-button>
      </div>

      <div class="nav-slot">
        <el-button class="nav-item" :class="{active: active === 'activity'}" type="text" @click="onSelect('activity')">
          <el-icon :size="24"><Calendar /></el-icon>
          <span>Activities</span>
        </el-button>
      </div>

      <div class="nav-slot center-slot">
        <el-button class="publish-btn" type="primary" circle @click="onSelect('publish')">
          <el-icon :size="32"><CirclePlusFilled /></el-icon>
        </el-button>
      </div>

      <div class="nav-slot">
        <el-button class="nav-item" :class="{active: active === 'notice'}" type="text" @click="onSelect('notice')">
          <el-badge :value="unreadCount" :hidden="unreadCount === 0">
            <el-icon :size="24"><Bell /></el-icon>
          </el-badge>
          <span>Notifications</span>
        </el-button>
      </div>

      <div class="nav-slot">
        <el-button class="nav-item" :class="{active: active === 'my'}" type="text" @click="onSelect('my')">
          <el-icon :size="24"><User /></el-icon>
          <span>Profile</span>
        </el-button>
      </div>
    </div>
  </footer>
</template>

<script setup>
import { defineProps } from 'vue'
import { LocationFilled, Calendar, CirclePlusFilled, Bell, User } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { useNotification } from '@/composables/useNotification'

const router = useRouter()

// Get props from parent component
defineProps({
  active: {
    type: String,
    default: 'home'
  }
})

// Use unified notification state management
const { unreadCount, refreshUnreadCount } = useNotification()

const onSelect = (key) => {
  const routes = {
    'home': '/map',
    'activity': '/activity',
    'publish': '/publish',
    'notice': '/notice',
    'my': '/my'
  }

  if (routes[key]) {
    router.push(routes[key])
  }

  // If click notification button, refresh unread count right away
  if (key === 'notice') {
    setTimeout(refreshUnreadCount, 100)
  }
}

// Expose refresh method for parent component to use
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
  background: #fff;
  border-top: 1px solid #e5e7eb;
  z-index: 2000;
  height: 64px;
  box-shadow: 0 -2px 8px rgba(0,0,0,0.04);
}

.nav-bar {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 12px;
  position: relative; /* for floating publish button */
}

.nav-slot {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: center;
}

.center-slot {
  position: relative;
}

.nav-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #6b7280;
  font-size: 12px;
  background: none;
  border: none;
}

.nav-item.active { color: #2563eb; font-weight: 700; }

.publish-btn {
  position: absolute;
  left: 50%;
  transform: translateX(-50%) translateY(-18px);
  z-index: 2001;
  background: #2563eb !important;
  color: #fff !important;
}
</style>
