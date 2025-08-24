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
      :rules="rules"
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
          <div class="field-tip">AI will auto-fill after image analysis</div>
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
          <div class="field-tip">Help volunteers find the place</div>
        </el-form-item>

        <el-form-item label="Get Location">
          <div class="location-actions">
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

        <div class="analysis-section">
          <div v-if="aiAnalysisResult.animal_type" class="analysis-item">
            <p><strong>Animal Type:</strong> {{ aiAnalysisResult.animal_type }}</p>
          </div>
          <div v-if="aiAnalysisResult.health_status" class="analysis-item">
            <p><strong>Health Status:</strong> {{ aiAnalysisResult.health_status }}</p>
          </div>
          <div v-if="aiAnalysisResult.urgency_level" class="analysis-item">
            <el-tag
              :type="getEmergencyTagType(aiAnalysisResult.urgency_level)"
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

        <el-form-item>
          <el-button type="warning" @click="autoFillFromAI" :icon="Edit">
            Auto Fill Info
          </el-button>
        </el-form-item>
      </el-card>

      <div class="form-actions">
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

// 表单数据，用reactive包裹，这样数据变了页面会跟着变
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

// 表单验证规则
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

// 图片上传要用的请求头，这个是从本地存的token拿的
const uploadHeaders = {
  'Authorization': localStorage.getItem('token')
}

// --------------------- 页面功能函数 ---------------------
// 返回上一页
const goBack = () => {
  router.go(-1)
}

// 图片上传相关的函数
// 服务器地址，图片要从这里加载
const myServerAddress = 'http://localhost:8080'
// 拼接完整的图片URL
const fullImageUrl = (url) => {
  if (!url) return ''
  // 如果url本身已经是网址了，就不用再加了
  return url.startsWith('http') ? url : myServerAddress + url
}

// 上传图片之前会检查文件
const beforeImageUpload = (file) => {
  // 检查是不是jpg或者png
  const isJPGorPNG = file.type === 'image/jpeg' || file.type === 'image/png'
  // 检查图片大小，不能超过2MB
  const isLt2M = file.size / 1024 / 1024 < 2

  if (!isJPGorPNG) {
    ElMessage.error('Only JPG/PNG files!')
  }
  if (!isLt2M) {
    ElMessage.error('File too large! Max 2MB')
  }

  // 如果文件符合要求，就保存下来给AI分析用
  if (isJPGorPNG && isLt2M) {
    form.originalFile = file
    console.log('好的，把原始图片文件存起来了，准备给AI分析用:', file)
  }

  // 只有都符合才允许上传
  return isJPGorPNG && isLt2M
}

// 图片上传成功后
const handleImageSuccess = (response) => {
  console.log('图片上传成功了！服务器给的回复是:', response)
  if (response.success) {
    // 拿到服务器返回的图片地址
    form.imageUrl = response.data.imageUrl
    ElMessage.success('Image uploaded successfully')
    // 这里没有自动调用AI分析，需要用户自己点按钮
  } else {
    ElMessage.error('Upload failed: ' + response.message)
  }
}

// 图片上传失败了
const handleImageError = () => {
  ElMessage.error('Upload failed!')
}

// AI分析图片
const analyzeImage = async () => {
  // 检查一下有没有上传图片
  if (!form.originalFile) {
    ElMessage.warning('You need to upload a photo first')
    return
  }

  try {
    // 创建一个表单数据对象，把图片文件放进去
    const formData = new FormData()
    formData.append('file', form.originalFile)

    // 发送请求给服务器的AI接口
    const response = await api.post('/ai/analyze-animal', formData, {
      headers: {
        'Content-Type': 'multipart/form-data' // 告诉服务器我们传的是文件
      }
    })

    if (response.success) {
      // 拿到AI分析的结果
      aiAnalysisResult.value = response.data
      ElMessage.success('AI analysis completed!')

      // 看看AI分析出来的是什么动物，然后自动填到表单里
      if (response.data.animal_type) {
        const species = response.data.animal_type
        // 简单粗暴地检查一下是不是我们列表里的动物
        if (species.includes('Dog')) form.animalSpecies = 'Dog'
        else if (species.includes('Cat')) form.animalSpecies = 'Cat'
        else if (species.includes('Bird')) form.animalSpecies = 'Bird'
        else if (species.includes('Chicken')) form.animalSpecies = 'Chicken'
        else if (species.includes('Duck')) form.animalSpecies = 'Duck'
        else if (species.includes('Goose')) form.animalSpecies = 'Goose'
        else if (species.includes('Rabbit')) form.animalSpecies = 'Rabbit'
        else form.animalSpecies = 'Other' // 都不匹配就是Other
        console.log('AI说这是个', form.animalSpecies, '自动填好了')
      }
    } else {
      ElMessage.error('AI analysis failed: ' + response.message)
    }
  } catch (error) {
    console.error('AI分析出错了:', error)
    ElMessage.error('AI analysis failed, please try again')
  }
}

