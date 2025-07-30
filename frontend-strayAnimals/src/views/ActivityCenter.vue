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
                  <p class="card-subtitle">距离 {{ rescue.distance }} m</p>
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
                  <p v-if="activity.distance" class="card-distance">距离 {{ activity.distance }} m</p>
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
    
    <!-- 登录提示对话框 -->
    <LoginPrompt v-model="showLoginPrompt" message="登录后即可参与活动报名等更多功能" />
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue';
import { useRouter } from 'vue-router';
import BottomNav from '@/components/BottomNav.vue';
import LoginPrompt from '@/components/LoginPrompt.vue';
import { Search } from '@element-plus/icons-vue';
import api from '@/api/request';
import { debounce } from 'lodash-es'; // 需要安装 lodash-es

const router = useRouter();

// --- 常量定义 ---
const BACKEND_BASE_URL = 'http://localhost:8080';
//Glasgow central station的位置
const DEFAULT_LOCATION = {
  longitude: -4.25811,
  latitude: 55.8592
};

// --- 响应式数据 ---
const activeTab = ref('activities');

// 紧急救助相关数据
const rescueSearchKeyword = ref('');
const rescueSortOrder = ref('distance');
const rescues = ref([]); // 改为从后端获取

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

// 登录状态和提示
const isLoggedIn = ref(false);
const showLoginPrompt = ref(false);

// 检查登录状态
const checkLoginStatus = () => {
  const token = localStorage.getItem('token');
  isLoggedIn.value = !!token;
  return isLoggedIn.value;
};

// --- 工具函数 ---
const fullImageUrl = (url) => {
  if (!url) return 'https://placehold.co/300x300?text=No+Image';
  return url.startsWith('http') ? url : BACKEND_BASE_URL + url;
};

// 保存用户位置到数据库
const saveUserLocation = async (longitude, latitude) => {
  try {
    // 检查用户是否已登录
    const token = localStorage.getItem('token');
    if (!token) {
      console.log('用户未登录，跳过位置保存');
      return;
    }
    
    const response = await api.put('/user/location', {
      longitude: longitude,
      latitude: latitude
    });
    if (response.success) {
      console.log('用户位置保存成功');
    } else {
      console.warn('保存用户位置失败:', response.message);
    }
  } catch (error) {
    console.warn('保存用户位置异常:', error);
  }
};

// 从数据库获取用户保存的位置
const getUserLocationFromDB = async () => {
  try {
    // 检查用户是否已登录
    const token = localStorage.getItem('token');
    if (!token) {
      console.log('用户未登录，无法从数据库获取位置');
      return null;
    }
    
    const response = await api.get('/user/location');
    if (response.success && response.data) {
      return {
        longitude: response.data.longitude,
        latitude: response.data.latitude
      };
    }
    return null;
  } catch (error) {
    console.warn('从数据库获取用户位置失败:', error);
    return null;
  }
};

// --- 方法 ---
const getUserLocation = () => {
  return new Promise((resolve) => {
    if (navigator.geolocation) {
      navigator.geolocation.getCurrentPosition(
        async (position) => {
          userLocation.value = {
            longitude: position.coords.longitude,
            latitude: position.coords.latitude
          };
          console.log('获取到浏览器位置:', userLocation.value);

          // 保存位置到数据库
          await saveUserLocation(userLocation.value.longitude, userLocation.value.latitude);

          resolve(userLocation.value);
        },
        async (error) => {
          console.warn('获取浏览器位置失败:', error.message);

          // 尝试从数据库获取用户之前保存的位置
          const dbLocation = await getUserLocationFromDB();
          if (dbLocation) {
            userLocation.value = dbLocation;
            console.log('使用数据库中的位置:', userLocation.value);
            resolve(userLocation.value);
          } else {
            // 最后使用默认位置
            userLocation.value = { ...DEFAULT_LOCATION };
            console.log('使用默认位置:', userLocation.value);
            resolve(userLocation.value);
          }
        },
        {
          enableHighAccuracy: true,
          timeout: 10000,
          maximumAge: 600000
        }
      );
    } else {
      console.warn('浏览器不支持获取地理位置');

      // 浏览器不支持时，尝试从数据库获取
      getUserLocationFromDB().then(dbLocation => {
        if (dbLocation) {
          userLocation.value = dbLocation;
          console.log('使用数据库中的位置:', userLocation.value);
        } else {
          userLocation.value = { ...DEFAULT_LOCATION };
          console.log('使用默认位置:', userLocation.value);
        }
        resolve(userLocation.value);
      });
    }
  });
};

// 获取集体活动列表数据
const fetchGroupActivities = async () => {
  try {
    const params = {};

    if (activitySearchKeyword.value?.trim()) {
      params.keyword = activitySearchKeyword.value.trim();
    }

    if (activityTypeFilter.value) {
      params.typeId = activityTypeFilter.value;
    }

    // 如果按距离排序且有用户位置，添加坐标参数
    if (activitySortOrder.value === 'distance' &&
      userLocation.value.longitude &&
      userLocation.value.latitude) {
      params.longitude = userLocation.value.longitude;
      params.latitude = userLocation.value.latitude;
    }

    console.log('请求参数:', params);

    const res = await api.get('/group_activity', { params });
    if (res.success && Array.isArray(res.data)) {
      groupActivities.value = res.data.map(activity => ({
        id: activity.id,
        imageUrl: fullImageUrl(activity.imageUrls?.[0]),
        title: activity.title,
        startTime: new Date(activity.startTime).toLocaleString('zh-CN', {
          month: 'long',
          day: 'numeric',
          hour: '2-digit',
          minute: '2-digit'
        }),
        distance: activity.distance ? Number(activity.distance).toFixed(2) : null
      }));
    } else {
      groupActivities.value = [];
    }
  } catch (error) {
    console.error('获取集体活动列表失败:', error);
    groupActivities.value = [];
  }
};

// TODO: 实现救助信息的API调用
const fetchRescues = async () => {
  try {
    console.log('TODO: 实现救助信息API');
  } catch (error) {
    console.error('获取救助信息失败:', error);
  }
};

// 获取活动类型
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

// 防抖搜索
const debouncedSearch = debounce(() => {
  fetchGroupActivities();
}, 500);

// 根据状态返回el-tag类型
const getStatusTagType = (status) => {
  const statusMap = {
    'unclaimed': 'danger',
    'in_progress': 'warning',
    'completed': 'success'
  };
  return statusMap[status] || 'info';
};

// 跳转到详情页
const viewDetails = (id) => {
  // 游客也可以查看详情页，不需要登录检查
  router.push({ name: 'activity-detail', params: { id } });
};

// 需要登录的操作（比如报名活动）
const requireLogin = (action, message = '此操作需要登录') => {
  if (checkLoginStatus()) {
    return true;
  } else {
    showLoginPrompt.value = true;
    return false;
  }
};

// --- 监听器 ---
// 监听筛选条件变化
watch([activityTypeFilter, activitySortOrder], () => {
  fetchGroupActivities();
});

// 监听搜索关键词变化（防抖）
watch(activitySearchKeyword, () => {
  debouncedSearch();
});

// --- 生命周期 ---
onMounted(async () => {
  // 检查登录状态
  checkLoginStatus();
  
  // 获取用户位置（游客也可以获取位置）
  await getUserLocation();
  
  // 获取数据（游客也可以查看）
  fetchGroupActivities();
  fetchActivityTypes();
  // fetchRescues(); // 当实现救助API后启用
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
