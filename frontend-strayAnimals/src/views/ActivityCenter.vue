<template>
  <div>
    <el-header class="top-header">
      <h2>Activity Center</h2>
    </el-header>

    <el-main class="main-content">
      <el-tabs v-model="activeTab" stretch>
        <!-- solo rescue -->
        <el-tab-pane label="Solo Rescue" name="rescues">
        </el-tab-pane>

        <!--group activity -->
        <el-tab-pane label="GroupActivity" name="activities">
          <div class="filter-bar">
            <el-input v-model="activitySearchKeyword" placeholder="Search..." clearable
              @keyup.enter="fetchGroupActivities">
            </el-input>
            <el-select v-model="activitySortOrder" class="sort-select">
              <el-option label="Nearest" value="distance" />
              <el-option label="Newest" value="latest" />
            </el-select>
            <el-select v-model="activityTypeFilter" class="sort-select" placeholder="All Types" clearable>
              <el-option v-for="type in activityTypes" :key="type.id" :label="type.typeName" :value="type.id" />
            </el-select>
          </div>

          <!-- list -->
          <el-row :gutter="12" style="padding: 0 12px;">
            <el-col :span="12" v-for="activity in groupActivities" :key="activity.id">
              <el-card>
                <img :src="activity.imageUrl" alt="activityImage" style="width:100%; height:120px; object-fit:cover; display:block;" />
                <div style="padding: 8px;">
                  <h3 style="font-weight:600; font-size:14px; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">{{ activity.title }}</h3>
                  <p style="font-size:12px; color:#606266; margin-top:4px;">{{ activity.startTime }}</p>
                  <p v-if="activity.distance" style="font-size:12px; color:#3b82f6; margin-top:4px; font-weight:500;">distance {{ activity.distance }} m</p>
                  <el-button type="primary" size="small" style="width:100%; margin-top:8px;" @click.stop="viewDetails(activity.id)">View Details</el-button>
                </div>
              </el-card>
            </el-col>
          </el-row>
          <el-empty v-if="groupActivities.length === 0" description="No Information"></el-empty>
        </el-tab-pane>
      </el-tabs>
    </el-main>

    <BottomNav active="activity" />
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue';
import { useRouter } from 'vue-router';
import BottomNav from '@/components/BottomNav.vue';
import { isLoggedIn } from '@/utils/authUtils';
import { groupActivityApi } from '@/api/groupActivity';
import { userApi } from '@/api/user';
import { activityTypeApi } from '@/api/activityType';

const router = useRouter();

const BACKEND_BASE_URL = 'http://localhost:8080';
//Glasgow central station
const DEFAULT_LOCATION = {
  longitude: -4.25811,
  latitude: 55.8592
};

// defult activitise page
const activeTab = ref('activities');

const activitySearchKeyword = ref('');
const activitySortOrder = ref('distance');
const activityTypeFilter = ref(null);
const groupActivities = ref([]);
const activityTypes = ref([]);

// location
const userLocation = ref({
  longitude: null,
  latitude: null
});

// save user location to database
const saveUserLocation = async (longitude, latitude) => {
  try {
    // check user is logged in
    if (!isLoggedIn()) {
      console.log('user is not logged in, skip location save');
      return;
    }
    const response = await userApi.updateLocation(longitude, latitude);
    if (response.success) {
      console.log('user location saved successfully');
    } else {
      console.log('save user location failed:', response.message);
    }
  } catch (error) {
    console.log('save user location error:', error);
  }
};

// get user location from database
const getUserLocationFromDB = async () => {
  try {
    // check user is logged in
    if (!isLoggedIn()) {
      console.log('user is not logged in, skip location get');
      return null;
    }
    const response = await userApi.getLocation();
    if (response.success && response.data) {
      return {
        longitude: response.data.longitude,
        latitude: response.data.latitude
      };
    }
    return null;
  } catch (error) {
    console.log('get user location from database error:', error);
    return null;
  }
};

// get user location from browser
const getUserLocation = () => {
  //get location is async so use Promise
  return new Promise((resolve) => {
    navigator.geolocation.getCurrentPosition(
      async (position) => {
        userLocation.value = {
          longitude: position.coords.longitude,
          latitude: position.coords.latitude
        };
        console.log('position', userLocation.value);

        // save to database
        await saveUserLocation(userLocation.value.longitude, userLocation.value.latitude);

        resolve(userLocation.value);
      },
      // if user reject location
      async (error) => {
        // try to get location from database
        const dbLocation = await getUserLocationFromDB();
        if (dbLocation) {
          userLocation.value = dbLocation;
          resolve(userLocation.value);
        } else {
          // default
          userLocation.value = { ...DEFAULT_LOCATION };
          resolve(userLocation.value);
        }
      },
      {
        enableHighAccuracy: true,
        timeout: 10000,
        maximumAge: 600000
      }
    );

  });
};

// fetch group activities
const fetchGroupActivities = async () => {
  try {
    const params = {};

    if (activitySearchKeyword.value?.trim()) {
      params.keyword = activitySearchKeyword.value.trim();
    }

    if (activityTypeFilter.value) {
      params.typeId = activityTypeFilter.value;
    }

    // add sort parameter
    if (activitySortOrder.value) {
      params.sortBy = activitySortOrder.value;
    }

    // if sort by distance and have location, add location params
    if (activitySortOrder.value === 'distance' &&
      userLocation.value.longitude &&
      userLocation.value.latitude) {
      params.longitude = userLocation.value.longitude;
      params.latitude = userLocation.value.latitude;
    }

    console.log('request params:', params);

    const res = await groupActivityApi.viewAll(params);
    if (res.success && Array.isArray(res.data)) {
      groupActivities.value = res.data.map(activity => {
        let img = 'https://placehold.co/300x300?text=No+Image';
        if (activity && activity.imageUrls && activity.imageUrls[0]) {
          if (String(activity.imageUrls[0]).startsWith('http')) {
            img = activity.imageUrls[0];
          } else {
            img = BACKEND_BASE_URL + activity.imageUrls[0];
          }
        }

        return {
          id: activity.id,
          imageUrl: img,
          title: activity.title,
          startTime: activity.startTime,
          distance: activity.distance ? activity.distance : null
        };
      });
    } else {
      groupActivities.value = [];
    }
  } catch (error) {
    console.error('fail gain activities:', error);
    groupActivities.value = [];
  }
};

// get types
const fetchActivityTypes = async () => {
  try {
    const res = await activityTypeApi.list();
    if (res.success) {
      activityTypes.value = res.data;
    }
  } catch (error) {
    console.error('fail gain avtivity information:', error);
  }
};


// view details
const viewDetails = (id) => {
  // jump
  // just jump, whitelist in index.js
  router.push({ name: 'activity-detail', params: { id } });
};

watch([activitySearchKeyword, activityTypeFilter, activitySortOrder], () => {
  fetchGroupActivities();
});


onMounted(async () => {
  // get user location (visitor can also get location)
  await getUserLocation();

  // get data (visitor can also view)
  fetchGroupActivities();
  fetchActivityTypes();
});
</script>

<style scoped>  
/* top header */
.top-header {
  display: flex;
  justify-content: center;
  height: 30px;
}

/* main content */
.main-content {
  flex-grow: 1;
  padding-bottom: 80px; /* leave space for bottom nav */
  overflow-y: auto;
}

/* search filter bar */
.filter-bar {
  display: flex;
  gap: 8px;
  padding: 12px;
}

.sort-select {
  width: 200px;
}
</style>
