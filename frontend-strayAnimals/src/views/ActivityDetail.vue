<template>
  <div v-if="activity" class="activity-detail-container">
    <!-- 头部图片与返回按钮 -->
    <div class="header-image-container">
      <el-carousel v-if="activity.imageUrls && activity.imageUrls.length > 0" height="224px" arrow="never">
        <el-carousel-item v-for="(url, index) in activity.imageUrls" :key="index">
          <img :src="fullImageUrl(url)" :alt="'活动图片 ' + (index + 1)" class="header-image">
        </el-carousel-item>
      </el-carousel>
      <img v-else src="https://placehold.co/800x600?text=No+Image" alt="默认图片" class="header-image">
      <div class="header-overlay"></div>
      <el-button class="back-button" circle icon="ArrowLeft" @click="goBack"></el-button>
    </div>

    <!-- 主要内容区 -->
    <main class="main-content">
      <!-- 标题和类型 -->
      <section class="mb-6">
        <el-tag type="primary" size="large" effect="light" round>{{ activity.activityTypeName || '活动' }}</el-tag>
        <h1 class="title">{{ activity.title }}</h1>
      </section>

      <!-- 关键信息 -->
      <section class="space-y-5 mb-6">
        <div class="info-item">
          <div class="info-icon-wrapper bg-blue-100">
            <el-icon :size="20" class="text-blue-600"><Calendar /></el-icon>
          </div>
          <div class="info-text">
            <h3 class="info-title">日期与时间</h3>
            <p class="info-content">{{ formatDateTimeRange(activity.startTime, activity.endTime) }}</p>
          </div>
        </div>
        <div class="info-item">
          <div class="info-icon-wrapper bg-blue-100">
            <el-icon :size="20" class="text-blue-600"><Location /></el-icon>
          </div>
          <div class="info-text">
            <h3 class="info-title">活动地点</h3>
            <p class="info-content">{{ activity.locationText }}</p>
          </div>
        </div>
      </section>

      <!-- 地图 -->
      <section id="map" class="map-container mb-6"></section>

      <!-- 活动描述 -->
      <section class="mb-6">
        <h3 class="section-title">关于活动</h3>
        <p class="description">{{ activity.description || '暂无详细描述。' }}</p>
      </section>

      <!-- 志愿者信息 -->
      <section>
        <h3 class="section-title">志愿者信息</h3>
        <div class="volunteer-info-card">
          <div class="volunteer-info-item">
            <p class="font-semibold text-gray-800">可用名额</p>
            <p class="text-2xl font-bold text-blue-600">
              {{ activity.availableSlots }}
              <span class="text-base font-normal text-gray-500">/ {{ activity.totalSlots }}</span>
            </p>
          </div>
          <div class="volunteer-info-item">
            <p class="font-semibold text-gray-800">志愿时长</p>
            <p class="text-2xl font-bold text-blue-600">
              {{ activity.volunteerHoursCredit }}
              <span class="text-base font-normal text-gray-500">小时</span>
            </p>
          </div>
        </div>
      </section>
    </main>

    <!-- 底部悬浮按钮 -->
    <div class="bottom-bar">
      <!-- 未签到时显示报名和签到按钮 -->
      <div v-if="!checkInStatus.hasCheckedIn" class="button-row">
        <el-button
          type="primary"
          @click="activitySignup"
          class="signup-button"
          size="large"
          round
        >
          立即报名 ({{ activity.availableSlots }}个名额剩余)
        </el-button>

        <!-- 签到按钮 - 只有志愿者且活动已开始时才显示 -->
        <el-button
          v-if="canCheckIn"
          type="success"
          @click="handleCheckIn"
          class="checkin-button"
          size="large"
          round
          :loading="checkInLoading"
        >
          {{ checkInLoading ? '签到中...' : '现场签到' }}
        </el-button>
      </div>

      <!-- 已签到时显示状态 -->
      <div v-else class="checked-in-status">
        <div class="success-card-compact">
          <div class="success-header">
            <el-icon :size="18" color="#67c23a"><SuccessFilled /></el-icon>
            <span class="success-text">已签到</span>
            <el-button
              type="text"
              size="small"
              @click="checkSignUpAndCheckInStatus(activity.id)"
              class="refresh-btn"
            >
              刷新
            </el-button>
          </div>
          <div class="checkin-details-compact">
            <span>{{ formatCheckInTime(checkInStatus.checkInTime) }}</span>
            <span>获得 {{ checkInStatus.awardedHours || activity.volunteerHoursCredit }} 小时</span>
          </div>
        </div>
      </div>
    </div>
  </div>
  <div v-else class="loading-container">
    <el-skeleton :rows="5" animated />
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import api from '@/api/request';
import 'leaflet/dist/leaflet.css';
import L from 'leaflet';
import { Calendar, Location, SuccessFilled } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';
import { isLoggedIn, requireLogin } from '@/utils/authUtils';

