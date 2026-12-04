<template>
  <div class="frontend-layout">
    <header class="navbar">
      <div class="navbar-inner">
        <!-- 品牌 -->
        <router-link to="/" class="brand">
          <div class="brand-logo">
            <img :src="brandLogo" alt="心屿" />
          </div>
          <div class="brand-text">
            <span class="brand-name">心屿</span>
            
          </div>
        </router-link>

        <!-- 主导航 -->
        <nav class="nav">
          <router-link v-for="item in navItems" :key="item.path" :to="item.path" class="nav-item"
            :class="{ active: isActive(item.path) }">
            <el-icon v-if="item.icon" class="nav-icon">
              <component :is="item.icon" />
            </el-icon>
            {{ item.label }}
          </router-link>
        </nav>

        <!-- 右侧操作：管理员没有任何前台功能（登录后直接进后台），不渲染用户菜单 -->
        <div class="actions">
          <template v-if="auth.isLoggedIn && !auth.isAdmin">
            <el-dropdown trigger="click" @command="handleCommand">
              <div class="user-chip">
                <div class="avatar">
                  <img :src="auth.avatarUrl" :alt="auth.displayName" />
                </div>
                <span class="user-name">{{ auth.displayName }}</span>
                <el-icon class="chevron"><ArrowDown /></el-icon>
              </div>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile" :icon="User">个人中心</el-dropdown-item>
                  <el-dropdown-item command="logout" :icon="SwitchButton" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else-if="!auth.isLoggedIn">
            <el-button text class="login-btn" @click="router.push('/auth/login')">登录</el-button>
            <el-button type="primary" round class="register-btn" @click="router.push('/auth/register')">
              免费开始
            </el-button>
          </template>
        </div>
      </div>
    </header>

    <main class="main-content">
      <router-view v-slot="{ Component }">
        <transition name="fade-slide" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { ArrowDown, User, SwitchButton } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { logout as logoutApi } from '@/api/admin'

// 品牌图标
const brandLogo = new URL('@/assets/img/logo-xinyu-core.jpg', import.meta.url).href

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const navItems = computed(() => [
  { path: '/', label: '首页' },
  { path: '/consultation', label: '心理咨询', icon: 'ChatDotRound' },
  { path: '/emotion-diary', label: '情绪日记', icon: 'Sunny' },
  { path: '/knowledge', label: '知识库' }
])

const isActive = (path) => (path === '/' ? route.path === '/' : route.path.startsWith(path))

const handleCommand = async (command) => {
  if (command === 'profile') return router.push('/profile')
  if (command === 'admin') return router.push('/back/dashboard')
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
        confirmButtonText: '退出',
        cancelButtonText: '再想想',
        type: 'warning'
      })
    } catch {
      return
    }
    try {
      await logoutApi()
    } catch {
      // 后端无状态，接口失败也不影响本地清理
    }
    auth.clear()
    router.push('/')
  }
}
</script>

<style scoped>
.frontend-layout {
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;
  background: var(--bg-page);
}

/* ---------- 导航栏 ---------- */
.navbar {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: saturate(180%) blur(14px);
  -webkit-backdrop-filter: saturate(180%) blur(14px);
  border-bottom: 1px solid var(--border-light);
  flex-shrink: 0;
}

.navbar-inner {
  max-width: 1200px;
  margin: 0 auto;
  height: 66px;
  padding: 0 28px;
  display: flex;
  align-items: center;
  gap: 28px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  flex-shrink: 0;
}

.brand-logo {
  width: 36px;
  height: 36px;
  border-radius: 11px;
  overflow: hidden;
  background: #fff;
  border: 1px solid var(--border-light);
  box-shadow: 0 6px 16px rgba(125, 179, 143, 0.32);
  flex-shrink: 0;
}

.brand-logo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.brand-name {
  font-size: 17px;
  font-weight: 800;
  letter-spacing: 2px;
  color: var(--text-primary);
}

.brand-sub {
  font-size: 11px;
  color: var(--text-placeholder);
  letter-spacing: 0.5px;
}

.nav {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-left: 12px;
}

.nav-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 15px;
  border-radius: 99px;
  font-size: 14px;
  font-weight: 500;
  color: var(--text-regular);
  text-decoration: none;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.nav-item:hover {
  color: var(--brand-600);
  background: var(--brand-50);
}

.nav-item.active {
  color: var(--brand-600);
  background: var(--brand-100);
  font-weight: 600;
}

.nav-icon {
  font-size: 15px;
}

.actions {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 6px;
}

.login-btn {
  color: var(--text-regular);
  font-size: 14px;
}

.register-btn {
  padding: 9px 20px;
  font-weight: 600;
  box-shadow: var(--shadow-brand);
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 5px 12px 5px 5px;
  border-radius: 99px;
  border: 1px solid var(--border-color);
  background: #fff;
  cursor: pointer;
  transition: all 0.2s;
  outline: none;
}

.user-chip:hover {
  border-color: var(--brand-300);
  box-shadow: var(--shadow-sm);
}

.avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: var(--brand-gradient);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  flex-shrink: 0;
}

.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.user-name {
  font-size: 13.5px;
  font-weight: 500;
  color: var(--text-primary);
  max-width: 110px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chevron {
  font-size: 12px;
  color: var(--text-placeholder);
}

/* ---------- 内容区 ---------- */
.main-content {
  flex: 1;
  min-height: 0;
  display: flex;
  overflow: hidden;
}

.main-content > * {
  flex: 1;
  min-height: 0;
}

@media (max-width: 860px) {
  .brand-sub,
  .user-name {
    display: none;
  }
  .navbar-inner {
    padding: 0 16px;
    gap: 12px;
  }
  .nav-item {
    padding: 7px 10px;
    font-size: 13px;
  }
}
</style>
