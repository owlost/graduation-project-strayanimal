<template>
  <el-container class="admin-container">
    <el-header class="admin-header">
      <span class="admin-title">Admin Panel</span>
      <el-button type="danger" @click="logout">Logout</el-button>
    </el-header>
    <el-main>
      <el-card>
        <div class="mb-2">
          <el-button type="primary" @click="openAddDialog">Add Activity</el-button>
        </div>
        <el-table :data="activities" style="width: 100%" border>
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="title" label="Activity Name" />
          <el-table-column prop="activityTypeName" label="Activity Type" />
          <el-table-column prop="status" label="Status" />
          <el-table-column label="Images">
            <template #default="scope">
              <el-image v-for="(url, idx) in scope.row.imageUrls" :key="idx" :src="fullImageUrl(url)"
                style="width: 40px; height: 40px; margin-right: 4px" fit="cover" />
            </template>
          </el-table-column>
          <el-table-column label="Actions" width="180">
            <template #default="scope">
              <el-button size="small" @click="editActivity(scope.row)">Edit</el-button>
              <el-button size="small" type="danger" @click="deleteActivity(scope.row.id)">Delete</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <!-- 新增/编辑对话框 -->
      <el-dialog 
        v-model="showAddDialog" 
        :title="isEdit ? 'Edit Activity' : 'Add Activity'" 
        @opened="initMap"
        width="90%"
        :close-on-click-modal="false"
        class="activity-dialog"
      >
        <el-form :model="editForm" :rules="rules" ref="formRef" label-width="100px" class="activity-form">
          <el-form-item label="Activity Title" prop="title">
            <el-input v-model="editForm.title" placeholder="Enter activity title" />
          </el-form-item>
          <el-form-item label="Activity Description">
            <el-input type="textarea" v-model="editForm.description" placeholder="Enter activity description" :rows="3" />
          </el-form-item>
          <el-row :gutter="16" class="form-row">
            <el-col :xs="24" :sm="12">
              <el-form-item label="Activity Type" prop="activityTypeId">
                <el-select v-model="editForm.activityTypeId" placeholder="Select activity type" style="width: 100%">
                  <el-option v-for="item in activityTypes" :key="item.id" :label="item.typeName" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="Location Description">
                <el-input v-model="editForm.locationText" placeholder="e.g., George Square" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="Start Time" prop="startTime">
                <el-date-picker
                  v-model="editForm.startTime"
                  type="datetime"
                  placeholder="Select start time"
                  style="width: 100%"
                  @change="() => formRef.validateField('endTime')"
                />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="End Time" prop="endTime">
                <el-date-picker v-model="editForm.endTime" type="datetime" placeholder="Select end time" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="Total Slots" prop="totalSlots">
                <el-input-number v-model="editForm.totalSlots" :min="0" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="Volunteer Hours">
                <el-input-number v-model="editForm.volunteerHoursCredit" :min="0" :step="0.1" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="Activity Images">
            <el-upload class="upload-demo" action="/api/image/upload" list-type="picture-card" :limit="6"
              :on-success="handleUploadSuccess" :on-remove="handleRemove" :file-list="fileList"
              :headers="uploadHeaders">
              <el-icon>
                <Plus />
              </el-icon>
            </el-upload>
          </el-form-item>
          <el-form-item label="Map Location">
            <div id="map" class="map-container"></div>
            <div class="map-info">
              You can search for locations or click directly on the map to select the activity location. Longitude: {{ editForm.longitude || 'Not selected' }}, Latitude: {{ editForm.latitude || 'Not selected' }}
            </div>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="showAddDialog = false">Cancel</el-button>
          <el-button type="primary" @click="saveActivity">Save</el-button>
        </template>
      </el-dialog>
    </el-main>
  </el-container>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/api/request'
import { useRouter } from 'vue-router'
import 'leaflet/dist/leaflet.css'
import L from 'leaflet'
import { Plus } from '@element-plus/icons-vue'
import 'leaflet-geosearch/dist/geosearch.css'
import { GeoSearchControl, OpenStreetMapProvider } from 'leaflet-geosearch'
import { logout as authLogout } from '@/utils/authUtils'

const formRef = ref(null) // 创建一个表单引用

// Custom validation rule: Check if end time is later than start time
const validateEndTime = (rule, value, callback) => {
  if (value && editForm.value.startTime && value < editForm.value.startTime) {
    callback(new Error('End time cannot be earlier than start time'))
  } else {
    callback()
  }
}

