<template>
  <div v-if="activity" class="activity-detail-container">
    <!-- image and back button -->
    <div class="header-image-container">
      <el-carousel v-if="activity.imageUrls && activity.imageUrls.length > 0" height="224px" arrow="never">
        <el-carousel-item v-for="(url, index) in activity.imageUrls" :key="index">
          <img :src="fullImageUrl(url)" :alt="'ActivityImg ' + (index + 1)" class="header-image">
        </el-carousel-item>
      </el-carousel>
      <img v-else src="https://placehold.co/800x600?text=No+Image" alt="defult image" class="header-image">
      <el-button class="back-button" circle icon="ArrowLeft" @click="goBack"></el-button>
    </div>

    <main class="main-content">
      <!-- type and tittle -->
      <section>
        <el-tag type="primary">{{ activity.activityTypeName }}</el-tag>
        <h1 class="title">{{ activity.title }}</h1>
      </section>

      <!-- details -->
      <section>
        <div class="info-item">
          <div>
            <el-icon :size="20"><Calendar /></el-icon>
          </div>
          <div class="info-text">
            <h3 class="info-title">Date and Time </h3>
            <p class="info-content">{{ formatDateTimeRange(activity.startTime, activity.endTime) }}</p>
          </div>
        </div>
        <div class="info-item">
          <div>
            <el-icon :size="20"><Location /></el-icon>
          </div>
          <div class="info-text">
            <h3 class="info-title">Location</h3>
            <p class="info-content">{{ activity.locationText }}</p>
          </div>
        </div>
      </section>

      <!-- map -->
      <section id="map" class="map-container"></section>

      <section>
        <h3 class="section-title">Other Information</h3>
        <p class="description">{{ activity.description || 'No info' }}</p>
      </section>

      <section>
        <h3 class="section-title">Volunteer recruit</h3>
        <div class="volunteer-info-card">
          <div class="volunteer-info-item">
            <p class="font-semibold text-gray-800">Available Slot</p>
            <p class="text-2xl font-bold text-blue-600">
              {{ activity.availableSlots }}
              <span class="text-base font-normal text-gray-500">/ {{ activity.totalSlots }}</span>
            </p>
          </div>
          <div class="volunteer-info-item">
            <p class="font-semibold text-gray-800">Volunteer Credit Hour</p>
            <p class="text-2xl font-bold text-blue-600">
              {{ activity.volunteerHoursCredit }}
              <span class="text-base font-normal text-gray-500">Hour</span>
            </p>
          </div>
        </div>
      </section>
    </main>

    <!-- button -->
    <div class="bottom-bar">
      <!-- Display the registration and check-in buttons if not checked in -->
      <div v-if="!checkInStatus.hasCheckedIn" class="button-row">
        <el-button
          type="primary"
          @click="activitySignup"
          class="signup-button"
          size="large"
          round
        >
          Signup Now ({{ activity.availableSlots }}availableSlots)
        </el-button>

        <!-- check in button -->
        <el-button
          v-if="canCheckIn"
          type="success"
          @click="handleCheckIn"
          class="checkin-button"
          size="large"
          round
          :loading="checkInLoading"
        >
          {{ checkInLoading ? 'check in ing...' : 'check in now' }}
        </el-button>
      </div>

      <!-- 已签到时显示状态 -->
      <div v-else class="checked-in-status">
        <div class="success-card-compact">
          <div class="success-header">
            <el-icon :size="18" color="#67c23a"><SuccessFilled /></el-icon>
            <span class="success-text">Checked in</span>
            <el-button
              type="text"
              size="small"
              @click="checkSignUpAndCheckInStatus(activity.id)"
              class="refresh-btn"
            >
              Refersh
            </el-button>
          </div>
          <div class="checkin-details-compact">
            <span>{{ formatCheckInTime(checkInStatus.checkInTime) }}</span>
            <span>Gained {{ checkInStatus.awardedHours }} Hours</span>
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
import 'leaflet/dist/leaflet.css';
import L from 'leaflet';
import { Calendar, Location, SuccessFilled } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';
import { isLoggedIn, requireLogin } from '@/utils/authUtils';
import { groupActivityApi } from '@/api/groupActivity';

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

//check in?
const canCheckIn = computed(() => {
  if (!activity.value || !isLoggedIn()) return false;

  //in activity time?
  const now = new Date();
  const startTime = new Date(activity.value.startTime);
  const endTime = new Date(activity.value.endTime);

  return now >= startTime && now <= endTime;
});

