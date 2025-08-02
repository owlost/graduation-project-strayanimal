<template>
  <div class="map-container">
    <!-- 顶部标题栏 -->
    <el-header class="map-header">
      <el-button @click="goBack" type="text" size="large" class="back-btn">
        <el-icon><ArrowLeft /></el-icon>
      </el-button>
      <span>活动地图</span>
      <el-button @click="centerToUser" type="primary" size="small">
        📍 定位到我
      </el-button>
    </el-header>

    <!-- 地图容器 -->
    <div id="activity-map" class="map-content"></div>

    <!-- 图例 -->
    <div class="map-legend">
      <div class="legend-item">
        <span class="legend-dot" style="background: #409EFF;"></span>
        <span>你的位置</span>
      </div>
      <div class="legend-item">
        <span class="legend-dot" style="background: #FF6B6B;"></span>
        <span>志愿活动</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import api from '@/api/request'
import { ArrowLeft } from '@element-plus/icons-vue'

const router = useRouter()
const map = ref(null)
const userLocation = ref(null)
const activities = ref([])

// 1. 初始化地图
const initMap = () => {
  // 以格拉斯哥为中心初始化地图
  map.value = L.map('activity-map').setView([55.8642, -4.2518], 12)

  // 使用更快的地图瓦片源
  L.tileLayer('https://cartodb-basemaps-{s}.global.ssl.fastly.net/rastertiles/voyager/{z}/{x}/{y}.png', {
    attribution: '© CARTO, © OpenStreetMap contributors',
    subdomains: 'abcd',
    maxZoom: 18
  }).addTo(map.value)
}

// 2. 获取用户位置
const getUserLocation = () => {
  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(
      (position) => {
        userLocation.value = {
          lat: position.coords.latitude,
          lng: position.coords.longitude
        }
        addUserMarker()
        // 获取到用户位置后，居中显示并加载活动
        map.value.setView([userLocation.value.lat, userLocation.value.lng], 13)
        fetchActivities()
      },
      () => {
        console.log('获取位置失败，使用默认位置')
        userLocation.value = { lat: 55.8642, lng: -4.2518 }
        addUserMarker()
        fetchActivities()
      }
    )
  } else {
    // 浏览器不支持定位，使用默认位置
    userLocation.value = { lat: 55.8642, lng: -4.2518 }
    addUserMarker()
    fetchActivities()
  }
}

// 3. 添加用户位置标记
const addUserMarker = () => {
  if (!userLocation.value) return

  // 创建用户位置的自定义图标
  const userIcon = L.divIcon({
    html: `
      <div style="
        background: #409EFF;
        width: 16px;
        height: 16px;
        border-radius: 50%;
        border: 3px solid white;
        box-shadow: 0 2px 6px rgba(0,0,0,0.3);
      "></div>
    `,
    iconSize: [22, 22],
    className: ''
  })

  L.marker([userLocation.value.lat, userLocation.value.lng], { icon: userIcon })
    .addTo(map.value)
    .bindPopup('📍 你的位置')
}

// 4. 获取活动数据
const fetchActivities = async () => {
  try {
    const params = {}

    // 如果有用户位置，传递给后端用于距离计算
    if (userLocation.value) {
      params.longitude = userLocation.value.lng
      params.latitude = userLocation.value.lat
    }

    const res = await api.get('/group_activity', { params })

    if (res.success && res.data) {
      activities.value = res.data
      addActivityMarkers()
    }
  } catch (error) {
    console.error('获取活动数据失败:', error)
  }
}

// 5. 添加活动标记
const addActivityMarkers = () => {
  activities.value.forEach(activity => {
    // 跳过没有位置信息的活动
    if (!activity.longitude || !activity.latitude) return

    // 为每个活动创建标记
    const activityIcon = L.divIcon({
      html: `
        <div style="
          background: #FF6B6B;
          width: 24px;
          height: 24px;
          border-radius: 50%;
          border: 2px solid white;
          display: flex;
          align-items: center;
          justify-content: center;
          font-size: 12px;
          color: white;
          box-shadow: 0 2px 6px rgba(0,0,0,0.3);
          cursor: pointer;
        ">
          🐾
        </div>
      `,
      iconSize: [28, 28],
      className: ''
    })

    const marker = L.marker([activity.latitude, activity.longitude], {
      icon: activityIcon
    }).addTo(map.value)

    // 6. 点击标记跳转到活动详情页
    marker.on('click', () => {
      router.push(`/activity/${activity.id}`)
    })

    // 7. 鼠标悬停显示活动信息
    const tooltipContent = `
      <div style="font-size: 12px;">
        <strong>${activity.title}</strong><br>
        📅 ${formatTime(activity.startTime)}<br>
        📍 ${activity.locationText}<br>
        🎯 剩余名额: ${activity.availableSlots}
        ${activity.distance ? `<br>📏 距离: ${activity.distance.toFixed(1)}km` : ''}
      </div>
    `

    marker.bindTooltip(tooltipContent, {
      direction: 'top',
      offset: [0, -15]
    })
  })
}

// 8. 定位到用户位置
const centerToUser = () => {
  if (userLocation.value) {
    map.value.setView([userLocation.value.lat, userLocation.value.lng], 15)
  }
}

// 9. 返回上一页
const goBack = () => {
  router.go(-1) // 返回上一页
}

// 10. 格式化时间显示
const formatTime = (timeString) => {
  if (!timeString) return '时间未定'

  return new Date(timeString).toLocaleString('zh-CN', {
    month: 'numeric',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// 页面加载时初始化
onMounted(() => {
  initMap()
  getUserLocation() // 这会触发获取活动数据
})
</script>

<style scoped>
.map-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.map-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: white;
  border-bottom: 1px solid #eee;
  padding: 12px 16px;
  box-shadow: 0 2px 4px rgba(0,0,0,0.1);
  z-index: 1000;
}

.back-btn {
  color: #409EFF;
  font-size: 18px;
}

.map-content {
  flex: 1;
  position: relative;
}

.map-legend {
  position: absolute;
  bottom: 20px;
  left: 20px;
  background: white;
  padding: 12px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.15);
  z-index: 1000;
  font-size: 12px;
}

.legend-item {
  display: flex;
  align-items: center;
  margin-bottom: 6px;
}

.legend-item:last-child {
  margin-bottom: 0;
}

.legend-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  margin-right: 8px;
  border: 1px solid white;
}

/* 确保地图容器完全填充 */
#activity-map {
  width: 100%;
  height: 100%;
}
</style>