// Define form validation rules
const rules = {
  title: [{ required: true, message: 'Please enter activity title', trigger: 'blur' }],
  activityTypeId: [{ required: true, message: 'Please select activity type', trigger: 'change' }],
  startTime: [{ required: true, message: 'Please select start time', trigger: 'change' }],
  endTime: [
    { required: true, message: 'Please select end time', trigger: 'change' },
    { validator: validateEndTime, trigger: 'change' }
  ],
  totalSlots: [{ required: true, message: 'Please enter total slots', trigger: 'blur' }]
}

const fileList = ref([]) // el-upload图片列表
const router = useRouter()
const activities = ref([]) //活动列表
const showAddDialog = ref(false)
const isEdit = ref(false)

// 要和GroupActivityVO字段一样
const editForm = ref({
  id: null,
  title: '',
  description: '',
  activityTypeId: '',
  locationText: '',
  startTime: '',
  endTime: '',
  totalSlots: 0,
  volunteerHoursCredit: 0,
  status: '',
  longitude: null,
  latitude: null,
  imageIds: [],
  imageUrls: []
})

const activityTypes = ref([])

// 获取token 传给后端进行验证
const uploadHeaders = computed(() => ({
  // 使用 localStorage 获取token，保持原有逻辑
  Authorization: typeof window !== 'undefined' ? localStorage.getItem('token') : ''
}))

const backendBaseUrl = 'http://localhost:8080'
const fullImageUrl = (url) => {
  if (!url) return ''
  // 如果url本身已带http则直接返回，否则加上后端前缀
  return url.startsWith('http') ? url : backendBaseUrl + url
}

const openAddDialog = () => {
  isEdit.value = false
  showAddDialog.value = true
  // 重置表单
  editForm.value = {
    id: null,
    title: '',
    description: '',
    activityTypeId: '',
    locationText: '',
    startTime: '',
    endTime: '',
    totalSlots: 0,
    volunteerHoursCredit: 0,
    status: '',
    longitude: null,
    latitude: null,
    imageIds: [],
    imageUrls: []
  }
  fileList.value = []
}

const fetchActivities = async () => {
  try {
    // 管理员使用专用接口，获取所有活动，不受地理位置限制
    const res = await api.get('/group_activity/admin/all')
    if (res.success) {
      activities.value = res.data
    } else {
      activities.value = []
    }
  } catch (error) {
    console.error('Failed to fetch activity list:', error)
    activities.value = []
  }
}

const fetchActivityTypes = async () => {
  try {
    const res = await api.get('/activity_type')
    if (res.success) {
      activityTypes.value = res.data
    }
  } catch (error) {
    console.error('Failed to fetch activity types:', error)
  }
}

onMounted(() => {
  fetchActivityTypes()
  fetchActivities()
})

const editActivity = (row) => {
  console.log('Data received when clicking edit:', row)
  console.log('imageIds when editing:', row.imageIds)
  console.log('imageUrls when editing:', row.imageUrls)
  
  isEdit.value = true
  showAddDialog.value = true
  // 直接使用后端返回的camelCase格式，不需要映射
  editForm.value = {
    id: row.id,
    title: row.title,
    description: row.description,
    status: row.status,
    longitude: row.longitude,
    latitude: row.latitude,
    activityTypeId: row.activityTypeId,
    locationText: row.locationText,
    startTime: row.startTime,
    endTime: row.endTime,
    totalSlots: row.totalSlots,
    volunteerHoursCredit: row.volunteerHoursCredit,
    imageIds: Array.isArray(row.imageIds) ? [...row.imageIds] : [],
    imageUrls: Array.isArray(row.imageUrls) ? [...row.imageUrls] : []
  }
  fileList.value = (row.imageUrls || []).map((url, idx) => ({
    name: `Image ${idx + 1}`,
    url: fullImageUrl(url),
    status: 'finished',
    // 把图片的ID也存入fileList的每个对象中
    id: (row.imageIds && row.imageIds[idx]) ? row.imageIds[idx] : null
  }))
  
  console.log('editForm.imageIds set when editing:', editForm.value.imageIds)
  console.log('fileList set when editing:', fileList.value)
}

