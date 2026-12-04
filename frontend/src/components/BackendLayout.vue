<template>
  <div class="backend-layout">
    <Sidebar />
    <div class="backend-main">
      <Navbar />
      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import Sidebar from './Sidebar.vue'
import Navbar from './Navbar.vue'
</script>

<style lang="scss" scoped>
.backend-layout {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: #f6f7fb;
}

.backend-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.content {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 20px;
}
</style>