const route = useRoute();
const router = useRouter();
const activity = ref(null);
const checkInStatus = ref({ hasCheckedIn: false });
const checkInLoading = ref(false);
const userLocation = ref({ latitude: null, longitude: null });
const backendBaseUrl = 'http://localhost:8080';

const fullImageUrl = (url) => {
  if (!url) return '';
  return url.startsWith('http') ? url : backendBaseUrl + url;
};

const goBack = () => {
  router.back();
};

// 判断是否可以签到
const canCheckIn = computed(() => {
  if (!activity.value || !isLoggedIn()) return false;

  // 检查当前时间是否在活动期间
  const now = new Date();
  const startTime = new Date(activity.value.startTime);
  const endTime = new Date(activity.value.endTime);

  return now >= startTime && now <= endTime;
});

const formatDateTimeRange = (start, end) => {
  if (!start || !end) return '待定';
  const startDate = new Date(start);
  const endDate = new Date(end);
  const startStr = startDate.toLocaleString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', hour: '2-digit', minute: '2-digit' });
  const endStr = endDate.toLocaleString('zh-CN', { hour: '2-digit', minute: '2-digit' });
  return `${startStr} - ${endStr}`;
};

const formatCheckInTime = (timeString) => {
  if (!timeString) return '';
  return new Date(timeString).toLocaleString('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  });
};

let map = null;
const initMap = () => {
  if (!activity.value || !activity.value.latitude || !activity.value.longitude) return;

  // 使用 nextTick 确保DOM已更新
  nextTick(() => {
    const mapContainer = document.getElementById('map');
    if (mapContainer && !map) {
      map = L.map('map').setView([activity.value.latitude, activity.value.longitude], 15);
      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '© OpenStreetMap contributors'
      }).addTo(map);
      L.marker([activity.value.latitude, activity.value.longitude]).addTo(map)
        .bindPopup(activity.value.locationText || '活动地点')
        .openPopup();
    }
  });
};

onMounted(async () => {
  const activityId = route.params.id;
  if (activityId) {
    try {
      const res = await api.get(`/group_activity/${activityId}`);
      if (res.success) {
        activity.value = res.data;
        initMap(); // 数据加载后初始化地图

        // 如果用户已登录，检查签到状态
        if (isLoggedIn()) {
          await checkSignUpAndCheckInStatus(activityId);
        }
      } else {
        console.error('获取活动详情失败:', res.errorMsg);
      }
    } catch (error) {
      console.error('获取活动详情异常:', error);
    }
  }
});

// 检查签到状态
const checkSignUpAndCheckInStatus = async (activityId) => {
  try {
    const res = await api.get(`/activity_checkin/status/${activityId}`);
    if (res.success) {
      checkInStatus.value = res.data;
      console.log('签到状态已更新:', checkInStatus.value);
    }
  } catch (error) {
    console.error('获取签到状态失败:', error);
    // 获取状态失败时，重置为未签到状态
    checkInStatus.value = { hasCheckedIn: false };
  }
};

// 获取用户位置
const getUserLocation = () => {
  return new Promise((resolve, reject) => {
    if (navigator.geolocation) {
      navigator.geolocation.getCurrentPosition(
        (position) => {
          const location = {
            latitude: position.coords.latitude,
            longitude: position.coords.longitude
          };
          userLocation.value = location;
          resolve(location);
        },
        (error) => {
          console.error('获取位置失败:', error);
          ElMessage.error('获取位置失败，请确保已允许位置权限');
          reject(error);
        },
        {
          enableHighAccuracy: true,
          timeout: 10000,
          maximumAge: 60000
        }
      );
    } else {
      const error = new Error('浏览器不支持地理位置获取');
      ElMessage.error('浏览器不支持地理位置获取');
      reject(error);
    }
  });
};