const saveActivity = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      try {
        // 在保存前同步图片数据，确保fileList和editForm.imageIds一致
        syncImageData()
        
        console.log('Saving activity, current imageIds:', editForm.value.imageIds)
        console.log('Saving activity, current fileList:', fileList.value)
        
        // 直接使用 editForm，不需要转换，因为已经统一使用camelCase
        // 确保imageIds是普通数组而不是Proxy对象
        const imageIdsArray = Array.isArray(editForm.value.imageIds) 
          ? [...editForm.value.imageIds] 
          : [];
        
        const payload = {
          id: editForm.value.id,
          title: editForm.value.title,
          description: editForm.value.description,
          status: editForm.value.status,
          longitude: editForm.value.longitude,
          latitude: editForm.value.latitude,
          activityTypeId: editForm.value.activityTypeId,
          locationText: editForm.value.locationText,
          startTime: editForm.value.startTime,
          endTime: editForm.value.endTime,
          totalSlots: editForm.value.totalSlots,
          volunteerHoursCredit: editForm.value.volunteerHoursCredit,
          imageIds: imageIdsArray
        };
        
        console.log('Complete payload sent to backend:', payload)
        console.log('imageIds array content:', imageIdsArray)
        console.log('imageIds array length:', imageIdsArray.length)
        console.log('imageIds array type:', typeof imageIdsArray, Array.isArray(imageIdsArray))

        if (isEdit.value) {
          console.log('Executing edit operation, activity ID:', editForm.value.id)
          await api.put(`/group_activity/${editForm.value.id}`, payload)
          ElMessage.success('Edit successful')
        } else {
          console.log('Executing add operation')
          await api.post('/group_activity', payload)
          ElMessage.success('Add successful')
        }
        showAddDialog.value = false
        fetchActivities()
      } catch (error) {
        console.error('Failed to save activity:', error)
        ElMessage.error('Operation failed')
      }
    }
  })
}

const deleteActivity = async (id) => {
  try {
    await api.delete(`/group_activity/${id}`)
    ElMessage.success('Delete successful')
    fetchActivities()
  } catch (error) {
    console.error('Failed to delete activity:', error)
    ElMessage.error('Delete failed')
  }
}

const logout = () => {
  // 使用统一的认证工具函数清除登录信息
  authLogout()
  router.push('/my')
}

// 同步图片数据，确保fileList和editForm.imageIds一致
const syncImageData = () => {
  // 从fileList中提取所有有效的图片ID
  const validImageIds = []
  const validImageUrls = []
  
  fileList.value.forEach(file => {
    if (file.id) {
      // 已保存的图片，使用file.id
      validImageIds.push(file.id)
      // 从完整URL中提取相对路径
      const relativeUrl = file.url.replace(backendBaseUrl, '')
      validImageUrls.push(relativeUrl)
    } else if (file.response && file.response.data) {
      // 新上传的图片，使用response中的ID
      validImageIds.push(file.response.data.id)
      validImageUrls.push(file.response.data.imageUrl)
    }
  })
  
  // 更新editForm中的图片数据，确保是普通数组
  editForm.value.imageIds = [...validImageIds]
  editForm.value.imageUrls = [...validImageUrls]
  
  console.log('Image data sync completed:', {
    fileList: fileList.value,
    imageIds: validImageIds,
    imageUrls: validImageUrls,
    editFormImageIds: editForm.value.imageIds
  })
}

// 地图相关
let map = null
let marker = null

const initMap = () => {
  setTimeout(() => {
    if (!map) {
      map = L.map('map').setView([
        editForm.value.latitude || 55.8642,  // 格拉斯哥坐标
        editForm.value.longitude || -4.2518
      ], 13)

      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '© OpenStreetMap contributors'
      }).addTo(map)

      // 添加搜索功能 - 使用 ES6 模块方式
      try {
        const provider = new OpenStreetMapProvider({
          params: {
            email: 'your-email@example.com', // 遵守 Nominatim 的使用政策，建议提供邮箱
          },
          searchUrl: '/nominatim/search', // 使用我们配置的代理路径
          reverseUrl: '/nominatim/reverse',
        });

        const search = new GeoSearchControl({
          provider: provider, // 使用配置好的provider
          style: 'button',
          autoComplete: true,
          autoCompleteDelay: 250,
          showMarker: true,
          retainZoomLevel: false,
          animateZoom: true,
          autoClose: true,
          searchLabel: 'Search location...',
          keepResult: false
        })

        map.addControl(search)

        // 监听搜索结果
        map.on('geosearch/showlocation', function(result) {
          const { x, y } = result.location
          editForm.value.latitude = y
          editForm.value.longitude = x

          if (marker) {
            marker.setLatLng([y, x])
          } else {
            marker = L.marker([y, x]).addTo(map)
          }
        })
      } catch (error) {
        console.warn('Search function initialization failed, but map click functionality is still available:', error)
      }

      // 地图点击拾取
      map.on('click', function (e) {
        const { lat, lng } = e.latlng
        editForm.value.latitude = lat
        editForm.value.longitude = lng
        if (marker) {
          marker.setLatLng([lat, lng])
        } else {
          marker = L.marker([lat, lng]).addTo(map)
        }
      })

    } else {
      map.invalidateSize()
      // 编辑时自动pin
      if (editForm.value.latitude && editForm.value.longitude) {
        map.setView([editForm.value.latitude, editForm.value.longitude], 15)
        if (marker) {
          marker.setLatLng([editForm.value.latitude, editForm.value.longitude])
        } else {
          marker = L.marker([editForm.value.latitude, editForm.value.longitude]).addTo(map)
        }
      }
    }
  }, 200)
}

