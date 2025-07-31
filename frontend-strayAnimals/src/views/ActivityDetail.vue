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
      <el-button type="primary" @click="activitySignup" class="signup-button" size="large" round>
        立即报名 ({{ activity.availableSlots }}个名额剩余)
      </el-button>
    </div>
  </div>
  <div v-else class="loading-container">
    <el-skeleton :rows="5" animated />
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import api from '@/api/request';
import 'leaflet/dist/leaflet.css';
import L from 'leaflet';
import { Calendar, Location } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';
import { isLoggedIn, requireLogin } from '@/utils/authUtils';

const route = useRoute();
const router = useRouter();
const activity = ref(null);
const backendBaseUrl = 'http://localhost:8080';

const fullImageUrl = (url) => {
  if (!url) return '';
  return url.startsWith('http') ? url : backendBaseUrl + url;
};

const goBack = () => {
  router.back();
};

const formatDateTimeRange = (start, end) => {
  if (!start || !end) return '待定';
  const startDate = new Date(start);
  const endDate = new Date(end);
  const startStr = startDate.toLocaleString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', hour: '2-digit', minute: '2-digit' });
  const endStr = endDate.toLocaleString('zh-CN', { hour: '2-digit', minute: '2-digit' });
  return `${startStr} - ${endStr}`;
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
      } else {
        console.error('获取活动详情失败:', res.errorMsg);
      }
    } catch (error) {
      console.error('获取活动详情异常:', error);
    }
  }
});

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

.loading-container {
  padding: 20px;
}
</style>
