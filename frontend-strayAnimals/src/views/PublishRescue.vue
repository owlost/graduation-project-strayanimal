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
        返回
      </el-button>
      <h2 class="page-title">发布救助信息（演示）</h2>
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
            <span>基本信息</span>
          </div>
        </template>

        <el-form-item label="救助标题" prop="title">
          <el-input
            v-model="form.title"
            placeholder="请输入救助标题，如：小猫被困需要救助"
            maxlength="100"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="详细描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            placeholder="请详细描述动物的情况、发现地点、状态等信息"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="联系方式" prop="contactInfo">
          <el-input
            v-model="form.contactInfo"
            placeholder="请输入您的联系方式"
            maxlength="50"
          />
        </el-form-item>

        <el-form-item label="动物种类" prop="animalSpecies">
          <el-select
            v-model="form.animalSpecies"
            placeholder="请选择动物种类"
            clearable
            filterable
            allow-create
            style="width: 100%"
          >
            <el-option label="狗" value="狗" />
            <el-option label="猫" value="猫" />
            <el-option label="鸟" value="鸟" />
            <el-option label="鸡" value="鸡" />
            <el-option label="鸭" value="鸭" />
            <el-option label="鹅" value="鹅" />
            <el-option label="兔子" value="兔子" />
            <el-option label="其他" value="其他" />
          </el-select>
          <div class="field-tip">AI分析后会自动填充，也可以手动选择或输入</div>
        </el-form-item>
      </el-card>

      <!-- 图片上传 -->
      <el-card class="form-section" shadow="never">
        <template #header>
          <div class="section-header">
            <el-icon><Picture /></el-icon>
            <span>上传图片</span>
          </div>
        </template>

        <el-form-item label="动物照片" prop="imageFile">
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
          <div class="upload-tip">只能上传jpg/png文件，且不超过2MB</div>
        </el-form-item>

        <!-- AI分析按钮 -->
        <el-form-item v-if="form.imageUrl">
          <el-button
            type="primary"
            @click="analyzeImage"
            :loading="analyzing"
            :icon="MagicStick"
          >
            {{ analyzing ? 'AI分析中...' : 'AI智能分析' }}
          </el-button>
        </el-form-item>
      </el-card>

      <!-- 位置信息 -->
      <el-card class="form-section" shadow="never">
        <template #header>
          <div class="section-header">
            <el-icon><Location /></el-icon>
            <span>位置信息</span>
          </div>
        </template>

        <el-form-item label="位置描述" prop="locationText">
          <el-input
            v-model="form.locationText"
            placeholder="请描述具体位置，如：XX大学校园内、XX小区门口"
            maxlength="100"
          />
          <div class="field-tip">请手动描述具体位置，便于志愿者准确找到地点</div>
        </el-form-item>

        <el-form-item label="获取位置">
          <div class="location-actions">
            <el-button
              @click="getCurrentLocation"
              :loading="gettingLocation"
              :icon="Aim"
            >
              {{ gettingLocation ? '定位中...' : '获取当前位置' }}
            </el-button>
            <span v-if="form.longitude && form.latitude" class="location-info">
              经度: {{ form.longitude?.toFixed(6) }}, 纬度: {{ form.latitude?.toFixed(6) }}
            </span>
          </div>
        </el-form-item>

        <!-- 地图拾取 -->
        <el-form-item label="地图选点">
          <div class="map-container">
            <div id="rescue-map" class="map"></div>
            <div class="map-tip">点击地图标记救助地点</div>
          </div>
        </el-form-item>
      </el-card>

      <!-- AI分析结果 -->
      <el-card v-if="aiAnalysisResult" class="form-section" shadow="never">
        <template #header>
          <div class="section-header">
            <el-icon><MagicStick /></el-icon>
            <span>AI分析结果</span>
          </div>
        </template>

        <!-- 紧急度评估 -->
        <div v-if="aiAnalysisResult.emergency_assessment" class="analysis-section">
          <h4>紧急度评估</h4>
          <el-tag
            :type="getEmergencyTagType(aiAnalysisResult.emergency_assessment.priority_level)"
            size="large"
          >
            {{ aiAnalysisResult.emergency_assessment.priority_level }}
          </el-tag>
          <p><strong>是否需要立即帮助：</strong>{{ aiAnalysisResult.emergency_assessment.needs_immediate_help }}</p>
          <p><strong>预计响应时间：</strong>{{ aiAnalysisResult.emergency_assessment.response_time_needed }}</p>
        </div>

        <!-- 立即行动指导 -->
        <div v-if="aiAnalysisResult.immediate_actions" class="analysis-section">
          <h4>立即行动指导</h4>
          <ul class="action-list">
            <li v-for="action in aiAnalysisResult.immediate_actions" :key="action">
              {{ action }}
            </li>
          </ul>
        </div>

        <!-- 动物分析 -->
        <div v-if="aiAnalysisResult.animal_analysis" class="analysis-section">
          <h4>动物分析</h4>
          <p><strong>种类品种：</strong>{{ aiAnalysisResult.animal_analysis.species_and_breed }}</p>
          <p><strong>年龄体型：</strong>{{ aiAnalysisResult.animal_analysis.age_and_size }}</p>
          <p><strong>健康状况：</strong>{{ aiAnalysisResult.animal_analysis.health_condition }}</p>
        </div>

        <!-- 自动填充按钮 -->
        <el-form-item>
          <el-button type="warning" @click="autoFillFromAI" :icon="Edit">
            自动填充信息
          </el-button>
        </el-form-item>
      </el-card>

      <!-- 提交按钮 -->
      <div class="form-actions">
        <el-button size="large" @click="resetForm">重置</el-button>
        <el-button
          type="primary"
          size="large"
          @click="submitForm"
          :loading="submitting"
        >
          {{ submitting ? '处理中...' : '完成填写（演示）' }}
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

