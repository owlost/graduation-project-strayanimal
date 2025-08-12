<template>
  <div class="ai-analyzer-container">
    <!-- 简单的头部 -->
    <div class="header">
      <button @click="goBack">← 返回</button>
      <h2>AI动物救助分析器</h2>
    </div>

    <!-- 上传区域 -->
    <div class="upload-section">
      <input type="file" @change="handleImageSelect" accept="image/*" />
      <div v-if="imagePreview">
        <img :src="imagePreview" alt="预览" style="max-width: 300px;" />
      </div>
    </div>

    <!-- 分析按钮 -->
    <div v-if="selectedImage">
      <button @click="analyzeImage" :disabled="analyzing">
        {{ analyzing ? '分析中...' : '开始AI分析' }}
      </button>
    </div>

    <!-- 分析结果 -->
    <div v-if="analysisResults" class="results">
      <!-- 紧急度评估 -->
      <div v-if="analysisResults.emergency_assessment" class="emergency-section">
        <h3>🚨 紧急度评估</h3>
        <div class="emergency-grid">
          <div class="emergency-item" :class="getPriorityLevelClass(analysisResults.emergency_assessment.priority_level)">
            <strong>紧急等级:</strong> {{ analysisResults.emergency_assessment.priority_level }}
          </div>
          <div class="emergency-item">
            <strong>需要立即救助:</strong> {{ analysisResults.emergency_assessment.needs_immediate_help }}
          </div>
          <div class="emergency-item">
            <strong>建议响应时间:</strong> {{ analysisResults.emergency_assessment.response_time_needed }}
          </div>
          <div v-if="analysisResults.emergency_assessment.risk_factors" class="emergency-item risk-factors">
            <strong>主要风险:</strong> {{ analysisResults.emergency_assessment.risk_factors }}
          </div>
        </div>
      </div>

      <!-- 现场指导 -->
      <div class="field-guidance">
        <div v-if="analysisResults.immediate_actions && analysisResults.immediate_actions.length > 0" class="immediate-actions">
          <h3>⚡ 现场立即行动</h3>
          <div v-for="(action, index) in analysisResults.immediate_actions" :key="index" class="action-item priority">
            <span class="action-number priority-number">{{ index + 1 }}</span>
            <span class="action-text">{{ action }}</span>
          </div>
        </div>

        <div v-if="analysisResults.do_not_actions && analysisResults.do_not_actions.length > 0" class="do-not-actions">
          <h3>⛔ 绝对禁止事项</h3>
          <div v-for="(action, index) in analysisResults.do_not_actions" :key="index" class="action-item danger">
            <span class="action-icon">❌</span>
            <span class="action-text">{{ action }}</span>
          </div>
        </div>
      </div>

      <!-- 志愿者需求信息 -->
      <div v-if="analysisResults.volunteer_needs" class="volunteer-needs">
        <h3>👥 志愿者需求</h3>
        <div class="needs-grid">
          <div v-if="analysisResults.volunteer_needs.required_volunteer_type" class="need-item">
            <strong>🎯 需要志愿者类型:</strong>
            <p>{{ analysisResults.volunteer_needs.required_volunteer_type }}</p>
          </div>
          <div v-if="analysisResults.volunteer_needs.required_items" class="need-item">
            <strong>🎒 需要携带物品:</strong>
            <p>{{ analysisResults.volunteer_needs.required_items }}</p>
          </div>
          <div v-if="analysisResults.volunteer_needs.estimated_people_needed" class="need-item">
            <strong>👨‍👩‍👧‍👦 预计需要人数:</strong>
            <p>{{ analysisResults.volunteer_needs.estimated_people_needed }}</p>
          </div>
          <div v-if="analysisResults.volunteer_needs.location_requirements" class="need-item">
            <strong>📍 地点要求:</strong>
            <p>{{ analysisResults.volunteer_needs.location_requirements }}</p>
          </div>
        </div>
      </div>

      <!-- 动物状况分析 -->
      <div v-if="analysisResults.animal_analysis" class="animal-analysis">
        <h3>🐾 动物状况分析</h3>
        <div class="analysis-grid">
          <div v-if="analysisResults.animal_analysis.species_and_breed" class="analysis-item">
            <strong>🔍 种类品种:</strong>
            <p>{{ analysisResults.animal_analysis.species_and_breed }}</p>
          </div>
          <div v-if="analysisResults.animal_analysis.age_and_size" class="analysis-item">
            <strong>📏 年龄体型:</strong>
            <p>{{ analysisResults.animal_analysis.age_and_size }}</p>
          </div>
          <div v-if="analysisResults.animal_analysis.health_condition" class="analysis-item">
            <strong>🏥 健康状况:</strong>
            <p>{{ analysisResults.animal_analysis.health_condition }}</p>
          </div>
          <div v-if="analysisResults.animal_analysis.behavior_prediction" class="analysis-item">
            <strong>😊 行为预判:</strong>
            <p>{{ analysisResults.animal_analysis.behavior_prediction }}</p>
          </div>
        </div>
      </div>

      <!-- 后续计划 -->
      <div v-if="analysisResults.follow_up_plan" class="follow-up-plan">
        <h3>📋 后续安排计划</h3>
        <div class="plan-grid">
          <div v-if="analysisResults.follow_up_plan.medical_urgency" class="plan-item">
            <strong>🚑 医疗紧急程度:</strong>
            <p>{{ analysisResults.follow_up_plan.medical_urgency }}</p>
          </div>
          <div v-if="analysisResults.follow_up_plan.temporary_care" class="plan-item">
            <strong>🏠 临时安置建议:</strong>
            <p>{{ analysisResults.follow_up_plan.temporary_care }}</p>
          </div>
          <div v-if="analysisResults.follow_up_plan.long_term_plan" class="plan-item">
            <strong>🎯 长期安排:</strong>
            <p>{{ analysisResults.follow_up_plan.long_term_plan }}</p>
          </div>
        </div>
      </div>

      <!-- 自动生成的求助内容 -->
      <div v-if="analysisResults.generated_content" class="generated-content">
        <h3>📝 一键发布内容</h3>

        <div v-if="analysisResults.generated_content.volunteer_recruitment_post" class="content-item recruitment-post">
          <h4>🆘 志愿者招募帖</h4>
          <div class="content-text">{{ analysisResults.generated_content.volunteer_recruitment_post }}</div>
          <div class="content-actions">
            <button @click="copyToClipboard(analysisResults.generated_content.volunteer_recruitment_post)" class="copy-btn">复制内容</button>
            <button @click="createRescuePost(analysisResults.generated_content.volunteer_recruitment_post)" class="post-btn">直接发布救助帖</button>
          </div>
        </div>

        <div v-if="analysisResults.generated_content.vet_consultation_info" class="content-item vet-info">
          <h4>👩‍⚕️ 兽医咨询信息</h4>
          <div class="content-text">{{ analysisResults.generated_content.vet_consultation_info }}</div>
          <button @click="copyToClipboard(analysisResults.generated_content.vet_consultation_info)" class="copy-btn">复制给兽医</button>
        </div>

        <div v-if="analysisResults.generated_content.social_media_appeal" class="content-item social-media">
          <h4>📢 社交媒体扩散文案</h4>
          <div class="content-text">{{ analysisResults.generated_content.social_media_appeal }}</div>
          <button @click="copyToClipboard(analysisResults.generated_content.social_media_appeal)" class="copy-btn">复制分享</button>
        </div>
      </div>

      <!-- 兼容性：显示传统标签（如果存在） -->
      <div v-if="analysisResults.tags && analysisResults.tags.length > 0" class="legacy-tags">
        <h3>🏷️ 识别标签</h3>
        <div v-for="tag in analysisResults.tags" :key="tag.label" class="tag-item">
          <span class="tag-label">{{ tag.label }}</span>
          <span class="confidence">({{ (tag.confidence * 100).toFixed(1) }}%)</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/api/request'

