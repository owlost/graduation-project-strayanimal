<!-- LoginPrompt.vue - 登录提示对话框组件 -->
<template>
  <el-dialog
    v-model="visible"
    title="plz login"
    width="90%"
    :before-close="handleClose"
    center
  >
    <div style="text-align: center; padding: 16px 0;">
      <el-icon size="60" color="#409EFF">
        <User />
      </el-icon>
      <h3 style="margin: 16px 0 8px;">plz login</h3>
      <p>{{ message }}</p>
    </div>
    
    <template #footer>
      <div style="text-align: center;">
        <el-button @click="handleClose">cancel</el-button>
        <el-button type="primary" @click="handleLogin">go login</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { User } from '@element-plus/icons-vue';

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  message: {
    type: String,
    default: 'plz login to join activity'
  }
});

const emit = defineEmits(['update:modelValue', 'close']);

const router = useRouter();
const route = useRoute();
const visible = ref(props.modelValue);

// 监听外部传入的 modelValue 变化
watch(() => props.modelValue, (newValue) => {
  visible.value = newValue;
});

// 监听内部 visible 变化，同步到外部
watch(visible, (newValue) => {
  emit('update:modelValue', newValue);
});

const handleClose = () => {
  visible.value = false;
  emit('close');
};

const handleLogin = () => {
  handleClose();
  // 跳转到登录页，并保存当前页面路径用于登录后跳回
  router.push({
    path: '/login',
    query: { redirect: route.fullPath }
  });
};
</script>

<style scoped>
</style>