// 根据AI分析的紧急程度给标签上色
const getEmergencyTagType = (level) => {
  // 用一堆if else来判断标签的颜色
  if (level === 'High Emergency' || level === 'Life Critical') {
    return 'danger'
  } else if (level === 'Moderate Emergency') {
    return 'warning'
  } else if (level === 'Non-urgent') {
    return 'success'
  } else {
    return 'info'
  }
}

// 把AI分析的结果自动填到表单里
const autoFillFromAI = () => {
  // 先检查有没有AI分析结果
  if (!aiAnalysisResult.value) return

  const analysis = aiAnalysisResult.value

  // 如果标题是空的，就用AI分析的动物种类来填
  if (!form.title && analysis.animal_type) {
    form.title = `Rescue ${analysis.animal_type}`
  }

  // 把AI分析的健康状况和紧急程度加到描述里
  const aiInfo = []
  if (analysis.health_status) {
    aiInfo.push(`Health Status: ${analysis.health_status}`)
  }
  if (analysis.urgency_level) {
    aiInfo.push(`Urgency Level: ${analysis.urgency_level}`)
  }

  // 如果有AI信息，就追加到描述的后面
  if (aiInfo.length > 0) {
    const aiText = aiInfo.join('; ')
    if (form.description) {
      form.description += `\n\nAI Analysis: ${aiText}`
    } else {
      form.description = `AI Analysis: ${aiText}`
    }
  }

  ElMessage.success('AI info auto-filled into form!')
}

// 获取当前位置
const getCurrentLocation = () => {
  if (!map) {
    ElMessage.error('Map is not ready yet!')
    return
  }
  // 告诉地图开始定位
  map.locate({
    setView: true, // 定位成功后自动把地图视角移到当前位置
    maxZoom: 16,
    enableHighAccuracy: true,
    timeout: 10000
  })

  // 监听定位成功事件
  map.once('locationfound', onLocationFound)
  // 监听定位失败事件
  map.once('locationerror', onLocationError)
}

// 定位成功后做的事情
const onLocationFound = (e) => {
  const { lat, lng } = e.latlng
  // 把经纬度存到数据里
  form.latitude = lat
  form.longitude = lng
  // 更新地图上的标记
  updateMapMarker()
  // 在输入框里显示经纬度，方便看
  form.locationText = `(${lat.toFixed(6)}, ${lng.toFixed(6)})`
  ElMessage.success('Got your location!')
}

// 定位失败后做的事情
const onLocationError = (e) => {
  console.error('定位失败了:', e.message)
  ElMessage.error('Failed to get location: ' + e.message)
}

// 初始化地图
const initMap = () => {
  // 等页面渲染好再初始化
  nextTick(() => {
    if (!map) {
      // 默认地图中心点，就是格拉斯哥
      const defaultLat = form.latitude || 55.8642
      const defaultLng = form.longitude || -4.2518

      // 创建地图实例，并设置中心和缩放级别
      map = L.map('rescue-map').setView([defaultLat, defaultLng], 13)

      // 添加地图图层
      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '© OpenStreetMap contributors'
      }).addTo(map)

      // 监听地图点击事件，点击哪里就在哪里放标记
      map.on('click', (e) => {
        const { lat, lng } = e.latlng
        form.latitude = lat
        form.longitude = lng
        updateMapMarker()
        ElMessage.success('Rescue location marked!')
      })

      // 如果数据里本来就有经纬度，就加个初始标记
      if (form.latitude && form.longitude) {
        updateMapMarker()
      }
    }
  })
}

// 更新地图上的标记点
const updateMapMarker = () => {
  // 确保地图和经纬度都准备好了，不然就啥也不干
  if (!map || form.latitude === null || form.longitude === null) {
    return
  }

  // 如果已经有标记了，就更新它的位置
  if (marker) {
    marker.setLatLng([form.latitude, form.longitude])
  } else {
    // 如果没有，就创建一个新标记
    marker = L.marker([form.latitude, form.longitude]).addTo(map)
  }
  // 把地图视角移动到标记点
  map.setView([form.latitude, form.longitude], 16)
  // 给标记点加个弹窗
  marker.bindPopup('This is the rescue location').openPopup()
}

// 重置表单
const resetForm = () => {
  // 用element-plus的函数来重置表单
  formRef.value.resetFields()
  // 手动把经纬度和图片清空
  form.longitude = null
  form.latitude = null
  form.imageUrl = ''
  aiAnalysisResult.value = null

  // 还要把地图上的标记也去掉
  if (marker) {
    map.removeLayer(marker)
    marker = null
  }
}

// 组件加载时，就执行这个函数
onMounted(() => {
  initMap()
})

// 组件卸载时，就执行这个函数
onUnmounted(() => {
  // 卸载地图，防止内存泄漏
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