const router = useRouter()
const selectedImage = ref(null)
const imagePreview = ref('')
const analyzing = ref(false)
const analysisResults = ref(null)

// 返回上一页
const goBack = () => {
  router.back()
}

// 处理图片选择
const handleImageSelect = (event) => {
  const file = event.target.files[0]
  if (file) {
    selectedImage.value = file
    imagePreview.value = URL.createObjectURL(file)
    analysisResults.value = null
  }
}

// 开始分析图片
const analyzeImage = async () => {
  if (!selectedImage.value) {
    ElMessage.warning('请先选择图片')
    return
  }

  analyzing.value = true

  try {
    // 创建FormData上传图片
    const formData = new FormData()
    formData.append('file', selectedImage.value)

    // 调用AI分析API
    const response = await api.post('/ai/analyze-animal', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })

    if (response.success) {
      analysisResults.value = response.data
      ElMessage.success('分析完成！')
      console.log('AI分析结果:', response.data)
    } else {
      ElMessage.error(response.message || '分析失败，请重试')
    }
  } catch (error) {
    console.error('AI分析失败:', error)
    ElMessage.error('分析失败，请检查网络连接')
  } finally {
    analyzing.value = false
  }
}

// 获取紧急等级的样式类
const getPriorityLevelClass = (priorityLevel) => {
  if (!priorityLevel) return ''

  if (priorityLevel.includes('生命危急')) return 'danger-critical'
  if (priorityLevel.includes('高度紧急')) return 'danger-high'
  if (priorityLevel.includes('中等紧急')) return 'danger-medium'
  if (priorityLevel.includes('低优先级')) return 'danger-low'

  return ''
}

