<template>
  <el-container class="home-container">
    <el-header class="header">
      <span class="header-title">首页</span>
      <el-button type="text" icon="el-icon-filter" circle></el-button>
    </el-header>
    <el-main>
      <el-carousel height="180px" class="carousel-section">
        <el-carousel-item v-for="item in carouselItems" :key="item.id">
          <img :src="item.img" class="carousel-img" />
          <div class="carousel-caption">
            <h3>{{ item.title }}</h3>
            <p>{{ item.subtitle }}</p>
          </div>
        </el-carousel-item>
      </el-carousel>

      <!-- 功能区域 -->
      <div class="function-section">
        <el-row :gutter="12">
          <el-col :span="6">
            <el-card class="function-card" shadow="hover" @click="goToMap">
              <div class="function-icon">
                <el-icon :size="28" color="#409EFF"><LocationFilled /></el-icon>
              </div>
              <div class="function-text">活动地图</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card class="function-card" shadow="hover" @click="goToActivity">
              <div class="function-icon">
                <el-icon :size="28" color="#67C23A"><Calendar /></el-icon>
              </div>
              <div class="function-text">活动中心</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card class="function-card" shadow="hover" @click="goToAIAnalyzer">
              <div class="function-icon">
                <el-icon :size="28" color="#F56C6C"><MagicStick /></el-icon>
              </div>
              <div class="function-text">AI识别</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card class="function-card" shadow="hover" @click="goToProfile">
              <div class="function-icon">
                <el-icon :size="28" color="#E6A23C"><User /></el-icon>
              </div>
              <div class="function-text">个人中心</div>
            </el-card>
          </el-col>
        </el-row>
      </div>

      <el-row :gutter="16">
        <el-col :span="24" v-for="(item, idx) in rescueList" :key="idx" class="mb-3">
          <el-card shadow="hover" class="rescue-card">
            <img :src="item.img" class="card-img" />
            <div class="card-body">
              <div class="card-header">
                <span class="card-title">{{ item.title }}</span>
                <el-tag :type="item.statusType" size="small">{{ item.status }}</el-tag>
              </div>
              <div class="card-desc">{{ item.desc }}</div>
              <el-row :gutter="12" class="card-info">
                <el-col :span="12">
                  <el-icon><location /></el-icon>
                  <span class="info-text">{{ item.distance }}</span>
                </el-col>
                <el-col :span="12">
                  <el-icon><clock /></el-icon>
                  <span class="info-text">{{ item.time }}</span>
                </el-col>
              </el-row>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </el-main>
    <BottomNav active="home" @navigate="onNavigate" />
  </el-container>
</template>

<script setup>
import { ref } from 'vue'
import BottomNav from '@/components/BottomNav.vue'
import { useRouter } from 'vue-router'
import { ElIcon } from 'element-plus'
import { Location, Clock, LocationFilled, Calendar, User, MagicStick } from '@element-plus/icons-vue'

const router = useRouter()
const onNavigate = (key) => {
  if (key === 'home') {
    router.push('/')
  } else if (key === 'activity') {
    router.push('/activity')
  } else if (key === 'publish') {
    router.push('/publish')
  } else if (key === 'notice') {
    router.push('/notice')
  } else if (key === 'my') {
    router.push('/my')
  }
}

// 功能区域的点击事件
const goToMap = () => {
  router.push('/map')
}

const goToActivity = () => {
  router.push('/activity')
}

const goToAIAnalyzer = () => {
  router.push('/ai-analyzer')
}

const goToProfile = () => {
  router.push('/my')
}

// [新增] 走马灯/轮播图的数据
// [NEW] Data for the carousel
const carouselItems = ref([
  {
    id: 1,
    img: 'https://placekitten.com/g/800/400',
    title: '紧急：为车祸小橘筹集手术费',
    subtitle: '点击查看详情'
  },
  {
    id: 2,
    img: 'https://placedog.net/800/400',
    title: '周末大型领养日活动',
    subtitle: '7月27日 | Kelvingrove公园'
  },
  {
    id: 3,
    img: 'https://placekitten.com/801/400',
    title: '成为光，照亮它回家的路',
    subtitle: '欢迎加入我们的志愿者团队'
  }
])

