<template>
    <div class="auth-layout">
        <div class="auth-wrap">
            <div class="auth-card">
                <div class="brand">
                    <img class="brand-logo" :src="brandLogo" alt="心屿" />
                    <span class="brand-name">心屿</span>
                </div>
                <router-view></router-view>
            </div>
            <p class="copyright">© 2026 心屿 · 心理健康 AI 助手</p>
        </div>
    </div>
</template>

<script setup>
const brandLogo = new URL('@/assets/img/logo-xinyu-core.jpg', import.meta.url).href
</script>

<style scoped>
.auth-layout {
  /* 固定视口高度 + 内部滚动：内容不超屏时垂直居中，超屏时可整体滚动（不会裁切） */
  height: 100dvh;
  width: 100%;
  display: flex;
  overflow-y: auto;
  background:
    radial-gradient(1200px 600px at 80% -10%, rgba(125, 179, 143, 0.14), transparent 60%),
    radial-gradient(900px 500px at 0% 100%, rgba(91, 154, 114, 0.1), transparent 55%),
    var(--bg-page);
}

.auth-wrap {
  /* margin:auto：空间足够时居中，不够时贴边并允许滚动，两不误 */
  margin: auto;
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 100%;
  padding: 32px 20px;
}

.auth-card {
  width: 100%;
  max-width: 420px;
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 24px;
  box-shadow: var(--shadow-md);
  padding: 40px 38px 34px;
}

.brand {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  margin-bottom: 28px;
}

.brand-logo {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  overflow: hidden;
  box-shadow: var(--shadow-sm);
}

.brand-logo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.brand-name {
  font-size: 19px;
  font-weight: 800;
  letter-spacing: 2px;
  color: var(--text-primary);
}

.copyright {
  margin: 20px 0 0;
  font-size: 11.5px;
  color: var(--text-placeholder);
  letter-spacing: 0.4px;
}
</style>