// 复制到剪贴板
const copyToClipboard = async (text) => {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制到剪贴板')
  } catch {
    // 降级方案
    const textArea = document.createElement('textarea')
    textArea.value = text
    document.body.appendChild(textArea)
    textArea.select()
    document.execCommand('copy')
    document.body.removeChild(textArea)
    ElMessage.success('已复制到剪贴板')
  }
}

// 创建救助帖 - 引导用户到发布页面
const createRescuePost = (content) => {
  // 可以将内容保存到sessionStorage，然后跳转到发布页面
  sessionStorage.setItem('ai_generated_post', content)
  ElMessage.success('内容已保存，即将跳转到发布页面')

  // 这里可以跳转到你的救助帖发布页面
  // router.push('/publish-rescue')

  // 暂时只是提示用户
  setTimeout(() => {
    ElMessage.info('功能开发中：将集成到救助帖发布系统')
  }, 1000)
}
</script>

<style scoped>
.ai-analyzer-container {
  padding: 20px;
  max-width: 900px;
  margin: 0 auto;
}

.header {
  margin-bottom: 20px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.upload-section {
  margin-bottom: 20px;
}

.results {
  margin-top: 20px;
  padding: 20px;
  border: 1px solid #ddd;
  border-radius: 8px;
}

.results h3 {
  margin-top: 25px;
  margin-bottom: 15px;
  color: #333;
  border-bottom: 2px solid #409eff;
  padding-bottom: 8px;
  font-size: 18px;
}

/* 紧急度评估样式 */
.emergency-section {
  margin-bottom: 25px;
  padding: 15px;
  border-radius: 8px;
  background: linear-gradient(135deg, #fff3e0 0%, #ffecb3 100%);
  border-left: 5px solid #ff9800;
}

.emergency-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 10px;
  margin-top: 10px;
}

.emergency-item {
  padding: 10px;
  background: white;
  border-radius: 6px;
  border: 1px solid #ddd;
}

.danger-critical {
  background: #ffebee !important;
  border-color: #f44336 !important;
  color: #c62828;
}

.danger-high {
  background: #fff3e0 !important;
  border-color: #ff9800 !important;
  color: #f57c00;
}

.danger-medium {
  background: #e8f5e8 !important;
  border-color: #4caf50 !important;
  color: #388e3c;
}

.danger-low {
  background: #e3f2fd !important;
  border-color: #2196f3 !important;
  color: #1976d2;
}

.risk-factors {
  grid-column: 1 / -1;
}

/* 现场指导样式 */
.field-guidance {
  margin-bottom: 25px;
}

.immediate-actions, .do-not-actions {
  margin-bottom: 20px;
}

.action-item {
  margin-bottom: 12px;
  padding: 12px;
  border-radius: 6px;
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.action-item.priority {
  background: #e8f5e8;
  border-left: 4px solid #4caf50;
}

.action-item.danger {
  background: #ffebee;
  border-left: 4px solid #f44336;
}

.priority-number {
  background: #4caf50;
  color: white;
  border-radius: 50%;
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
  font-size: 12px;
  min-width: 24px;
}

.action-icon {
  font-size: 16px;
}

.action-text {
  flex: 1;
  line-height: 1.5;
}

/* 志愿者需求样式 */
.volunteer-needs {
  margin-bottom: 25px;
}

.needs-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 15px;
  margin-top: 10px;
}

.need-item {
  padding: 15px;
  background: #f0f8ff;
  border-radius: 8px;
  border-left: 4px solid #2196f3;
}

.need-item strong {
  display: block;
  margin-bottom: 8px;
  color: #1976d2;
}

.need-item p {
  margin: 0;
  line-height: 1.5;
  color: #455a64;
}

/* 动物状况分析样式 */
.animal-analysis {
  margin-bottom: 25px;
}

.analysis-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 15px;
  margin-top: 10px;
}