const rescueList = ref([
  // ... 原有数据未改变 ...
  // ... Original data unchanged ...
  {
    img: 'https://placekitten.com/800/600',
    title: '市中心发现受伤的小猫',
    status: '待认领',
    statusType: 'danger',
    desc: '在中央车站附近发现一只小猫，腿好像受伤了，走不动路，很害怕人。',
    distance: '距离 0.8 公里',
    time: '3小时前发布'
  },
  {
    img: 'https://placedog.net/800/600',
    title: '公园里一只很瘦的小狗',
    status: '进行中',
    statusType: 'warning',
    desc: 'Kelvingrove公园里有一只黑色小狗，看起来很饿，一直在徘徊。志愿者已认领。',
    distance: '距离 2.1 公里',
    time: '1天前发布'
  },
  {
    img: 'https://placekitten.com/802/600',
    title: '猫被困在树上下不来',
    status: '已完成',
    statusType: 'success',
    desc: '植物园里一只猫爬得太高了，已经安全救下。感谢志愿者！',
    distance: '距离 3.5 公里',
    time: '3天前发布'
  }
])
</script>

<style scoped>
.home-container {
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

/* [新增] 轮播图相关样式 */
/* [NEW] Carousel related styles */
.carousel-section {
  margin-bottom: 16px;
  border-radius: 12px;
  overflow: hidden; /* 确保图片圆角生效 */
}
.el-carousel-item {
  position: relative; /* 为文字层定位提供基准 */
}
.carousel-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.carousel-caption {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  background: linear-gradient(to top, rgba(0, 0, 0, 0.7), transparent);
  color: white;
  padding: 20px 15px 15px;
}
.carousel-caption h3 {
  margin: 0 0 4px 0;
  font-size: 18px;
  font-weight: bold;
}
.carousel-caption p {
  margin: 0;
  font-size: 14px;
}

.rescue-card {
  margin-bottom: 12px;
}
.card-img {
  width: 100%;
  height: 180px;
  object-fit: cover;
  border-radius: 8px;
  margin-bottom: 10px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}
.card-title {
  font-size: 16px;
  font-weight: 600;
}
.card-desc {
  color: #4b5563;
  font-size: 14px;
  margin-bottom: 8px;
}
.card-info {
  font-size: 12px;
  color: #6b7280;
  margin-top: 4px;
}
.info-text {
  margin-left: 4px;
}

/* 功能区域样式 */
.function-area {
  padding: 16px;
  background: white;
  margin-bottom: 8px;
}

.function-title {
  font-size: 18px;
  font-weight: 600;
  color: #1f2937;
  margin-bottom: 16px;
  padding-left: 4px;
}

.function-buttons {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.function-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16px 8px;
  background: #f8fafc;
  border-radius: 12px;
  border: none;
  cursor: pointer;
  transition: all 0.3s ease;
  text-decoration: none;
  color: inherit;
}

.function-btn:hover {
  background: #e2e8f0;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.function-btn:active {
  transform: translateY(0);
}

.function-icon {
  font-size: 24px;
  color: #3b82f6;
  margin-bottom: 8px;
}

.function-text {
  font-size: 12px;
  color: #374151;
  font-weight: 500;
  text-align: center;
  line-height: 1.2;
}

/* 响应式设计 */
@media (max-width: 480px) {
  .function-buttons {
    grid-template-columns: repeat(2, 1fr);
    gap: 12px;
  }

  .function-btn {
    padding: 12px 6px;
  }

  .function-icon {
    font-size: 20px;
  }

  .function-text {
    font-size: 11px;
  }
}
</style>
