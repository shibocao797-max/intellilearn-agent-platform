<template>
  <div class="app-container home">
    <header class="home-header">
      <div><h1>IntelliLearn</h1><p>Administration</p></div>
      <el-tag type="info">v{{ version }}</el-tag>
    </header>
    <section class="home-section">
      <h2>Workspace</h2>
      <div class="workspace-links">
        <router-link v-for="item in workspaceLinks" :key="item.path" :to="item.path">
          <i :class="item.icon" aria-hidden="true"></i><span>{{ item.label }}</span>
          <i class="el-icon-arrow-right" aria-hidden="true"></i>
        </router-link>
      </div>
    </section>
    <section class="home-section">
      <h2>Platform</h2>
      <dl>
        <dt>Backend</dt><dd>Java 17, Spring Boot, Spring Security, MyBatis</dd>
        <dt>AI orchestration</dt><dd>LangChain4j, LangGraph4j, OpenAI-compatible providers</dd>
        <dt>Infrastructure</dt><dd>MySQL, Redis, local storage or MinIO</dd>
        <dt>Interfaces</dt><dd>Vue 3 student workspace, Vue 2 administration</dd>
      </dl>
    </section>
    <footer class="home-section home-footer">
      <el-link href="https://github.com/shibocao797-max/intellilearn-agent-platform" target="_blank" rel="noopener noreferrer" icon="el-icon-link">Project repository</el-link>
      <el-link href="https://github.com/shibocao797-max/intellilearn-agent-platform/blob/main/README.md" target="_blank" rel="noopener noreferrer" icon="el-icon-document">Documentation</el-link>
      <el-link href="https://gitee.com/y_project/RuoYi-Vue/releases" target="_blank" rel="noopener noreferrer" icon="el-icon-time">Upstream release history</el-link>
    </footer>
  </div>
</template>

<script>
export default {
  name: 'Index',
  data() {
    return {
      version: '3.9.2',
      workspaceLinks: [
        { path: '/edu/chat', label: 'Learning conversations', icon: 'el-icon-chat-dot-round' },
        { path: '/edu/resource', label: 'Learning resources', icon: 'el-icon-folder-opened' },
        { path: '/edu/quiz', label: 'Question bank', icon: 'el-icon-notebook-2' },
        { path: '/edu/profile', label: 'Learner profiles', icon: 'el-icon-user' }
      ]
    }
  }
}
</script>

<style scoped lang="scss">
.home { max-width: 1100px; color: #303133; }
.home-header { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 8px 0 24px; }
h1 { font-size: 28px; margin: 0 0 8px; }
h2 { font-size: 18px; margin: 0 0 20px; }
.home-header p { color: #606266; margin: 0; }
.home-section { padding: 24px 0; border-top: 1px solid #ebeef5; }
.workspace-links { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 32px; }
.workspace-links a { display: flex; align-items: center; gap: 12px; min-height: 56px; border-bottom: 1px solid #ebeef5; color: #303133; }
.workspace-links a:hover { color: #409eff; }
.workspace-links span { flex: 1; min-width: 0; overflow-wrap: anywhere; }
dl { display: grid; grid-template-columns: 150px minmax(0, 1fr); gap: 16px; margin: 0; line-height: 1.6; }
dt { color: #606266; }
dd { margin: 0; overflow-wrap: anywhere; }
.home-footer { display: flex; gap: 24px; flex-wrap: wrap; }
@media (max-width: 600px) {
  .workspace-links { grid-template-columns: minmax(0, 1fr); }
  dl { grid-template-columns: minmax(0, 1fr); gap: 8px; }
  dd { margin-bottom: 12px; }
}
</style>