.analysis-item {
  padding: 15px;
  background: #f8f9fa;
  border-radius: 8px;
  border-left: 4px solid #6c757d;
}

.analysis-item strong {
  display: block;
  margin-bottom: 8px;
  color: #495057;
}

.analysis-item p {
  margin: 0;
  line-height: 1.5;
  color: #6c757d;
}

/* 后续计划样式 */
.follow-up-plan {
  margin-bottom: 25px;
}

.plan-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 15px;
  margin-top: 10px;
}

.plan-item {
  padding: 15px;
  background: #fef7e0;
  border-radius: 8px;
  border-left: 4px solid #ffc107;
}

.plan-item strong {
  display: block;
  margin-bottom: 8px;
  color: #f57c00;
}

.plan-item p {
  margin: 0;
  line-height: 1.5;
  color: #795548;
}

/* 自动生成内容样式 */
.generated-content {
  margin-bottom: 25px;
}

.content-item {
  margin-bottom: 20px;
  padding: 15px;
  border-radius: 8px;
  border: 1px solid #dadce0;
}

.recruitment-post {
  background: linear-gradient(135deg, #e3f2fd 0%, #bbdefb 100%);
  border-left: 5px solid #2196f3;
}

.vet-info {
  background: linear-gradient(135deg, #f3e5f5 0%, #e1bee7 100%);
  border-left: 5px solid #9c27b0;
}

.social-media {
  background: linear-gradient(135deg, #e8f5e8 0%, #c8e6c9 100%);
  border-left: 5px solid #4caf50;
}

.content-item h4 {
  margin: 0 0 10px 0;
  color: #333;
  font-size: 16px;
}

.content-text {
  background: white;
  padding: 12px;
  border-radius: 4px;
  border: 1px solid #e0e0e0;
  line-height: 1.6;
  margin-bottom: 10px;
  white-space: pre-wrap;
  font-size: 14px;
}

.content-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.copy-btn {
  background: #28a745;
  color: white;
  border: none;
  padding: 6px 12px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
}

.copy-btn:hover {
  background: #218838;
}

.post-btn {
  background: #007bff;
  color: white;
  border: none;
  padding: 6px 12px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
}

.post-btn:hover {
  background: #0056b3;
}

/* 兼容性：传统标签样式 */
.legacy-tags {
  margin-top: 25px;
  padding-top: 20px;
  border-top: 1px solid #ddd;
}

.tag-item {
  display: inline-block;
  margin: 5px 8px 5px 0;
  padding: 5px 10px;
  background: #e3f2fd;
  border-radius: 15px;
  border: 1px solid #2196f3;
}

.tag-label {
  color: #1976d2;
  font-weight: 500;
}

.confidence {
  color: #666;
  font-size: 12px;
  margin-left: 5px;
}

/* 基本样式 */
button {
  padding: 10px 20px;
  margin: 5px;
  border: none;
  border-radius: 4px;
  background: #409eff;
  color: white;
  cursor: pointer;
  transition: background 0.3s;
}

button:hover {
  background: #337ecc;
}

button:disabled {
  background: #ccc;
  cursor: not-allowed;
}

input[type="file"] {
  margin-bottom: 20px;
}

img {
  display: block;
  margin: 10px 0;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

/* 响应式设计 */
@media (max-width: 768px) {
  .emergency-grid,
  .needs-grid,
  .analysis-grid,
  .plan-grid {
    grid-template-columns: 1fr;
  }

  .ai-analyzer-container {
    padding: 10px;
  }

  .results {
    padding: 15px;
  }

  .content-actions {
    flex-direction: column;
  }
}
</style>