// 表单验证规则
const rules = {
  title: [
    { required: true, message: '请输入救助标题', trigger: 'blur' },
    { min: 5, max: 100, message: '标题长度在 5 到 100 个字符', trigger: 'blur' }
  ],
  description: [
    { required: true, message: '请输入详细描述', trigger: 'blur' },
    { min: 10, max: 500, message: '描述长度在 10 到 500 个字符', trigger: 'blur' }
  ],
  contactInfo: [
    { required: true, message: '请输入联系方式', trigger: 'blur' }
  ],
  locationText: [
    { required: true, message: '请输入位置描述', trigger: 'blur' }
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
    ElMessage.error('只能上传 JPG/PNG 格式的图片!')
  }
  if (!isLt2M) {
    ElMessage.error('上传图片大小不能超过 2MB!')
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
    ElMessage.success('图片上传成功')
  } else {
    ElMessage.error('图片上传失败：' + response.message)
  }
}

const handleImageError = () => {
  ElMessage.error('图片上传失败')
}

// AI分析
const analyzeImage = async () => {
  if (!form.originalFile) {
    ElMessage.warning('请先上传图片')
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
      if (response.data.animal_analysis && response.data.animal_analysis.species_and_breed) {
        const speciesInfo = response.data.animal_analysis.species_and_breed
        console.log('AI识别的动物种类:', speciesInfo)

        // 从AI分析结果中提取主要动物种类
        const extractedSpecies = extractAnimalSpecies(speciesInfo)
        if (extractedSpecies) {
          form.animalSpecies = extractedSpecies
          console.log('自动填充动物种类:', extractedSpecies)
        }
      }

      ElMessage.success('AI分析完成，已自动填充动物种类')
    } else {
      ElMessage.error('AI分析失败：' + response.message)
    }
  } catch (error) {
    console.error('AI分析失败:', error)
    ElMessage.error('AI分析失败，请稍后重试')
  } finally {
    analyzing.value = false
  }
}

// 从AI分析结果中提取动物种类
const extractAnimalSpecies = (speciesInfo) => {
  if (!speciesInfo) return null

  const info = speciesInfo.toLowerCase()

  // 定义关键词映射
  const speciesMap = [
    { keywords: ['狗', 'dog', '犬', '金毛', '哈士奇', '柴犬', '泰迪', '拉布拉多'], species: '狗' },
    { keywords: ['猫', 'cat', '咪', '橘猫', '黑猫', '白猫', '波斯猫', '英短'], species: '猫' },
    { keywords: ['鸟', 'bird', '鸽子', '麻雀', '燕子', '喜鹊'], species: '鸟' },
    { keywords: ['鸡', 'chicken', '公鸡', '母鸡', '小鸡'], species: '鸡' },
    { keywords: ['鸭', 'duck', '鸭子'], species: '鸭' },
    { keywords: ['鹅', 'goose', '鹅子', '白鹅'], species: '鹅' },
    { keywords: ['兔', 'rabbit', '兔子'], species: '兔子' }
  ]

  // 按优先级查找匹配的种类
  for (const mapping of speciesMap) {
    for (const keyword of mapping.keywords) {
      if (info.includes(keyword)) {
        return mapping.species
      }
    }
  }

  return '其他' // 默认返回其他
}

// 紧急度标签类型
const getEmergencyTagType = (level) => {
  const levelMap = {
    '高紧急': 'danger',
    '中等紧急': 'warning',
    '低紧急': 'info',
    '非紧急': 'success'
  }
  return levelMap[level] || 'info'
}

// 从AI分析结果自动填充表单
const autoFillFromAI = () => {
  if (!aiAnalysisResult.value) return

  const analysis = aiAnalysisResult.value

  // 自动填充标题（如果为空）
  if (!form.title && analysis.animal_analysis?.species_and_breed) {
    form.title = `救助${analysis.animal_analysis.species_and_breed}`
  }

  // 自动填充描述（追加AI分析信息）
  const aiDescriptions = []
  if (analysis.animal_analysis?.health_condition) {
    aiDescriptions.push(`健康状况：${analysis.animal_analysis.health_condition}`)
  }
  if (analysis.emergency_assessment?.priority_level) {
    aiDescriptions.push(`紧急程度：${analysis.emergency_assessment.priority_level}`)
  }
  if (analysis.animal_analysis?.age_and_size) {
    aiDescriptions.push(`年龄体型：${analysis.animal_analysis.age_and_size}`)
  }

  if (aiDescriptions.length > 0) {
    const aiInfo = aiDescriptions.join('；')
    if (form.description) {
      form.description += `\n\nAI分析：${aiInfo}`
    } else {
      form.description = `AI分析：${aiInfo}`
    }
  }

  ElMessage.success('已自动填充AI分析信息')
}