const formatDateTimeRange = (start, end) => {
  if (!start || !end) return 'Not sure';
  const startDate = new Date(start);
  const endDate = new Date(end);
  const startStr = startDate.toLocaleString('en-US', { year: 'numeric', month: 'long', day: 'numeric', hour: '2-digit', minute: '2-digit' });
  const endStr = endDate.toLocaleString('en-US', { hour: '2-digit', minute: '2-digit' });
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

  // makesure DOM(id为map的那段代码的页面 first draw out) then load real map
  nextTick(() => {
    const mapContainer = document.getElementById('map');
    if (mapContainer && !map) {
      map = L.map('map').setView([activity.value.latitude, activity.value.longitude], 15);
      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '© OpenStreetMap contributors'
      }).addTo(map); //put openstreetmap tile into leaflet map
      L.marker([activity.value.latitude, activity.value.longitude]).addTo(map)
        .bindPopup(activity.value.locationText || 'Specific location')
        .openPopup();
    }
  });
};

//TODO: don't suer this code...
onMounted(async () => {
  const activityId = route.params.id;
  if (activityId) {
    try {
      const res = await groupActivityApi.getById(activityId);
      if (res.success) {
        activity.value = res.data;
        initMap(); // after data load, initialize map

        // if user is logged in, check sign in status
        if (isLoggedIn()) {
          await checkSignUpAndCheckInStatus(activityId);
        }
      } else {
        console.error('Fail to get activity details: ', res.errorMsg);
      }
    } catch (error) {
      console.error('activity details error: ', error);
    }
  }
});

// check sign in status
const checkSignUpAndCheckInStatus = async (activityId) => {
  try {
    const res = await groupActivityApi.checkinStatus(activityId);
    if (res.success) {
      checkInStatus.value = res.data;
      console.log('Updated:', checkInStatus.value);
    }
  } catch (error) {
    console.error('Fail to get check in state:', error);
    // if get status failed, reset to not signed in status
    checkInStatus.value = { hasCheckedIn: false };
  }
};

// get user location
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
          console.error('Failed to get location:', error);
          ElMessage.error('Failed to get location, please ensure location permissions are allowed');
          reject(error);
        },
        {
          enableHighAccuracy: true,
          timeout: 10000,
          maximumAge: 60000
        }
      );
    } else {
      const error = new Error('Browser does not support location retrieval');
      ElMessage.error('Browser does not support location retrieval');
      reject(error);
    }
  });
};

// handle check in
const handleCheckIn = async () => {
  if (!requireLogin(router, route.fullPath, 'Please login and check in~')) {
    return;
  }

  checkInLoading.value = true;

  try {
    // get user current location
    const location = await getUserLocation();

    // call check in API
    const res = await groupActivityApi.checkin(activity.value.id, {
      latitude: location.latitude,
      longitude: location.longitude
    });

    if (res.success) {
      // show success
      ElMessage.success(`Check-in successful! Gained ${res.data.awardedHours} volunteer hours`);

      // 重新get checkin status from server, ensure status sync
      await checkSignUpAndCheckInStatus(activity.value.id);
    }
  } catch (error) {
    console.error('签到失败:', error);
    if (!error.message || error.message === 'Network Error') {
      ElMessage.error('Check-in failed, please check your network connection');
    }
  } finally {
    checkInLoading.value = false;
  }
};

const activitySignup = async() => {
  // check if logged in
  if (!requireLogin(router, route.fullPath, 'Please log in first to sign up for the activity')) {
    return;
  }

  try {
    const res = await groupActivityApi.enroll(activity.value.id);
    if (res.success) {
      activity.value.availableSlots -= 1;
      ElMessage.success("Sign-up successful! Sign-up ID: " + res.data);
    }
    // remove else branch, because request.js already handles success: false
  } catch (error) {
    // only handle real network error (request.js didn't handle)
    console.error('报名失败:', error);
    // only show prompt when network error, business logic error is handled by request.js
    if (!error.message || error.message === 'Network Error') {
      ElMessage.error('Sign-up failed, please check your network connection');
    }
  }
};
</script>

<style scoped>
.activity-detail-container {
  padding-bottom: 100px; 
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


.main-content {
  padding: 20px;
}

.title {
  font-size: 2rem;
  font-weight: 700;
}

.info-item {
  display: flex;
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
