<template>
  <el-container class="admin-container">
    <el-header class="admin-header">
      <span class="admin-title">后台管理</span>
      <el-button type="danger" @click="logout">退出登录</el-button>
    </el-header>
    <el-main>
      <el-card>
        <div class="mb-2">
          <el-button type="primary" @click="openAddDialog">新增活动</el-button>
        </div>
        <el-table :data="activities" style="width: 100%" border>
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="title" label="活动名称" />
          <el-table-column prop="status" label="状态" />
          <el-table-column label="图片">
            <template #default="scope">
              <el-image v-for="(url, idx) in scope.row.imageUrls" :key="idx" :src="fullImageUrl(url)"
                style="width: 40px; height: 40px; margin-right: 4px" fit="cover" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="180">
            <template #default="scope">
              <el-button size="small" @click="editActivity(scope.row)">编辑</el-button>
              <el-button size="small" type="danger" @click="deleteActivity(scope.row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
      <!-- 新增/编辑对话框 -->
      <el-dialog v-model="showAddDialog" :title="isEdit ? '编辑活动' : '新增活动'" @opened="initMap">
        <el-form :model="editForm" label-width="100px" class="activity-form">
          <el-form-item label="活动标题">
            <el-input v-model="editForm.title" placeholder="请输入活动标题" />
          </el-form-item>
          <el-form-item label="活动描述">
            <el-input type="textarea" v-model="editForm.description" placeholder="请输入活动描述" :rows="3" />
          </el-form-item>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="活动类型">
                <el-select v-model="editForm.activity_type_id" placeholder="请选择活动类型">
                  <el-option v-for="item in activityTypes" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="地点文本描述">
                <el-input v-model="editForm.location_text" placeholder="如：乔治广场" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="开始时间">
                <el-date-picker v-model="editForm.start_time" type="datetime" placeholder="选择开始时间" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="结束时间">
                <el-date-picker v-model="editForm.end_time" type="datetime" placeholder="选择结束时间" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="总名额">
                <el-input-number v-model="editForm.total_slots" :min="0" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="志愿时长(小时)">
                <el-input-number v-model="editForm.volunteer_hours_credit" :min="0" :step="0.1" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="活动图片">
            <el-upload
              class="upload-demo"
              action="/api/image/upload"
              list-type="picture-card"
              :limit="6"
              :on-success="handleUploadSuccess"
              :on-remove="handleRemove"
              :file-list="fileList"
              :headers="uploadHeaders"
            >
              <el-icon><Plus /></el-icon>
            </el-upload>
          </el-form-item>
          <el-form-item label="地图拾取">
            <div id="map" style="height: 240px; width: 100%; border-radius: 8px; margin-bottom: 8px;"></div>
            <div class="text-xs text-gray-500 mt-1">
              点击地图选择活动地点，经度：{{ editForm.longitude || '未选择' }}，纬度：{{ editForm.latitude || '未选择' }}
            </div>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="showAddDialog = false">取消</el-button>
          <el-button type="primary" @click="saveActivity">保存</el-button>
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
import 'leaflet-control-geocoder/dist/Control.Geocoder.css'
import 'leaflet-control-geocoder'
import { Plus } from '@element-plus/icons-vue'

const fileList = ref([]) // el-upload图片列表
const router = useRouter()
const activities = ref([])
const showAddDialog = ref(false)
const isEdit = ref(false)
const editForm = ref({
  id: null,
  title: '',
  description: '',
  activity_type_id: '',
  location_text: '',
  start_time: '',
  end_time: '',
  total_slots: 0,
  volunteer_hours_credit: 0,
  status: '',
  longitude: null,
  latitude: null,
  imageIds: [],
  imageUrls: []
})
const activityTypes = ref([])
const uploadHeaders = computed(() => ({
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
    activity_type_id: '',
    location_text: '',
    start_time: '',
    end_time: '',
    total_slots: 0,
    volunteer_hours_credit: 0,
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
    const res = await api.get('/group_activity')
    if (res.success) {
      activities.value = res.data
    } else {
      activities.value = []
    }
  } catch {
    activities.value = []
  }
}

const fetchActivityTypes = async () => {
  try {
    const res = await api.get('/activity_type')
    if (res.success) {
      activityTypes.value = res.data
    }
  } catch { }
}

onMounted(() => {
  fetchActivityTypes()
  fetchActivities()
})

const editActivity = (row) => {
  isEdit.value = true
  showAddDialog.value = true
  // 回显表单
  editForm.value = {
    ...row,
    imageIds: row.imageUrls ? row.imageUrls.map((_, idx) => row.imageIds ? row.imageIds[idx] : null) : [],
    imageUrls: row.imageUrls || []
  }
  fileList.value = (row.imageUrls || []).map((url, idx) => ({
    name: `图片${idx + 1}`,
    url: fullImageUrl(url),
    status: 'finished'
  }))
}

const saveActivity = async () => {
  try {
    const payload = { ...editForm.value }
    if (isEdit.value) {
      await api.put(`/group_activity/${editForm.value.id}`, payload)
      ElMessage.success('编辑成功')
    } else {
      await api.post('/group_activity', payload)
      ElMessage.success('新增成功')
    }
    showAddDialog.value = false
    fetchActivities()
  } catch {
    ElMessage.error('操作失败')
  }
}

const deleteActivity = async (id) => {
  try {
    await api.delete(`/group_activity/${id}`)
    ElMessage.success('删除成功')
    fetchActivities()
  } catch {
    ElMessage.error('删除失败')
  }
}

const logout = () => {
  localStorage.removeItem('token')
  router.push('/my')
}

// 地图相关
let map = null
let marker = null
let geocoder = null
const initMap = () => {
  setTimeout(() => {
    if (!map) {
      map = L.map('map').setView([
        editForm.value.latitude || 31.2304,
        editForm.value.longitude || 121.4737
      ], 13)
      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '© OpenStreetMap contributors'
      }).addTo(map)
      // 地名搜索
      geocoder = L.Control.geocoder({
        defaultMarkGeocode: false
      })
        .on('markgeocode', function (e) {
          const { lat, lng } = e.geocode.center
          editForm.value.latitude = lat
          editForm.value.longitude = lng
          map.setView([lat, lng], 16)
          if (marker) {
            marker.setLatLng([lat, lng])
          } else {
            marker = L.marker([lat, lng]).addTo(map)
          }
        })
        .addTo(map)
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
  }
}

const handleRemove = (file, fileListArr) => {
  // 根据URL移除对应的ID
  const idx = editForm.value.imageUrls.indexOf(file.url)
  if (idx !== -1) {
    editForm.value.imageUrls.splice(idx, 1)
    editForm.value.imageIds.splice(idx, 1)
  }
  fileList.value = fileListArr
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
</style>