// 位置获取 - 使用Leaflet的locate方法
const getCurrentLocation = () => {
  if (!map) {
    ElMessage.error('地图尚未加载完成')
    return
  }

  gettingLocation.value = true

  // 添加定位事件监听器
  map.once('locationfound', onLocationFound)
  map.once('locationerror', onLocationError)

  // 使用Leaflet的locate方法
  map.locate({
    setView: true,
    maxZoom: 16,
    enableHighAccuracy: true,
    timeout: 10000,
    maximumAge: 60000
  })
}

// 处理定位成功事件
const onLocationFound = async (e) => {
  gettingLocation.value = false
  const { lat, lng } = e.latlng

  // 更新坐标
  form.latitude = lat
  form.longitude = lng

  // 逆地理编码获取地址
  try {
    const address = await getAddressFromCoordinates(lat, lng)
    if (address) {
      form.location = address
      ElMessage.success('位置获取成功')
    } else {
      ElMessage.warning('位置获取成功，但地址解析失败')
    }
  } catch (error) {
    console.error('地址解析错误:', error)
    ElMessage.warning('位置获取成功，但地址解析失败')
  }
}

// 处理定位失败事件
const onLocationError = (e) => {
  gettingLocation.value = false
  console.error('定位失败:', e.message)
  ElMessage.error('定位失败: ' + e.message)
}

// 逆地理编码 - 根据坐标获取地址，使用Leaflet Control Geocoder
const getAddressFromCoordinates = async (lat, lng) => {
  try {
    // 创建地理编码器实例
    const geocoder = L.Control.Geocoder.nominatim({
      serviceUrl: 'https://nominatim.openstreetmap.org/',
      htmlTemplate: function(r) {
        return r.name
      }
    })

    // 执行逆地理编码
    return new Promise((resolve, reject) => {
      geocoder.reverse(
        L.latLng(lat, lng),
        1, // 只获取一个结果
        (results) => {
          if (results && results.length > 0) {
            const result = results[0]
            let address = result.name || result.html || ''

            // 简化地址，移除一些冗余信息
            address = address
              .replace(/中华人民共和国/, '')
              .replace(/China/, '')
              .replace(/\s+/g, ' ')
              .trim()
              .substring(0, 100) // 限制长度

            console.log('逆地理编码成功:', address)
            resolve(address)
          } else {
            console.warn('逆地理编码未找到结果')
            resolve(null)
          }
        },
        (error) => {
          console.error('逆地理编码失败:', error)
          reject(error)
        }
      )
    })
  } catch (error) {
    console.error('逆地理编码失败:', error)
    return null
  }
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
        ElMessage.success('位置已标记，请手动填写位置描述')
      })

      // 初始标记
      if (form.latitude && form.longitude) {
        updateMapMarker()
      }
    }
  })
}

const updateMapMarker = () => {
  if (!map || !form.latitude || !form.longitude) return

  if (marker) {
    marker.setLatLng([form.latitude, form.longitude])
  } else {
    marker = L.marker([form.latitude, form.longitude]).addTo(map)
  }

  marker.bindPopup('救助地点').openPopup()
}

// 表单提交（演示版本 - 不保存到数据库）
const submitForm = async () => {
  try {
    // 表单验证
    await formRef.value.validate()

    if (!form.latitude || !form.longitude) {
      ElMessage.warning('请选择救助地点')
      return
    }

    if (!form.imageUrl) {
      ElMessage.warning('请上传动物照片')
      return
    }

    submitting.value = true

    // 模拟提交过程
    await new Promise(resolve => setTimeout(resolve, 1000))

    ElMessage.success('救助信息填写完成！（演示模式，未保存到数据库）')

    // 显示填写的信息摘要
    await ElMessageBox.alert(
      `<div style="text-align: left;">
        <h4>填写信息摘要：</h4>
        <p><strong>标题：</strong>${form.title}</p>
        <p><strong>位置：</strong>${form.location || '已获取坐标'}</p>
        <p><strong>动物种类：</strong>${form.animalSpecies || '未识别'}</p>
        <p><strong>AI分析：</strong>${aiAnalysisResult.value ? '已完成' : '未分析'}</p>
        <p><strong>图片：</strong>已上传</p>
      </div>`,
      '信息确认',
      {
        dangerouslyUseHTMLString: true,
        confirmButtonText: '返回首页',
        type: 'success'
      }
    )

    // 返回首页
    router.push('/')

  } catch (error) {
    if (error !== 'cancel') {
      console.error('表单验证失败:', error)
      ElMessage.error('请检查填写信息')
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
