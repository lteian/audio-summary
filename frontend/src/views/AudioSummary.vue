<template>
  <div class="audio-summary-container">
    <!-- 顶部标题 -->
    <div class="header">
      <h2>🎙️ 智慧录音转写总结系统</h2>
    </div>

    <div class="main-content">
      <!-- 左侧：任务列表 -->
      <div class="left-panel">
        <el-card class="list-card">
          <template #header>
            <div class="card-header">
              <span>📋 录音任务列表</span>
              <el-button type="primary" size="small" @click="loadTasks">
                🔄 刷新
              </el-button>
            </div>
          </template>
          
          <div class="task-list">
            <div 
              v-for="task in tasks" 
              :key="task.id"
              class="task-item"
              :class="{ active: currentTask?.id === task.id }"
              @click="selectTask(task)"
            >
              <div class="task-name">{{ task.fileName }}</div>
              <div class="task-status">
                <el-tag :type="getStatusType(task.status)" size="small">
                  {{ getStatusText(task.status) }}
                </el-tag>
                <span class="task-time">{{ formatTime(task.createTime) }}</span>
              </div>
            </div>
            
            <el-empty v-if="tasks.length === 0" description="暂无任务" />
          </div>
        </el-card>
      </div>

      <!-- 右侧：详情 -->
      <div class="right-panel">
        <el-card v-if="currentTask" class="detail-card">
          <template #header>
            <div class="card-header">
              <span>📄 {{ currentTask.fileName }}</span>
              <div class="header-actions">
                <el-button 
                  v-if="currentTask.status === 0" 
                  type="warning" 
                  size="small"
                  @click="transcribeTask"
                >
                  🎙️ 立即转写
                </el-button>
                <el-button 
                  v-if="currentTask.status === 2 && !currentTask.aiSummary" 
                  type="success" 
                  size="small"
                  @click="summarizeTask"
                >
                  🤖 生成总结
                </el-button>
              </div>
            </div>
          </template>

          <div class="detail-content">
            <!-- 音频播放器 -->
            <div class="audio-player-section">
              <h4>🔊 音频播放</h4>
              <audio 
                v-if="audioUrl" 
                :src="audioUrl" 
                controls 
                class="audio-player"
              ></audio>
              <el-empty v-else description="无法加载音频" :image-size="60" />
            </div>

            <!-- 转写内容 -->
            <div class="transcription-section">
              <h4>📝 转写内容</h4>
              <div v-if="currentTask.mdContent" class="markdown-content">
                <v-md-editor 
                  v-model="currentTask.mdContent" 
                  mode="preview"
                  :autosave="{ enabled: false }"
                ></v-md-editor>
              </div>
              <el-empty v-else-if="currentTask.status === 2" description="转写内容为空" :image-size="60" />
              <el-empty v-else description="等待转写完成..." :image-size="60" />
            </div>

            <!-- AI 总结 -->
            <div class="summary-section">
              <h4>🤖 AI 智能总结</h4>
              <div v-if="currentTask.aiSummary" class="markdown-content">
                <v-md-editor 
                  v-model="currentTask.aiSummary" 
                  mode="preview"
                  :autosave="{ enabled: false }"
                ></v-md-editor>
              </div>
              <el-empty v-else description="等待AI生成总结..." :image-size="60" />
            </div>
          </div>
        </el-card>

        <el-empty v-else description="请选择一个任务" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import VMdEditor from '@kangc/v-md-editor'
import '@kangc/v-md-editor/lib/plugins/base-editor/style.css'
import githubTheme from '@kangc/v-md-editor/lib/theme/github'
import '@kangc/v-md-editor/lib/theme/style/github.css'

// 使用 GitHub 主题
VMdEditor.use(githubTheme)

const tasks = ref([])
const currentTask = ref(null)
const loading = ref(false)

// 格式化时间
const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  return date.toLocaleString('zh-CN')
}

// 获取状态类型
const getStatusType = (status) => {
  const types = {
    0: 'info',     // 待处理
    1: 'warning', // 转写中
    2: 'success', // 已完成
    3: 'danger'   // 失败
  }
  return types[status] || 'info'
}

// 获取状态文本
const getStatusText = (status) => {
  const texts = {
    0: '待处理',
    1: '转写中',
    2: '已完成',
    3: '失败'
  }
  return texts[status] || '未知'
}

// 音频URL
const audioUrl = computed(() => {
  if (!currentTask.value?.fileName) return ''
  return `/api/audio/${encodeURIComponent(currentTask.value.fileName)}`
})

// 加载任务列表
const loadTasks = async () => {
  loading.value = true
  try {
    const res = await fetch('/api/tasks')
    tasks.value = await res.json()
  } catch (e) {
    ElMessage.error('加载任务失败')
  } finally {
    loading.value = false
  }
}

// 选择任务
const selectTask = (task) => {
  currentTask.value = task
}

// 触发转写
const transcribeTask = async () => {
  try {
    const res = await fetch(`/api/tasks/${currentTask.value.id}/transcribe`, {
      method: 'POST'
    })
    if (res.ok) {
      ElMessage.success('已提交转写任务')
      loadTasks()
    }
  } catch (e) {
    ElMessage.error('提交失败')
  }
}

// 触发总结
const summarizeTask = async () => {
  try {
    const res = await fetch(`/api/tasks/${currentTask.value.id}/summarize`, {
      method: 'POST'
    })
    if (res.ok) {
      ElMessage.success('已提交总结任务')
      loadTasks()
    }
  } catch (e) {
    ElMessage.error('提交失败')
  }
}

// 定时刷新
let refreshTimer = null
onMounted(() => {
  loadTasks()
  refreshTimer = setInterval(loadTasks, 5000)
})
</script>

<style scoped>
.audio-summary-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
}

.header {
  padding: 16px 24px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
}

.header h2 {
  margin: 0;
  color: #303133;
}

.main-content {
  flex: 1;
  display: flex;
  padding: 16px;
  gap: 16px;
  overflow: hidden;
}

.left-panel {
  width: 320px;
  flex-shrink: 0;
}

.right-panel {
  flex: 1;
  overflow: hidden;
}

.list-card, .detail-card {
  height: 100%;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.task-list {
  max-height: calc(100vh - 180px);
  overflow-y: auto;
}

.task-item {
  padding: 12px;
  border-bottom: 1px solid #ebeef5;
  cursor: pointer;
  transition: background 0.2s;
}

.task-item:hover {
  background: #f5f7fa;
}

.task-item.active {
  background: #ecf5ff;
  border-left: 3px solid #409eff;
}

.task-name {
  font-weight: 500;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.task-status {
  display: flex;
  align-items: center;
  gap: 8px;
}

.task-time {
  font-size: 12px;
  color: #909399;
}

.detail-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
  max-height: calc(100vh - 220px);
  overflow-y: auto;
}

.audio-player-section h4,
.transcription-section h4,
.summary-section h4 {
  margin: 0 0 12px 0;
  color: #606266;
}

.audio-player {
  width: 100%;
}

.markdown-content {
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 12px;
  background: #fff;
  max-height: 300px;
  overflow-y: auto;
}

.header-actions {
  display: flex;
  gap: 8px;
}
</style>