// 处理签到
const handleCheckIn = async () => {
  if (!requireLogin(router, route.fullPath, '请先登录才能签到')) {
    return;
  }

  checkInLoading.value = true;

  try {
    // 获取用户当前位置
    const location = await getUserLocation();

    // 调用签到API
    const res = await api.post(`/activity_checkin/checkin/${activity.value.id}`, {
      latitude: location.latitude,
      longitude: location.longitude
    });

    if (res.success) {
      // 显示成功消息
      ElMessage.success(`签到成功！获得${res.data.awardedHours}小时志愿时长`);

      // 重新从服务器获取签到状态，确保状态同步
      await checkSignUpAndCheckInStatus(activity.value.id);
    }
  } catch (error) {
    console.error('签到失败:', error);
    if (!error.message || error.message === 'Network Error') {
      ElMessage.error('签到失败，请检查网络连接');
    }
  } finally {
    checkInLoading.value = false;
  }
};

const activitySignup = async() => {
  // 检查是否已登录
  if (!requireLogin(router, route.fullPath, '请先登录才能报名参加活动')) {
    return;
  }

  try {
    const res = await api.post(`/activity_signup//enrollActivity/${activity.value.id}`);
    if (res.success) {
      activity.value.availableSlots -= 1;
      ElMessage.success("报名成功! 报名ID: " + res.data);
    }
    // 移除 else 分支，因为 request.js 已经处理了 success: false 的情况
  } catch (error) {
    // 只处理真正的网络错误（request.js 没有处理的错误）
    console.error('报名失败:', error);
    // 只有在网络错误时才显示提示，业务逻辑错误已由 request.js 处理
    if (!error.message || error.message === 'Network Error') {
      ElMessage.error('报名失败，请检查网络连接');
    }
  }
};
</script>

<style scoped>
.activity-detail-container {
  max-width: 480px;
  margin: 0 auto;
  background-color: #ffffff;
  min-height: 100vh;
  padding-bottom: 90px; /* 为底部栏留出空间 */
}

.header-image-container {
  position: relative;
  height: 224px;
}

.header-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.header-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(0,0,0,0.4), transparent);
}

.back-button {
  position: absolute;
  top: 16px;
  left: 16px;
  background-color: rgba(0, 0, 0, 0.3) !important;
  color: white !important;
  border: none;
}
.back-button:hover {
  background-color: rgba(0, 0, 0, 0.5) !important;
}

.main-content {
  padding: 20px;
}

.title {
  font-size: 2rem;
  font-weight: 700;
  color: #1f2937;
  margin-top: 8px;
}

.info-item {
  display: flex;
  align-items: flex-start;
}

.info-icon-wrapper {
  padding: 8px;
  border-radius: 8px;
}

.info-text {
  margin-left: 16px;
}

.info-title {
  font-weight: 600;
  color: #374151;
}

.info-content {
  color: #4b5563;
  margin-top: 2px;
}

.map-container {
  height: 160px;
  border-radius: 12px;
  overflow: hidden;
  background-color: #f3f4f6;
}

.section-title {
  font-size: 1.25rem;
  font-weight: 700;
  color: #1f2937;
  margin-bottom: 8px;
}

.description {
  color: #4b5563;
  line-height: 1.6;
}

.volunteer-info-card {
  background-color: #f9fafb;
  border-radius: 12px;
  padding: 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.volunteer-info-item {
  text-align: center;
}

.bottom-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  max-width: 480px;
  margin: 0 auto;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(8px);
  padding: 16px;
  border-top: 1px solid #e5e7eb;
}

.signup-button {
  width: 100%;
  font-weight: 600;
}

.button-row {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.checkin-button {
  width: 100%;
  font-weight: 600;
}

.checked-in-status {
  padding: 8px 0;
}

.success-card-compact {
  background: rgba(103, 194, 58, 0.1);
  border: 1px solid #67c23a;
  border-radius: 8px;
  padding: 12px 16px;
}

.success-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.success-text {
  color: #67c23a;
  font-size: 16px;
  font-weight: 600;
  flex: 1;
  margin-left: 6px;
  text-align: left;
}

.refresh-btn {
  padding: 0;
  font-size: 12px;
  color: #409eff;
}

.checkin-details-compact {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #666;
}

.checkin-details-compact span {
  flex: 1;
  text-align: left;
}

.checkin-details-compact span:last-child {
  text-align: right;
  color: #67c23a;
  font-weight: 500;
}

.loading-container {
  padding: 20px;
}
</style>
