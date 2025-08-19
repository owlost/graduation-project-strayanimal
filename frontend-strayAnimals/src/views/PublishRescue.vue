<template>
  <div class="publish-rescue-container">
    <!-- 页面头部 -->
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

    <!-- 发布表单 -->
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="100px"
      class="rescue-form"
    >
      <!-- 基本信息 -->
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
          <div class="field-tip">AI will auto-fill after image analysis</div>
        </el-form-item>
      </el-card>

      <!-- 图片上传 -->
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

        <!-- AI分析按钮 -->
        <el-form-item v-if="form.imageUrl">
          <el-button
            type="primary"
            @click="analyzeImage"
            :loading="analyzing"
            :icon="MagicStick"
          >
            {{ analyzing ? 'AI Analyzing...' : 'AI Smart Analysis' }}
          </el-button>
        </el-form-item>
      </el-card>

      <!-- 位置信息 -->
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
          <div class="field-tip">Help volunteers find the place</div>
        </el-form-item>

        <el-form-item label="Get Location">
          <div class="location-actions">
            <el-button
              @click="getCurrentLocation"
              :loading="gettingLocation"
              :icon="Aim"
            >
              {{ gettingLocation ? 'Locating...' : 'Get Current Location' }}
            </el-button>
            <span v-if="form.longitude && form.latitude" class="location-info">
              Longitude: {{ form.longitude?.toFixed(6) }}, Latitude: {{ form.latitude?.toFixed(6) }}
            </span>
          </div>
        </el-form-item>

        <!-- 地图拾取 -->
        <el-form-item label="Map Selection">
          <div class="map-container">
            <div id="rescue-map" class="map"></div>
            <div class="map-tip">Click map to mark rescue location</div>
          </div>
        </el-form-item>
      </el-card>

      <!-- AI分析结果 -->
      <el-card v-if="aiAnalysisResult" class="form-section" shadow="never">
        <template #header>
          <div class="section-header">
            <el-icon><MagicStick /></el-icon>
            <span>AI Analysis Results</span>
          </div>
        </template>

        <!-- 简化的AI分析结果 -->
        <div class="analysis-section">
          <h4>AI Analysis Results</h4>
          <div v-if="aiAnalysisResult.animal_type" class="analysis-item">
            <p><strong>Animal Type:</strong> {{ aiAnalysisResult.animal_type }}</p>
          </div>
          <div v-if="aiAnalysisResult.health_status" class="analysis-item">
            <p><strong>Health Status:</strong> {{ aiAnalysisResult.health_status }}</p>
          </div>
          <div v-if="aiAnalysisResult.urgency_level" class="analysis-item">
            <el-tag
              :type="getEmergencyTagType(aiAnalysisResult.urgency_level)"
              size="large"
            >
              {{ aiAnalysisResult.urgency_level }}
            </el-tag>
          </div>
          <div v-if="aiAnalysisResult.immediate_actions && aiAnalysisResult.immediate_actions.length > 0" class="analysis-item">
            <h5>Immediate Actions:</h5>
            <ul class="action-list">
              <li v-for="action in aiAnalysisResult.immediate_actions" :key="action">
                {{ action }}
              </li>
            </ul>
          </div>
        </div>

        <!-- Auto fill button -->
        <el-form-item>
          <el-button type="warning" @click="autoFillFromAI" :icon="Edit">
            Auto Fill Info
          </el-button>
        </el-form-item>
      </el-card>

      <!-- 提交按钮 -->
      <div class="form-actions">
        <el-button size="large" @click="resetForm">Reset</el-button>
        <el-button
          type="primary"
          size="large"
          @click="submitForm"
          :loading="submitting"
        >
          {{ submitting ? 'Submitting...' : 'Submit (Demo)' }}
        </el-button>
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
import 'leaflet-control-geocoder/dist/Control.Geocoder.css'
import L from 'leaflet'
import 'leaflet-control-geocoder'

const router = useRouter()

// 响应式数据
const formRef = ref(null)
const uploadRef = ref(null)
const analyzing = ref(false)
const gettingLocation = ref(false)
const submitting = ref(false)
const aiAnalysisResult = ref(null)

