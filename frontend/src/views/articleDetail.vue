<template>
  <div class="article-page">
    <div class="article-scroll">
      <button class="back" @click="router.push('/knowledge')">
        <el-icon><ArrowLeft /></el-icon> 返回知识库
      </button>

      <div v-if="loading" class="loading-card">
        <div class="spinner"></div>
        <span>正在打开这篇文章…</span>
      </div>

      <div v-else-if="!article" class="loading-card">
        <el-empty description="文章不存在或已下线" />
      </div>

      <template v-else>
        <header class="art-head">
          <div class="tags">
            <el-tag v-if="categoryName" round effect="light">{{ categoryName }}</el-tag>
            <span v-for="t in tagList" :key="t" class="hash">#{{ t }}</span>
          </div>
          <h1 class="art-title">{{ article.title }}</h1>
          <p v-if="article.summary" class="art-summary">{{ article.summary }}</p>
          <div class="art-meta">
            <span>{{ article.authorName || '心屿' }}</span>
            <span class="sep">·</span>
            <span>{{ formatTime(article.updatedAt || article.createdAt) }}</span>
            <span class="sep">·</span>
            <span>{{ article.readCount || 0 }} 次阅读</span>
          </div>
        </header>

        <div v-if="article.coverImage" class="art-cover">
          <img :src="resolveFile(article.coverImage)" :alt="article.title" />
        </div>

        <article class="art-body" v-html="article.content || '<p>（暂无内容）</p>'"></article>

        <div class="art-foot">
          <div class="foot-tip">
            <el-icon><InfoFilled /></el-icon>
            <span>本文仅供科普参考，不构成诊断或治疗建议。</span>
          </div>
          <el-button type="primary" round plain @click="goChat">
            <el-icon><ChatDotRound /></el-icon>
            想聊聊这件事
          </el-button>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, InfoFilled, ChatDotRound } from '@element-plus/icons-vue'
import { getArticleDetail, categoryTree } from '@/api/admin'
import { resolveFile } from '@/config'
import { formatTime } from '@/utils/markdown'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const article = ref(null)
const loading = ref(true)
const categories = ref([])

const categoryName = computed(() => {
  if (!article.value) return ''
  const id = article.value.category ?? article.value.categoryId
  const found = categories.value.find((c) => String(c.id) === String(id))
  return found?.categoryName || ''
})

const tagList = computed(() => {
  const tags = article.value?.tags
  if (!tags) return []
  return String(tags).split(/[,，]/).map((t) => t.trim()).filter(Boolean).slice(0, 4)
})

const load = async (id) => {
  loading.value = true
  article.value = null
  try {
    article.value = await getArticleDetail(id)
  } catch {
    article.value = null
  } finally {
    loading.value = false
  }
}

const goChat = () => {
  if (!auth.isLoggedIn) {
    ElMessage.warning('登录后就可以开始聊啦')
    router.push({ path: '/auth/login', query: { redirect: '/consultation' } })
    return
  }
  router.push('/consultation')
}

onMounted(async () => {
  try {
    categories.value = (await categoryTree()) || []
  } catch {
    categories.value = []
  }
  await load(route.params.id)
})

watch(
  () => route.params.id,
  (id) => {
    if (id) load(id)
  }
)
</script>

<style scoped>
.article-page {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  background: var(--bg-page);
}

.article-scroll {
  max-width: 780px;
  margin: 0 auto;
  padding: 26px 24px 56px;
}

.back {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  background: transparent;
  color: var(--text-secondary);
  font-size: 13px;
  font-family: inherit;
  cursor: pointer;
  padding: 6px 10px 6px 0;
  margin-bottom: 14px;
  transition: color 0.18s;
}

.back:hover {
  color: var(--brand-600);
}

.loading-card {
  background: #fff;
  border-radius: var(--radius-lg);
  border: 1px solid var(--border-color);
  padding: 60px 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  color: var(--text-placeholder);
  font-size: 13px;
}

.spinner {
  width: 16px;
  height: 16px;
  border: 2px solid #e6e9f4;
  border-top-color: var(--brand-500);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.art-head {
  background: #fff;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-lg) var(--radius-lg) 0 0;
  padding: 30px 32px 24px;
  border-bottom: none;
}

.tags {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}

.hash {
  font-size: 12px;
  color: var(--text-placeholder);
}

.art-title {
  font-size: 27px;
  font-weight: 780;
  line-height: 1.45;
  letter-spacing: -0.3px;
  color: var(--text-primary);
  margin-bottom: 12px;
}

.art-summary {
  font-size: 13.5px;
  line-height: 1.8;
  color: var(--text-secondary);
  padding-left: 12px;
  border-left: 3px solid var(--brand-200);
  margin-bottom: 16px;
}

.art-meta {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12px;
  color: var(--text-placeholder);
}

.sep {
  opacity: 0.5;
}

.art-cover {
  max-height: 320px;
  overflow: hidden;
  border-left: 1px solid var(--border-color);
  border-right: 1px solid var(--border-color);
}

.art-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.art-body {
  background: #fff;
  border: 1px solid var(--border-color);
  border-top: none;
  border-radius: 0 0 var(--radius-lg) var(--radius-lg);
  padding: 28px 32px 34px;
  font-size: 15px;
  line-height: 1.95;
  color: #33384a;
  word-break: break-word;
}

.art-body :deep(h1),
.art-body :deep(h2),
.art-body :deep(h3) {
  font-size: 18px;
  font-weight: 700;
  margin: 26px 0 12px;
  color: var(--text-primary);
  padding-left: 11px;
  border-left: 4px solid var(--brand-400);
  line-height: 1.5;
}

.art-body :deep(p) {
  margin: 0 0 14px;
}

.art-body :deep(img) {
  max-width: 100%;
  border-radius: 10px;
  margin: 10px 0;
}

.art-body :deep(blockquote) {
  margin: 16px 0;
  padding: 12px 16px;
  background: #f8f9fe;
  border-left: 3px solid var(--brand-300);
  border-radius: 0 8px 8px 0;
  color: var(--text-regular);
  font-size: 14px;
}

.art-body :deep(ul),
.art-body :deep(ol) {
  padding-left: 22px;
  margin: 0 0 14px;
}

.art-body :deep(li) {
  margin-bottom: 6px;
}

.art-body :deep(a) {
  color: var(--brand-600);
}

.art-body :deep(pre) {
  background: #2b3050;
  color: #e8eaf5;
  padding: 14px;
  border-radius: 10px;
  overflow-x: auto;
  font-size: 13px;
}

.art-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 18px;
  padding: 16px 20px;
  background: #fff;
  border: 1px dashed var(--border-color);
  border-radius: var(--radius-lg);
  flex-wrap: wrap;
}

.foot-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-placeholder);
}

@media (max-width: 720px) {
  .article-scroll {
    padding: 16px 14px 40px;
  }
  .art-head,
  .art-body {
    padding-left: 18px;
    padding-right: 18px;
  }
  .art-title {
    font-size: 22px;
  }
}
</style>