const handleUploadSuccess = (response, file, fileListArr) => {
  if (response && response.data) {
    // 保存图片ID和URL
    editForm.value.imageIds.push(response.data.id)
    editForm.value.imageUrls.push(response.data.imageUrl)
    fileList.value = fileListArr
    console.log('Upload successful, current imageIds:', editForm.value.imageIds)
  }
}

const handleRemove = (file, fileListArr) => {
  console.log('Delete image, file:', file, 'fileListArr:', fileListArr);
  
  // 优先使用文件对象中的id来查找并删除
  if (file.id) {
    const idToRemove = file.id;
    const urlToRemove = file.url.replace(backendBaseUrl, ''); // 从完整url中移除前缀，得到相对url

    // 从 imageIds 数组中移除
    const idIdx = editForm.value.imageIds.indexOf(idToRemove);
    if (idIdx !== -1) {
      editForm.value.imageIds.splice(idIdx, 1);
    }

    // 从 imageUrls 数组中移除
    const urlIdx = editForm.value.imageUrls.indexOf(urlToRemove);
    if (urlIdx !== -1) {
      editForm.value.imageUrls.splice(urlIdx, 1);
    }
  } else {
    // 对于新上传还未保存的图片，它们没有id，依赖el-upload的默认行为和on-success处理
    // 但如果它们有response，说明是刚上传成功的，也需要移除
    const newFileId = (file.response && file.response.data) ? file.response.data.id : null;
    if (newFileId) {
       const idIdx = editForm.value.imageIds.indexOf(newFileId);
       if (idIdx !== -1) {
         editForm.value.imageIds.splice(idIdx, 1);
       }
    }
  }

  fileList.value = fileListArr;
  console.log('After deletion, current imageIds:', editForm.value.imageIds);
}
</script>

<style scoped>
.admin-container {
  max-width: 600px;
  margin: 0 auto;
  min-height: 100vh;
  background: #f9fafb;
}

.admin-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #fff;
  border-bottom: 1px solid #e5e7eb;
  font-size: 20px;
  font-weight: bold;
  color: #1f2937;
  padding: 16px;
}

.admin-title {
  font-size: 20px;
  font-weight: bold;
}

.mb-2 {
  margin-bottom: 16px;
}

/* 弹框样式优化 */
.activity-dialog {
  max-width: 800px;
}

.activity-dialog .el-dialog {
  margin: 5vh auto !important;
  max-height: 90vh;
  overflow-y: auto;
}

.activity-dialog .el-dialog__body {
  padding: 20px;
  max-height: calc(90vh - 120px);
  overflow-y: auto;
}

/* 表单样式优化 */
.activity-form {
  max-width: 100%;
}

.form-row {
  margin-bottom: 0;
}

.form-row .el-col {
  margin-bottom: 16px;
}

/* 地图容器样式 */
.map-container {
  height: 240px;
  width: 100%;
  border-radius: 8px;
  margin-bottom: 8px;
  border: 1px solid #dcdfe6;
}

.map-info {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
  line-height: 1.4;
}

/* 移动端优化 */
@media (max-width: 768px) {
  .activity-dialog .el-dialog {
    width: 95% !important;
    margin: 2vh auto !important;
    max-height: 96vh;
  }
  
  .activity-dialog .el-dialog__body {
    padding: 15px;
    max-height: calc(96vh - 100px);
  }
  
  .activity-form .el-form-item__label {
    width: 80px !important;
    text-align: left;
  }
  
  .form-row .el-col {
    margin-bottom: 12px;
  }
  
  .map-container {
    height: 200px;
  }
  
  .map-info {
    font-size: 11px;
  }
}

@media (max-width: 480px) {
  .activity-dialog .el-dialog {
    width: 98% !important;
    margin: 1vh auto !important;
  }
  
  .activity-dialog .el-dialog__body {
    padding: 10px;
  }
  
  .activity-form .el-form-item__label {
    width: 70px !important;
    font-size: 14px;
  }
  
  .map-container {
    height: 180px;
  }
}
</style>