// 表单数据
const form = reactive({
  title: '',
  description: '',
  contactInfo: '',
  locationText: '',
  longitude: null,
  latitude: null,
  imageUrl: '',
  imageId: null,
  imageFile: null,
  originalFile: null, // 添加原始文件保存
  animalSpecies: '' // 添加动物种类字段
})

// Form validation rules
const rules = {
  title: [
    { required: true, message: 'Please enter title', trigger: 'blur' },
    { min: 5, max: 100, message: 'Title: 5-100 characters', trigger: 'blur' }
  ],
  description: [
    { required: true, message: 'Please enter description', trigger: 'blur' },
    { min: 10, max: 500, message: 'Description: 10-500 characters', trigger: 'blur' }
  ],
  contactInfo: [
    { required: true, message: 'Please enter contact info', trigger: 'blur' }
  ],
  locationText: [
    { required: true, message: 'Please enter location', trigger: 'blur' }
  ]
}

// 上传配置
const uploadHeaders = {
  'Authorization': localStorage.getItem('token')
}

// 地图相关
let map = null
let marker = null

// 页面方法
const goBack = () => {
  router.go(-1)
}

// 图片上传相关
const backendBaseUrl = 'http://localhost:8080'
const fullImageUrl = (url) => {
  if (!url) return ''
  // 如果url本身已带http则直接返回，否则加上后端前缀
  return url.startsWith('http') ? url : backendBaseUrl + url
}

const beforeImageUpload = (file) => {
  const isJPG = file.type === 'image/jpeg' || file.type === 'image/png'
  const isLt2M = file.size / 1024 / 1024 < 2

  if (!isJPG) {
    ElMessage.error('Only JPG/PNG files!')
  }
  if (!isLt2M) {
    ElMessage.error('File too large! Max 2MB')
  }

  // 保存原始文件用于AI分析
  if (isJPG && isLt2M) {
    form.originalFile = file
    console.log('保存原始文件用于AI分析:', file)
  }

  return isJPG && isLt2M
}

const handleImageSuccess = (response) => {
  console.log('图片上传响应:', response)
  if (response.success) {
    // 后端返回的是 imageUrl 不是 url
    form.imageUrl = response.data.imageUrl
    form.imageId = response.data.id
    form.imageFile = response.data
    console.log('图片URL:', form.imageUrl)
    console.log('完整图片URL:', fullImageUrl(form.imageUrl))
    ElMessage.success('Image uploaded')
  } else {
    ElMessage.error('Upload failed: ' + response.message)
  }
}

const handleImageError = () => {
  ElMessage.error('Upload failed')
}

// AI分析
const analyzeImage = async () => {
  if (!form.originalFile) {
    ElMessage.warning('Upload image first')
    return
  }

  analyzing.value = true
  try {
    const formData = new FormData()
    formData.append('file', form.originalFile)
    console.log('使用保存的原始文件进行AI分析:', form.originalFile)

    const response = await api.post('/ai/analyze-animal', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })

    if (response.success) {
      aiAnalysisResult.value = response.data

      // 自动填充动物种类
      if (response.data.animal_type) {
        const speciesInfo = response.data.animal_type
        console.log('AI识别的动物种类:', speciesInfo)

        // 从AI分析结果中提取主要动物种类
        const extractedSpecies = extractAnimalSpecies(speciesInfo)
        if (extractedSpecies) {
          form.animalSpecies = extractedSpecies
          console.log('自动填充动物种类:', extractedSpecies)
        }
      }

      ElMessage.success('AI analysis completed')
    } else {
      ElMessage.error('AI analysis failed: ' + response.message)
    }
  } catch (error) {
    console.error('AI分析失败:', error)
    ElMessage.error('AI analysis failed, try again')
  } finally {
    analyzing.value = false
  }
}

