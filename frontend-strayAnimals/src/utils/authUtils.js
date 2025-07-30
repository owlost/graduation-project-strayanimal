// authUtils.js - 认证相关工具函数
import { ElMessage } from 'element-plus';

/**
 * 检查用户是否已登录
 * @returns {boolean} 是否已登录
 */
export const isLoggedIn = () => {
  const token = localStorage.getItem('token');
  return !!token;
};

/**
 * 需要登录时显示提示并跳转
 * @param {Object} router - Vue Router实例
 * @param {string} currentPath - 当前页面路径，用于登录后跳回
 * @param {string} message - 提示消息
 */
export const requireLogin = (router, currentPath, message = '此操作需要登录') => {
  if (isLoggedIn()) {
    return true;
  }

  ElMessage.warning(message);
  router.push({
    path: '/login',
    query: { redirect: currentPath }
  });
  return false;
};

/**
 * 获取当前用户的基本信息（如果已登录）
 * @returns {Object|null} 用户信息或null
 */
export const getCurrentUser = () => {
  const token = localStorage.getItem('token');
  if (!token) return null;

  try {
    // 这里可以解析JWT token获取用户信息
    // 或者从localStorage获取缓存的用户信息
    const userInfo = localStorage.getItem('userInfo');
    return userInfo ? JSON.parse(userInfo) : null;
  } catch (error) {
    console.error('获取用户信息失败:', error);
    return null;
  }
};

/**
 * 清除用户登录信息
 */
export const logout = () => {
  localStorage.removeItem('token');
  localStorage.removeItem('userInfo');
};
