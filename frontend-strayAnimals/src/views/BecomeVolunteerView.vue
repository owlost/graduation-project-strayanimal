<template>
  <div class="become-volunteer-container">
    <el-page-header @back="goBack" class="page-header">
      <template #content>
        <span class="text-large font-600 mr-3"> Apply to be a volunteer </span>
      </template>
    </el-page-header>

    <div class="content-body">
      <el-card shadow="never" class="info-card">
        <div class="card-content">
          <!-- <img src="@/assets/volunteer_illustration.png" alt="Volunteer Illustration" class="illustration"/> -->
          <h2 class="title">Join us, become a volunteer</h2>
          <p class="description">
            Click the button below to complete the volunteer identity authentication. After that, you will be able to sign up for various volunteer activities and contribute your strength to stray animals.
          </p>
          <el-button
            type="primary"
            size="large"
            @click="handleBecomeVolunteer"
            :loading="loading"
            class="action-button"
            round
          >
            confirm to become a volunteer
          </el-button>
        </div>
      </el-card>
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
      // Get failed, can go back to login page or my page
      ElMessage.error('fail to get user info');
      router.push('/my');
    }
  } catch (error) {
    // Error also go back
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
      ElMessage.success(res.data || 'success');
      // After success, show user a confirm message, then go back to "My" page
      await ElMessageBox.alert('You have successfully become a volunteer!', 'Success', {
        confirmButtonText: 'Return to "My" page',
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