// 从AI分析结果中提取动物种类
const extractAnimalSpecies = (speciesInfo) => {
  if (!speciesInfo) return null

  const info = speciesInfo.toLowerCase()

  // 定义关键词映射 - 更新为英文输出
  const speciesMap = [
    { keywords: ['狗', 'dog', '犬', '金毛', 'golden retriever', '哈士奇', 'husky', '柴犬', 'shiba', '泰迪', 'poodle', '拉布拉多', 'labrador'], species: 'Dog' },
    { keywords: ['猫', 'cat', '咪', 'kitten', '橘猫', '黑猫', '白猫', '波斯猫', 'persian', '英短', 'british'], species: 'Cat' },
    { keywords: ['鸟', 'bird', '鸽子', 'pigeon', '麻雀', 'sparrow', '燕子', 'swallow', '喜鹊', 'magpie'], species: 'Bird' },
    { keywords: ['鸡', 'chicken', '公鸡', 'rooster', '母鸡', 'hen', '小鸡', 'chick'], species: 'Chicken' },
    { keywords: ['鸭', 'duck', '鸭子'], species: 'Duck' },
    { keywords: ['鹅', 'goose', '鹅子', '白鹅'], species: 'Goose' },
    { keywords: ['兔', 'rabbit', '兔子', 'bunny'], species: 'Rabbit' }
  ]

  // 按优先级查找匹配的种类
  for (const mapping of speciesMap) {
    for (const keyword of mapping.keywords) {
      if (info.includes(keyword)) {
        return mapping.species
      }
    }
  }

  return 'Other' // 默认返回其他
}

// 紧急度标签类型
const getEmergencyTagType = (level) => {
  const levelMap = {
    'High Emergency': 'danger',
    'Moderate Emergency': 'warning',
    'Low Priority': 'info',
    'Life Critical': 'danger',
    'Non-urgent': 'success'
  }
  return levelMap[level] || 'info'
}

// 从AI分析结果自动填充表单
const autoFillFromAI = () => {
  if (!aiAnalysisResult.value) return

  const analysis = aiAnalysisResult.value

  // 自动填充标题（如果为空）
  if (!form.title && analysis.animal_type) {
    form.title = `Rescue ${analysis.animal_type}`
  }

  // 自动填充描述（追加AI分析信息）
  const aiDescriptions = []
  if (analysis.health_status) {
    aiDescriptions.push(`Health Status: ${analysis.health_status}`)
  }
  if (analysis.urgency_level) {
    aiDescriptions.push(`Urgency Level: ${analysis.urgency_level}`)
  }

  if (aiDescriptions.length > 0) {
    const aiInfo = aiDescriptions.join('; ')
    if (form.description) {
      form.description += `\n\nAI Analysis: ${aiInfo}`
    } else {
      form.description = `AI Analysis: ${aiInfo}`
    }
  }

  ElMessage.success('AI info auto-filled')
}

// 位置获取 - 使用Leaflet的locate方法
const getCurrentLocation = () => {
  if (!map) {
    ElMessage.error('Map not ready')
    return
  }

  gettingLocation.value = true

  // 添加定位事件监听器
  map.once('locationfound', onLocationFound)
  map.once('locationerror', onLocationError)

  // 使用Leaflet的locate方法
  map.locate({
    setView: false,  // 改为false，让updateMapMarker来控制视图
    maxZoom: 16,
    enableHighAccuracy: true,
    timeout: 10000,
    maximumAge: 60000
  })
}

// 处理定位成功事件
const onLocationFound = (e) => {
  gettingLocation.value = false
  const { lat, lng } = e.latlng

  console.log('onLocationFound: 定位成功', { lat, lng })

  // 更新坐标
  form.latitude = lat
  form.longitude = lng

  // 更新地图标记
  updateMapMarker()

  // 简单显示坐标信息
  form.locationText = `${lat.toFixed(6)}, ${lng.toFixed(6)}`

  ElMessage.success('Location obtained')
}

// 处理定位失败事件
const onLocationError = (e) => {
  gettingLocation.value = false
  console.error('定位失败:', e.message)
  ElMessage.error('Location failed: ' + e.message)
}

// 地图相关
const initMap = () => {
  nextTick(() => {
    if (!map) {
      // 默认位置（格拉斯哥）
      const defaultLat = form.latitude || 55.8642
      const defaultLng = form.longitude || -4.2518

      map = L.map('rescue-map').setView([defaultLat, defaultLng], 13)

      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '© OpenStreetMap contributors'
      }).addTo(map)

      // 地图点击事件
      map.on('click', (e) => {
        const { lat, lng } = e.latlng
        form.latitude = lat
        form.longitude = lng
        updateMapMarker()
        ElMessage.success('Location marked')
      })

      // 初始标记
      if (form.latitude && form.longitude) {
        updateMapMarker()
      }
    }
  })
}

