<template>
  <div class="publish-rescue-container">
    <div class="page-header">
      <el-button
        type="text"
        @click="goBack"
        class="back-btn"
        :icon="ArrowLeft"
      >
        Back
      </el-button>
      <h2 class="page-title">Publish Rescue</h2>
      <div class="header-spacer"></div>
    </div>

    <el-form
      ref="formRef"
      :model="form"
      label-width="100px"
      class="rescue-form"
    >
      <el-card class="form-section" shadow="never">
        <template #header>
          <div class="section-header">
            <el-icon><InfoFilled /></el-icon>
            <span>Basic Information</span>
          </div>
        </template>

        <el-form-item label="Rescue Title" prop="title">
          <el-input
            v-model="form.title"
            placeholder="title"
            maxlength="100"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="Detailed Description" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            placeholder="Describe"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="Contact Information" prop="contactInfo">
          <el-input
            v-model="form.contactInfo"
            placeholder="contact info"
            maxlength="50"
          />
        </el-form-item>

        <el-form-item label="Animal Species" prop="animalSpecies">
          <el-select
            v-model="form.animalSpecies"
            placeholder="animal type"
            clearable
            filterable
            allow-create
            style="width: 100%"
          >
            <el-option label="Dog" value="Dog" />
            <el-option label="Cat" value="Cat" />
            <el-option label="Bird" value="Bird" />
            <el-option label="Chicken" value="Chicken" />
            <el-option label="Duck" value="Duck" />
            <el-option label="Goose" value="Goose" />
            <el-option label="Rabbit" value="Rabbit" />
            <el-option label="Other" value="Other" />
          </el-select>
        </el-form-item>
      </el-card>

      <el-card class="form-section" shadow="never">
        <template #header>
          <div class="section-header">
            <el-icon><Picture /></el-icon>
            <span>Upload Images</span>
          </div>
        </template>

        <el-form-item label="Animal Photo" prop="imageFile">
          <el-upload
            ref="uploadRef"
            class="image-uploader"
            action="/api/image/upload"
            :headers="uploadHeaders"
            :show-file-list="false"
            :on-success="handleImageSuccess"
            :on-error="handleImageError"
            :before-upload="beforeImageUpload"
            accept="image/*"
          >
            <img v-if="form.imageUrl" :src="fullImageUrl(form.imageUrl)" class="uploaded-image" />
            <el-icon v-else class="image-uploader-icon"><Plus /></el-icon>
          </el-upload>
        </el-form-item>

        <el-form-item v-if="form.imageUrl">
          <el-button
            type="primary"
            @click="analyzeImage"
            :icon="MagicStick"
          >
            AI Smart Analysis
          </el-button>
        </el-form-item>
      </el-card>

      <el-card class="form-section" shadow="never">
        <template #header>
          <div class="section-header">
            <el-icon><Location /></el-icon>
            <span>location</span>
          </div>
        </template>

        <el-form-item label="Location Description" prop="locationText">
          <el-input
            v-model="form.locationText"
            placeholder="Describe the location"
          />
        </el-form-item>

        <el-form-item label="Get Location">
          <div>
            <el-button
              @click="getCurrentLocation"
              :icon="Aim"
            >
              Get Current Location
            </el-button>
            <span v-if="form.longitude && form.latitude" class="location-info">
              Longitude: {{ form.longitude?.toFixed(6) }}, Latitude: {{ form.latitude?.toFixed(6) }}
            </span>
          </div>
        </el-form-item>

        <el-form-item label="Map Selection">
          <div class="map-container">
            <div id="rescue-map" class="map"></div>
            <div class="map-tip">Click map to mark rescue location</div>
          </div>
        </el-form-item>
      </el-card>

      <el-card v-if="aiAnalysisResult" class="form-section" shadow="never">
        <template #header>
          <div class="section-header">
            <el-icon><MagicStick /></el-icon>
            <span>AI Analysis Results</span>
          </div>
        </template>

        <div >
          <!-- Non-animal detection result -->
          <div v-if="aiAnalysisResult.animal_type === 'Non-animal'" class="non-animal-result">
            <el-alert
              title="Detection Result"
              description="No animal detected in this image. Please upload an image containing an animal for rescue analysis."
              type="warning"
              :closable="false"
            />
          </div>
          
          <!-- Animal detection result -->
          <div v-else>
            <div v-if="aiAnalysisResult.animal_type">
              <p><strong>Animal Type:</strong> {{ aiAnalysisResult.animal_type }}</p>
            </div>
            <div v-if="aiAnalysisResult.health_status && aiAnalysisResult.health_status !== 'Not applicable'">
              <p><strong>Health Status:</strong> {{ aiAnalysisResult.health_status }}</p>
            </div>
            <div v-if="aiAnalysisResult.urgency_level && aiAnalysisResult.urgency_level !== 'Not applicable'">
              <el-tag
                :type="getEmergencyTagType(aiAnalysisResult.urgency_level)"
              >
                {{ aiAnalysisResult.urgency_level }}
              </el-tag>
            </div>
            <div v-if="aiAnalysisResult.immediate_actions && aiAnalysisResult.immediate_actions.length > 0 && !aiAnalysisResult.immediate_actions[0].includes('does not contain an animal')">
              <h5>Immediate Actions:</h5>
              <ul>
                <li v-for="action in aiAnalysisResult.immediate_actions" :key="action">
                  {{ action }}
                </li>
              </ul>
            </div>
          </div>
        </div>

        <el-form-item v-if="aiAnalysisResult.animal_type !== 'Non-animal'">
          <el-button type="warning" :icon="Edit">
            Auto Fill Info
          </el-button>
        </el-form-item>
      </el-card>

      <div>
        <el-button @click="resetForm">Reset</el-button>
        <el-button type="primary" >Submit</el-button>
      </div>
    </el-form>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft,
  InfoFilled,
  Picture,
  Plus,
  Location,
  Aim,
  MagicStick,
  Edit
} from '@element-plus/icons-vue'
import api from '@/api/request'
import 'leaflet/dist/leaflet.css'
import L from 'leaflet'

