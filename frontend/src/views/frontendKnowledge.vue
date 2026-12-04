<template>
  <div class="knowledge">
    <div class="knowledge-scroll">
      <!-- 头部 -->
      <div class="k-head">
        <div>
          <h1>心理知识库</h1>
          <p>把说不清的感受，变成看得懂的知识</p>
        </div>
        <el-input v-model="keyword" placeholder="搜索文章标题…" clearable class="search" :prefix-icon="Search"
          @keyup.enter="reload" @clear="reload" />
      </div>

      <!-- 分类 -->
      <div class="cats">
        <button class="cat" :class="{ active: activeCategory === '' }" @click="selectCategory('')">全部</button>
        <button v-for="c in categories" :key="c.id" class="cat" :class="{ active: activeCategory === c.id }"
          @click="selectCategory(c.id)">
          {{ c.categoryName }}
        </button>
      </div>

      <!-- 列表 -->
      <div v-if="loading" class="grid">
        <div v-for="i in 6" :key="i" class="skeleton-card">
          <div class="sk-line"></div>
          <div class="sk-line short"></div>
        </div>
      </div>

      <el-empty v-else-if="list.length === 0" description="还没有相关文章，换个分类看看？" />

      <div v-else class="grid">
        <article v-for="a in list" :key="a.id" class="article-card" @click="openDetail(a)">
          <div class="body">
            <el-tag v-if="categoryMap[a.category]" size="small" effect="light" round class="cat-tag">
              {{ categoryMap[a.category] }}
            </el-tag>
            <h3 class="title">{{ a.title }}</h3>
            <p class="summary">{{ a.summary || '点开看看这篇内容吧' }}</p>
            <div class="meta">
              <span>{{ a.authorName || '心屿' }}</span>
              <span class="sep">·</span>
              <span>{{ formatTime(a.updatedAt) }}</span>
              <span class="read">
                <el-icon><View /></el-icon> {{ a.readCount || 0 }}
              </span>
            </div>
          </div>
        </article>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search, View } from '@element-plus/icons-vue'
import { categoryTree, articlePage } from '@/api/admin'
import { resolveFile } from '@/config'
import { formatTime } from '@/utils/markdown'

const router = useRouter()

const categories = ref([])
const categoryMap = ref({})
const activeCategory = ref('')
const keyword = ref('')
const list = ref([])
const loading = ref(false)

const loadCategories = async () => {
  try {
    const data = (await categoryTree()) || []
    categories.value = data
    categoryMap.value = data.reduce((acc, c) => ({ ...acc, [c.id]: c.categoryName }), {})
  } catch {
    categories.value = []
  }
}

const loadArticles = async () => {
  loading.value = true
  try {
    const params = { currentPage: 1, size: 50, status: 1 }
    if (activeCategory.value !== '') params.category = activeCategory.value
    if (keyword.value.trim()) params.title = keyword.value.trim()
    const res = await articlePage(params)
    list.value = res?.records || []
  } catch {
    list.value = []
  } finally {
    loading.value = false
  }
}

const reload = () => loadArticles()

const selectCategory = (id) => {
  activeCategory.value = id
  loadArticles()
}

const openDetail = (a) => {
  router.push(`/knowledge/${a.id}`)
}

onMounted(async () => {
  await loadCategories()
  await loadArticles()
})
</script>

<style scoped>
.knowledge {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  background: var(--bg-page);
}

.knowledge-scroll {
  max-width: 1140px;
  margin: 0 auto;
  padding: 30px 24px 48px;
}

.k-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
  flex-wrap: wrap;
}

.k-head h1 {
  font-size: 26px;
  font-weight: 780;
  letter-spacing: -0.3px;
  margin-bottom: 6px;
}

.k-head p {
  font-size: 13.5px;
  color: var(--text-secondary);
}

.search {
  width: 260px;
}

.search :deep(.el-input__wrapper) {
  border-radius: 99px;
  padding: 2px 14px;
  box-shadow: 0 0 0 1px var(--border-color) inset;
}

.cats {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 22px;
}

.cat {
  padding: 7px 16px;
  border-radius: 99px;
  border: 1px solid var(--border-color);
  background: #fff;
  color: var(--text-regular);
  font-size: 13px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.18s;
}

.cat:hover {
  border-color: var(--brand-300);
  color: var(--brand-600);
}

.cat.active {
  border-color: transparent;
  background: var(--brand-gradient);
  color: #fff;
  box-shadow: 0 6px 16px rgba(125, 179, 143, 0.28);
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 18px;
}

.article-card {
  background: #fff;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-lg);
  overflow: hidden;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  transition: transform 0.22s, box-shadow 0.22s, border-color 0.22s;
}

.article-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-md);
  border-color: #e4e8f9;
}

.body {
  padding: 18px 18px;
  display: flex;
  flex-direction: column;
  flex: 1;
}

.cat-tag {
  align-self: flex-start;
  margin-bottom: 9px;
}

.title {
  font-size: 15.5px;
  font-weight: 700;
  color: var(--text-primary);
  line-height: 1.5;
  margin-bottom: 8px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.summary {
  font-size: 12.5px;
  line-height: 1.75;
  color: var(--text-secondary);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  flex: 1;
  margin-bottom: 14px;
}

.meta {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11.5px;
  color: var(--text-placeholder);
}

.sep {
  opacity: 0.6;
}

.read {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 3px;
}

/* 骨架 */
.skeleton-card {
  background: #fff;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-lg);
  padding: 0 0 18px;
  overflow: hidden;
}

.sk-line {
  height: 12px;
  border-radius: 6px;
  margin: 14px 18px 0;
  background: linear-gradient(90deg, #e8efe9 25%, #f4f7f4 37%, #e8efe9 63%);
  background-size: 400% 100%;
  animation: shimmer 1.4s infinite;
}

.sk-line.short {
  width: 60%;
  margin-top: 9px;
}

@keyframes shimmer {
  0% { background-position: 100% 50%; }
  100% { background-position: 0 50%; }
}

@media (max-width: 720px) {
  .knowledge-scroll {
    padding: 20px 14px 40px;
  }
  .grid {
    grid-template-columns: 1fr;
  }
  .search {
    width: 100%;
  }
}
</style>