const updateMapMarker = () => {
  if (!map || !form.latitude || !form.longitude) {
    console.log('updateMapMarker: 缺少必要条件', { map: !!map, lat: form.latitude, lng: form.longitude })
    return
  }

  console.log('updateMapMarker: 更新标记到位置', form.latitude, form.longitude)

  // 更新地图视图到新位置
  map.setView([form.latitude, form.longitude], 16)

  if (marker) {
    console.log('updateMapMarker: 更新现有标记位置')
    marker.setLatLng([form.latitude, form.longitude])
  } else {
    console.log('updateMapMarker: 创建新标记')
    marker = L.marker([form.latitude, form.longitude]).addTo(map)
  }

  marker.bindPopup('Rescue Location').openPopup()
  console.log('updateMapMarker: 标记已添加并显示弹窗')
}

// 表单提交（演示版本 - 不保存到数据库）
const submitForm = async () => {
  try {
    // 表单验证
    await formRef.value.validate()

    if (!form.latitude || !form.longitude) {
      ElMessage.warning('Please select location')
      return
    }

    if (!form.imageUrl) {
      ElMessage.warning('Please upload photo')
      return
    }

    submitting.value = true

    // 模拟提交过程
    await new Promise(resolve => setTimeout(resolve, 1000))

    ElMessage.success('Rescue info submitted! (Demo mode)')

    // Show summary
    await ElMessageBox.alert(
      `<div style="text-align: left;">
        <h4>Summary:</h4>
        <p><strong>Title:</strong> ${form.title}</p>
        <p><strong>Location:</strong> ${form.locationText || 'GPS location'}</p>
        <p><strong>Animal:</strong> ${form.animalSpecies || 'Unknown'}</p>
        <p><strong>AI Analysis:</strong> ${aiAnalysisResult.value ? 'Done' : 'Not done'}</p>
        <p><strong>Photo:</strong> Uploaded</p>
      </div>`,
      'Submitted',
      {
        dangerouslyUseHTMLString: true,
        confirmButtonText: 'Back to Home',
        type: 'success'
      }
    )

    // 返回首页
    router.push('/')

  } catch (error) {
    if (error !== 'cancel') {
      console.error('表单验证失败:', error)
      ElMessage.error('Please check your input')
    }
  } finally {
    submitting.value = false
  }
}

// 重置表单
const resetForm = () => {
  formRef.value.resetFields()
  form.longitude = null
  form.latitude = null
  form.imageUrl = ''
  form.imageFile = null
  aiAnalysisResult.value = null

  // 清除地图标记
  if (marker) {
    map.removeLayer(marker)
    marker = null
  }
}

// 生命周期
onMounted(() => {
  initMap()
})

onUnmounted(() => {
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
  padding-bottom: 100px; /* 为底部导航留空间 */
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
  width: 60px; /* 平衡左侧返回按钮 */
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

/* 图片上传 */
.image-uploader {
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: all 0.3s;
}

.image-uploader:hover {
  border-color: #409EFF;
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

.upload-tip {
  font-size: 12px;
  color: #606266;
  margin-top: 8px;
}

/* 位置信息 */
.location-actions {
  display: flex;
  align-items: center;
  gap: 15px;
  flex-wrap: wrap;
}

.location-info {
  font-size: 12px;
  color: #909399;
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

/* AI分析结果 */
.analysis-section {
  margin-bottom: 20px;
  padding: 15px;
  background: #f8f9fa;
  border-radius: 8px;
}

.analysis-section h4 {
  margin: 0 0 10px 0;
  color: #303133;
  font-size: 14px;
  font-weight: 600;
}

.action-list {
  margin: 10px 0;
  padding-left: 20px;
}

.action-list li {
  margin-bottom: 5px;
  color: #606266;
}

/* 表单操作 */
.form-actions {
  display: flex;
  justify-content: center;
  gap: 20px;
  margin-top: 30px;
  padding-top: 20px;
  border-top: 1px solid #eee;
}

/* 字段提示 */
.field-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
  line-height: 1.4;
}

/* 响应式设计 */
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

  .form-actions {
    flex-direction: column;
    gap: 10px;
  }

  .form-actions .el-button {
    width: 100%;
  }
}
</style>
