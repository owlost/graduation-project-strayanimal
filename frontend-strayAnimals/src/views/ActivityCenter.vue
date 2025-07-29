<template>
  <div class="activity-center-container">
    <!-- 顶部标题栏 -->
    <el-header class="top-header">
      <h1 class="header-title">活动中心</h1>
    </el-header>

    <!-- 主内容区 -->
    <el-main class="main-content">
      <el-tabs v-model="activeTab" class="activity-tabs" stretch>
        <!-- 紧急救助标签页 -->
        <el-tab-pane label="紧急救助" name="rescues">
          <!-- 搜索和筛选栏 -->
          <div class="filter-bar">
            <el-input
              v-model="rescueSearchKeyword"
              placeholder="搜索关键词..."
              class="search-input"
              clearable
            >
              <template #append>
                <el-button :icon="Search" />
              </template>
            </el-input>
            <el-select v-model="rescueSortOrder" class="sort-select">
              <el-option label="距离最近" value="distance" />
              <el-option label="最新发布" value="latest" />
            </el-select>
          </div>

          <!-- 救助卡片列表 -->
          <el-row :gutter="12" class="card-list">
            <el-col :span="12" v-for="rescue in rescues" :key="rescue.id">
              <el-card shadow="hover" class="rescue-card">
                <img :src="rescue.imageUrl" class="card-image" alt="救助动物图片" />
                <div class="card-body">
                  <h3 class="card-title">{{ rescue.title }}</h3>
                  <p class="card-subtitle">距离 {{ rescue.distance }} km</p>
                  <el-tag :type="getStatusTagType(rescue.status)" size="small" class="status-tag">{{ rescue.statusText }}</el-tag>
                </div>
              </el-card>
            </el-col>
          </el-row>
          <el-empty v-if="rescues.length === 0" description="暂无紧急救助信息"></el-empty>
        </el-tab-pane>

        <!-- 集体活动标签页 -->
        <el-tab-pane label="集体活动" name="activities">
          <!-- 搜索和筛选栏 -->
          <div class="filter-bar">
            <el-input
              v-model="activitySearchKeyword"
              placeholder="搜索活动..."
              class="search-input"
              clearable
              @keyup.enter="fetchGroupActivities"
            >
              <template #append>
                <el-button :icon="Search" @click="fetchGroupActivities" />
              </template>
            </el-input>
            <el-select v-model="activitySortOrder" class="sort-select">
              <el-option label="距离最近" value="distance" />
              <el-option label="最新发布" value="latest" />
            </el-select>
             <el-select v-model="activityTypeFilter" class="sort-select" placeholder="所有类型" clearable>
              <el-option
                v-for="type in activityTypes"
                :key="type.id"
                :label="type.typeName"
                :value="type.id"
              />
            </el-select>
          </div>

          <!-- 活动卡片列表 -->
           <el-row :gutter="12" class="card-list">
            <el-col :span="12" v-for="activity in groupActivities" :key="activity.id">
              <el-card shadow="hover" class="activity-card" @click="viewDetails(activity.id)">
                <img :src="activity.imageUrl" class="card-image" alt="活动图片" />
                <div class="card-body">
                  <h3 class="card-title">{{ activity.title }}</h3>
                  <p class="card-subtitle">{{ activity.startTime }}</p>
                  <p v-if="activity.distance" class="card-distance">距离 {{ activity.distance }} km</p>
                  <el-button type="primary" size="small" class="signup-button" @click.stop="viewDetails(activity.id)">View Details</el-button>
                </div>
              </el-card>
            </el-col>
          </el-row>
          <el-empty v-if="groupActivities.length === 0" description="暂无集体活动信息"></el-empty>
        </el-tab-pane>
      </el-tabs>
    </el-main>

    <!-- 底部导航栏 -->
    <BottomNav active="activity" />
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue';
import { useRouter } from 'vue-router';
import BottomNav from '@/components/BottomNav.vue';
import { Search } from '@element-plus/icons-vue';
import api from '@/api/request';

