<template>
  <div class="become-volunteer-container">
    <el-page-header @back="goBack" class="page-header">
      <template #content>
        <span class="text-large font-600 mr-3"> 志愿者申请 </span>
      </template>
    </el-page-header>

    <div class="content-body" v-if="user">
      <!-- 已经是志愿者 -->
      <el-card shadow="never" class="info-card" v-if="user.role === 'VOLUNTEER'">
         <div class="card-content">
          <el-result
            icon="success"
            title="您已经是认证志愿者"
            sub-title="感谢您的热心与奉献，快去活动中心看看有什么可以参与的活动吧！"
          >
            <template #extra>
              <el-button type="primary" @click="goToActivities">查看活动</el-button>
            </template>
          </el-result>
        </div>
      </el-card>

      <!-- 还不是志愿者(是普通用户) -->
      <el-card shadow="never" class="info-card" v-else-if="user.role === 'REGULAR_USER'">
        <div class="card-content">
          <!-- <img src="@/assets/volunteer_illustration.png" alt="Volunteer Illustration" class="illustration"/> -->
          <h2 class="title">加入我们，成为爱心的一份子</h2>
          <p class="description">
            点击下方的按钮，即可完成志愿者身份认证。之后您将可以报名参加各种志愿者活动，为流浪动物贡献您的力量。
          </p>
          <el-button
            type="primary"
            size="large"
            @click="handleBecomeVolunteer"
            :loading="loading"
            class="action-button"
            round
          >
            我已阅读并同意，确认成为志愿者
          </el-button>
        </div>
      </el-card>

      <!-- 其他角色或未知状态 -->
       <el-card shadow="never" class="info-card" v-else>
         <div class="card-content">
            <el-result
              icon="info"
              title="状态异常"
              sub-title="您的账户状态无法进行此操作，请联系管理员。"
            >
              <template #extra>
                <el-button type="primary" @click="goBack">返回</el-button>
              </template>
            </el-result>
         </div>
      </el-card>
    </div>
    
    <!-- 加载状态 -->
    <div v-else class="loading-container">
       <el-skeleton :rows="5" animated />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import api from '@/api/request';

const router = useRouter();
const loading = ref(false);
const user = ref(null);

onMounted(async () => {
  try {
    const res = await api.get('/user/me');
    if (res.success) {
      user.value = res.data;
    } else {
      // 获取失败，可以跳转回登录页或我的页面
      ElMessage.error('获取用户信息失败，请稍后重试');
      router.push('/my');
    }
  } catch (error) {
    // 异常也跳转
    router.push('/my');
  }
});

const goBack = () => {
  router.back();
};

const goToActivities = () => {
  router.push('/activity');
}

const handleBecomeVolunteer = async () => {
  try {
    loading.value = true;
    const res = await api.post('/user/become_volunteer');
    if (res.success) {
      ElMessage.success(res.data || '操作成功！');
      // 成功后，可以给用户一个确认提示，然后跳转回“我的”页面
      await ElMessageBox.alert('恭喜您已成功认证为志愿者！', '认证成功', {
        confirmButtonText: '返回“我的”页面',
        type: 'success',
      });
      router.push('/my');
    }
  } finally {
    loading.value = false;
  }
};
</script>

<style scoped>
.become-volunteer-container {
  max-width: 480px;
  margin: 0 auto;
  background-color: #f5f7fa;
  min-height: 100vh;
}

.page-header {
  padding: 16px;
  background-color: #ffffff;
  border-bottom: 1px solid #e4e7ed;
}

.content-body {
  padding: 20px;
}

.info-card {
  border: none;
}

.card-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  padding: 24px;
}

.illustration {
  width: 150px;
  height: 150px;
  margin-bottom: 24px;
}

.title {
  font-size: 1.5rem;
  font-weight: 600;
  color: #303133;
  margin-bottom: 12px;
}

.description {
  font-size: 1rem;
  color: #606266;
  line-height: 1.6;
  margin-bottom: 32px;
}

.action-button {
  width: 100%;
}

.loading-container {
  padding: 20px;
}
</style> 