const router = useRouter()

const formRef = ref(null)
const uploadRef = ref(null)
const aiAnalysisResult = ref(null)
let map = null
let marker = null

// Form data, wrapped with reactive so the page updates when data changes
const form = reactive({
  title: '',
  description: '',
  contactInfo: '',
  locationText: '',
  longitude: null,
  latitude: null,
  imageUrl: '',
  originalFile: null,
  animalSpecies: ''
})
const uploadHeaders = {
  'Authorization': localStorage.getItem('token')
}

// --------------------- page function ---------------------
// return to previous page
const goBack = () => {
  router.go(-1)
}

// server address
const baseURL = 'http://localhost:8080'
// full URL
const fullImageUrl = (url) => {
  if (!url) return ''
  // if url is already a URL, return it
  return url.startsWith('http') ? url : baseURL + url
}

// before upload image
const beforeImageUpload = (file) => {
  // check if it is jpg or png
  const isJPGorPNG = file.type === 'image/jpeg' || file.type === 'image/png'

  if (!isJPGorPNG) {
    ElMessage.error('Only JPG/PNG files!')
  }
  // if file is valid, save it for AI analysis
  if (isJPGorPNG) {
    form.originalFile = file
    console.log('save for ai', file)
  }
  // only allow upload if all conditions are met
  return isJPGorPNG
}

// After image upload success
const handleImageSuccess = (response) => {
  if (response.success) {
    form.imageUrl = response.data.imageUrl
    ElMessage.success('Image uploaded successfully')
  } else {
    ElMessage.error('Upload failed: ' + response.message)
  }
}

// Image upload failed
const handleImageError = () => {
  ElMessage.error('Upload failed!')
}

// AI analyze image
const analyzeImage = async () => {
  try {
    // put image file to formData
    const formData = new FormData()
    formData.append('file', form.originalFile)
    // send request to backend
    const response = await api.post('/ai/analyze-animal', formData, {
      headers: {
        'Content-Type': 'multipart/form-data' // Tell server we're sending a file
      }
    })
//if response success
    if (response.success) {
      aiAnalysisResult.value = response.data
      
      // Check if it's a non-animal
      if (response.data.animal_type === 'Non-animal') {
        ElMessage.warning('No animal detected. Please upload an image containing an animal.')
        // Don't auto-fill animal type
      } else {
        ElMessage.success('AI analysis completed!')
        // get ai result and auto fill form
        if (response.data.animal_type) {
          const species = response.data.animal_type
          // simple check if it is in the list
          if (species.includes('Dog')) form.animalSpecies = 'Dog'
          else if (species.includes('Cat')) form.animalSpecies = 'Cat'
          else if (species.includes('Bird')) form.animalSpecies = 'Bird'
          else if (species.includes('Chicken')) form.animalSpecies = 'Chicken'
          else if (species.includes('Duck')) form.animalSpecies = 'Duck'
          else if (species.includes('Goose')) form.animalSpecies = 'Goose'
          else if (species.includes('Rabbit')) form.animalSpecies = 'Rabbit'
          else form.animalSpecies = 'Other' 
        }
      }
    } else {
      ElMessage.error('AI analysis failed: ' + response.message)
    }
  } catch (error) {
    console.error('AI analysis failed:', error)
    ElMessage.error('AI analysis failed, please try again')
  }
}