const router = useRouter();

// --- 响应式数据 ---

// 当前激活的标签页
const activeTab = ref('activities');

// 紧急救助相关数据 (保持静态)
const rescueSearchKeyword = ref('');
const rescueSortOrder = ref('distance');
const rescues = ref([
  { id: 1, imageUrl: 'https://placekitten.com/300/300', title: '市中心发现受伤的小猫', distance: 0.8, status: 'unclaimed', statusText: '待认领' },
  { id: 2, imageUrl: 'https://placedog.net/300/300', title: '公园里很瘦的小狗', distance: 2.1, status: 'in_progress', statusText: '进行中' },
  { id: 3, imageUrl: 'https://placekitten.com/301/301', title: '猫被困在树上下不来', distance: 3.5, status: 'completed', statusText: '已完成' },
  { id: 4, imageUrl: 'https://placedog.net/301/301', title: '车站旁需要帮助的小狗', distance: 4.0, status: 'unclaimed', statusText: '待认领' }
]);

// 集体活动相关数据
const activitySearchKeyword = ref('');
const activitySortOrder = ref('distance');
const activityTypeFilter = ref(null);
const groupActivities = ref([]);
const activityTypes = ref([]);

// 用户位置信息
const userLocation = ref({
  longitude: null,
  latitude: null
});

const backendBaseUrl = 'http://localhost:8080';
const fullImageUrl = (url) => {
  if (!url) return '';
  return url.startsWith('http') ? url : backendBaseUrl + url;
};

// --- 方法 ---

// 获取用户位置
const getUserLocation = () => {
  return new Promise((resolve) => {
    if (navigator.geolocation) {
      navigator.geolocation.getCurrentPosition(
        (position) => {
          userLocation.value.longitude = position.coords.longitude;
          userLocation.value.latitude = position.coords.latitude;
          console.log('获取到用户位置:', userLocation.value);
          resolve(userLocation.value);
        },
        (error) => {
          console.warn('获取用户位置失败:', error.message);
          // 如果获取位置失败，使用默认位置（例如：北京）
          userLocation.value.longitude = 116.4074;
          userLocation.value.latitude = 39.9042;
          resolve(userLocation.value);
        },
        {
          enableHighAccuracy: true,
          timeout: 10000,
          maximumAge: 600000 // 10分钟缓存
        }
      );
    } else {
      console.warn('浏览器不支持获取地理位置');
      // 使用默认位置
      userLocation.value.longitude = 116.4074;
      userLocation.value.latitude = 39.9042;
      resolve(userLocation.value);
    }
  });
};

// 获取集体活动列表数据
const fetchGroupActivities = async () => {
  try {
    const params = {};
    if (activitySearchKeyword.value) {
      params.keyword = activitySearchKeyword.value;
    }
    if (activityTypeFilter.value) {
      params.typeId = activityTypeFilter.value;
    }
    
    // 如果按距离排序，添加用户位置参数
    if (activitySortOrder.value === 'distance' && userLocation.value.longitude && userLocation.value.latitude) {
      params.longitude = userLocation.value.longitude;
      params.latitude = userLocation.value.latitude;
    }

    console.log('请求参数:', params); // 调试用

    const res = await api.get('/group_activity', { params });
    if (res.success && Array.isArray(res.data)) {
      // 格式化后端数据以匹配前端卡片展示需求
      groupActivities.value = res.data.map(activity => ({
        id: activity.id,
        // 如果后端返回了多张图片，只取第一张作为封面
        imageUrl: activity.imageUrls && activity.imageUrls.length > 0
          ? fullImageUrl(activity.imageUrls[0])
          : 'https://placehold.co/300x300?text=No+Image', // 默认图片
        title: activity.title,
        // 简单格式化时间，你可以根据需要使用更复杂的库如dayjs
        startTime: new Date(activity.startTime).toLocaleString('zh-CN', { month: 'long', day: 'numeric', hour: '2-digit', minute: '2-digit' }),
        // 添加距离信息显示
        distance: activity.distance ? activity.distance.toFixed(2) : null
      }));
    } else {
      groupActivities.value = [];
    }
  } catch (error) {
    console.error('获取集体活动列表失败:', error);
    groupActivities.value = [];
  }
};

