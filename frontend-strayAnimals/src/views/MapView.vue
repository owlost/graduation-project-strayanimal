<template>
  <div class="map-container">
    <el-header>
      <el-button @click="centerToUser" type="primary" size="small" round="true">
        📍 located my position
      </el-button>
    </el-header>

    <div id="activity-map" class="map-content"></div>
    <!-- Map Legend -->
    <div class="map-legend">
      <div class="legend-item">
        <span class="legend-dot" style="background: #409EFF;"></span>
        <span>your position</span>
      </div>
      <div class="legend-item">
        <span class="legend-dot" style="background: #FF6B6B;"></span>
        <span>volunteer activity</span>
      </div>
    </div>

    <!-- Bottom Navigation -->
    <BottomNav active="home" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
//mport L from 'leaflet'
import { groupActivityApi } from '@/api/groupActivity'
import BottomNav from '@/components/BottomNav.vue'

const router = useRouter()
const map = ref(null)
const userLocation = ref(null)
const activities = ref([])
const initMap = () => {
  map.value = L.map('activity-map').setView([55.8642, -4.2518], 12)
  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    attribution: '© OpenStreetMap contributors'
  }).addTo(map.value)
}

const getUserLocation = () => {
  navigator.geolocation.getCurrentPosition(
    (position) => {
      userLocation.value = {
        lat: position.coords.latitude,
        lng: position.coords.longitude
      }
      addUserMarker()
      map.value.setView([userLocation.value.lat, userLocation.value.lng], 13)
      fetchActivities()
    },
    () => {
      console.log('failed to get location, use default glasgow location')
      userLocation.value = { lat: 55.8642, lng: -4.2518 }
      addUserMarker()
      fetchActivities()
    }
  )
}

const addUserMarker = () => {
  if (!userLocation.value) return
  const userIcon = L.AwesomeMarkers.icon({
    markerColor: 'blue'
  })
  L.marker([userLocation.value.lat, userLocation.value.lng], { icon: userIcon })
    .addTo(map.value)
    .bindPopup('your location')
}

const fetchActivities = async () => {
  try {
    const params = {}
    if (userLocation.value) {
      params.longitude = userLocation.value.lng
      params.latitude = userLocation.value.lat
    }
    const res = await groupActivityApi.viewAll(params)
    if (res.success && res.data) {
      activities.value = res.data
      addActivityMarkers()
    }
  } catch (error) {
    console.error('Failed to fetch activity data:', error)
  }
}

const addActivityMarkers = () => {
  activities.value.forEach(activity => {
    if (!activity.longitude || !activity.latitude) return
    const activityIcon = L.AwesomeMarkers.icon({
      markerColor: 'red'
    })
    const marker = L.marker([activity.latitude, activity.longitude], {
      icon: activityIcon
    }).addTo(map.value)
    marker.on('click', () => {
      router.push(`/activity/${activity.id}`)
    })
  })
}

const centerToUser = () => {
  if (userLocation.value) {
    map.value.setView([userLocation.value.lat, userLocation.value.lng], 15)
  }
}

onMounted(async () => {
  // 1. First, asynchronously load the core Leaflet library
  L = await import('leaflet');
  // 2. Asynchronously load the AwesomeMarkers plugin
  await import('leaflet.awesome-markers');

  // 3. After the libraries are loaded, execute subsequent map initialization and data fetching operations
  initMap()
  getUserLocation()
})
</script>

<style scoped>
.map-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.map-content {
  flex: 1;
  position: relative;
}

.map-legend {
  position: absolute;
  top: 20px;
  right: 20px;
  background: white;
  padding: 12px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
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

#activity-map {
  width: 100%;
  height: 100%;
}
</style>