// set label type
const getEmergencyTagType = (level) => {
  if (level === 'High Emergency' || level === 'Life Critical') {
    return 'danger'
  } else if (level === 'Moderate Emergency') {
    return 'warning'
  } else {
    return 'info'
  }
}

// get current location
const getCurrentLocation = () => {
  if (!map) {
    ElMessage.error('Map is not ready yet!')
    return
  }
  map.locate({
    setView: true,
    maxZoom: 16,
    enableHighAccuracy: true,
    timeout: 10000
  })
  map.once('locationfound', onLocationFound)
  map.once('locationerror', onLocationError)
}

// locate success
const onLocationFound = (e) => {
  const { lat, lng } = e.latlng
  // save to data
  form.latitude = lat
  form.longitude = lng
  // update map marker
  updateMapMarker()
  // show location in input
  form.locationText = `(${lat.toFixed(6)}, ${lng.toFixed(6)})`
  ElMessage.success('Got your location!')
}

// locate error
const onLocationError = (e) => {
  console.error('Location failed:', e.message)
  ElMessage.error('Failed to get location: ' + e.message)
}

// init map
const initMap = () => {
  // wait for page to render
  nextTick(() => {
    if (!map) {
      // default map center is Glasgow
      const defaultLat = form.latitude || 55.8642
      const defaultLng = form.longitude || -4.2518

      // create map instance and set center and zoom level
      map = L.map('rescue-map').setView([defaultLat, defaultLng], 13)

      // add map layer
      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '© OpenStreetMap contributors'
      }).addTo(map)

      // listen to map click event, add marker where clicked
      map.on('click', (e) => {
        const { lat, lng } = e.latlng
        form.latitude = lat
        form.longitude = lng
        updateMapMarker()
        ElMessage.success('Rescue location marked!')
      })

      // if data has latitude and longitude, add initial marker
      if (form.latitude && form.longitude) {
        updateMapMarker()
      }
    }
  })
}

// update map marker
const updateMapMarker = () => {
  // ensure map and latitude and longitude are ready
  if (!map || form.latitude === null || form.longitude === null) {
    return
  }
  // if marker exists, update its position
  if (marker) {
    marker.setLatLng([form.latitude, form.longitude])
  } else {
    // if not, create a new marker
    marker = L.marker([form.latitude, form.longitude]).addTo(map)
  }
  // move map view to marker
  map.setView([form.latitude, form.longitude], 16)
  marker.bindPopup('This is the rescue location').openPopup()
}

// reset form
const resetForm = () => {
  // reset  eleplus
  formRef.value.resetFields()
  // manually clear longitude, latitude, and image
  form.longitude = null
  form.latitude = null
  form.imageUrl = ''
  aiAnalysisResult.value = null
  // remove map marker
  if (marker) {
    map.removeLayer(marker)
    marker = null
  }
}
// onMounted
onMounted(() => {
  initMap()
})

// onUnmounted
onUnmounted(() => {
  // remove map
  if (map) {
    map.remove()
    map = null
  }
})
</script>

<style scoped>
.publish-rescue-container {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
  padding-bottom: 100px; /* for bottom nav */
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #eee;
}

.back-btn {
  color: #409EFF;
  font-size: 16px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}

.header-spacer {
  width: 60px; 
}

.rescue-form {
  width: 100%;
}

.form-section {
  margin-bottom: 20px;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: #303133;
}

.image-uploader {
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: all 0.3s;
}


.image-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 178px;
  height: 178px;
  text-align: center;
  line-height: 178px;
}

.uploaded-image {
  width: 178px;
  height: 178px;
  object-fit: cover;
  display: block;
}

.map-container {
  width: 100%;
}

.map {
  width: 100%;
  height: 300px;
  border-radius: 8px;
  border: 1px solid #dcdfe6;
}

.map-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
  text-align: center;
}

.non-animal-result {
  margin: 15px 0;
}

/* Responsive design */
@media (max-width: 768px) {
  .publish-rescue-container {
    padding: 15px;
  }

  .page-header {
    margin-bottom: 15px;
  }

  .page-title {
    font-size: 18px;
  }
}
</style>