// 获取活动类型用于筛选下拉框
const fetchActivityTypes = async () => {
  try {
    const res = await api.get('/activity_type');
    if (res.success) {
      activityTypes.value = res.data;
    }
  } catch (error) {
    console.error('获取活动类型失败:', error);
  }
};

// 只监听类型筛选的变化，自动重新获取数据
watch(activityTypeFilter, () => {
  fetchGroupActivities();
});

// 根据状态返回不同的el-tag类型
const getStatusTagType = (status) => {
  switch (status) {
    case 'unclaimed': return 'danger';
    case 'in_progress': return 'warning';
    case 'completed': return 'success';
    default: return 'info';
  }
};

// 新增方法：跳转到详情页
const viewDetails = (id) => {
  router.push({ name: 'activity-detail', params: { id } });
};

// --- 生命周期钩子 ---

onMounted(async () => {
  // 先获取用户位置
  await getUserLocation();
  // 然后获取活动数据和类型数据
  fetchGroupActivities();
  fetchActivityTypes();
});

</script>

<style scoped>
/* 主容器，模拟手机屏幕 */
.activity-center-container {
  max-width: 480px;
  margin: 0 auto;
  min-height: 100vh;
  background-color: #f0f2f5;
  display: flex;
  flex-direction: column;
  position: relative;
}

/* 顶部标题栏 */
.top-header {
  background-color: #ffffff;
  border-bottom: 1px solid #e8e8e8;
  display: flex;
  align-items: center;
  justify-content: center;
  position: sticky;
  top: 0;
  z-index: 100;
  height: 56px;
}
.header-title {
  font-size: 1.125rem; /* 18px */
  font-weight: 600;
  color: #1f2937;
}

/* 主内容区 */
.main-content {
  flex-grow: 1;
  padding-bottom: 80px; /* 为底部导航栏留出空间 */
  overflow-y: auto;
}

/* Element Plus Tabs 样式覆盖 */
.activity-tabs {
  position: sticky;
  top: 56px; /* 紧贴在header下方 */
  background-color: #ffffff;
  z-index: 99;
}
:deep(.el-tabs__header) {
  margin: 0;
}
:deep(.el-tabs__item) {
  font-size: 1rem;
  font-weight: 500;
}

/* 搜索筛选栏 */
.filter-bar {
  display: flex;
  gap: 8px;
  padding: 12px;
  background-color: #ffffff;
}
.search-input {
  flex-grow: 1;
}
.sort-select {
  width: 120px;
}

/* 卡片列表 */
.card-list {
  padding: 0 12px;
}

.rescue-card, .activity-card {
  margin-bottom: 12px;
  border-radius: 8px;
}
:deep(.el-card__body) {
  padding: 0;
}
.card-image {
  width: 100%;
  height: 120px;
  object-fit: cover;
  display: block;
}
.card-body {
  padding: 8px;
}
.card-title {
  font-weight: 600;
  font-size: 0.875rem; /* 14px */
  color: #1f2937;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.card-subtitle {
  font-size: 0.75rem; /* 12px */
  color: #6b7280;
  margin-top: 4px;
}
.card-distance {
  font-size: 0.75rem; /* 12px */
  color: #3b82f6;
  margin-top: 4px;
  font-weight: 500;
}
.status-tag {
  margin-top: 8px;
}
.signup-button {
  width: 100%;
  margin-top: 8px;
}
.activity-card {
  cursor: pointer; /* 添加指针样式，提示可点击 */
}
</style>
