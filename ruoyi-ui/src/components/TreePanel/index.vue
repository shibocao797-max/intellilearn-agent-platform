<template>
  <div class="tree-sidebar" :class="{ collapsed: collapsed, resizing: isResizing, 'no-initial-transition': isLoadingFromStorage}" :style="{ width: sidebarWidth + 'px' }">
    <!-- Right drag bar -->
    <div v-if="!collapsed" class="resize-handle" @mousedown="startResize" @touchstart="startResize" :class="{ active: isResizing }" />
    <div class="tree-header">
      <span class="tree-title" v-show="!collapsed">
        <i :class="titleIconClass"></i> {{ title }}
      </span>
      <div class="tree-actions" v-show="!collapsed">
        <el-tooltip :content="isExpandedAll ? $t('Collapse all') : $t('Expand all')" placement="right">
          <i class="tree-action-icon" :class="isExpandedAll ? 'el-icon-arrow-down' : 'el-icon-arrow-up'" @click="toggleExpandAll" />
        </el-tooltip>
        <el-tooltip :content="$t('Refresh')" placement="right">
          <i class="tree-action-icon el-icon-refresh" @click="handleRefresh" />
        </el-tooltip>
        <slot name="actions"></slot>
      </div>
    </div>
    
    <!-- Sidebar expansion/Collapse button -->
    <div class="collapse-button-container">
      <el-tooltip :content="collapsed ? $t('Expand') : $t('Close')" placement="right">
        <i class="collapse-button" :class="collapsed ? 'el-icon-d-arrow-right' : 'el-icon-d-arrow-left'" @click="toggleCollapsed" />
      </el-tooltip>
    </div>

    <div class="tree-search" v-show="!collapsed" v-if="showSearch">
      <el-input v-model="searchKeyword" :placeholder="searchPlaceholder" clearable size="small" prefix-icon="el-icon-search" @input="onSearch" />
    </div>

    <div class="tree-wrap" v-show="!collapsed">
      <el-tree 
        ref="treeRef" 
        :data="treeData" 
        :props="treeProps" 
        :expand-on-click-node="expandOnClickNode"
        :filter-node-method="filterNodeMethod"
        :default-expand-all="defaultExpandAll"
        :default-expanded-keys="defaultExpandedKeys"
        :node-key="nodeKey"
        :check-strictly="checkStrictly"
        :show-checkbox="showCheckbox"
        @node-click="onNodeClick"
        @check="onCheck"
        @node-expand="onNodeExpand"
        @node-collapse="onNodeCollapse"
      >
        <span class="tree-node" slot-scope="{ node, data }">
          <slot name="node" :node="node" :data="data">
            <i :class="data.children && data.children.length ? 'el-icon-folder' : 'el-icon-document'" class="node-icon" />
            <span class="node-label" :title="node.label">{{ node.label }}</span>
          </slot>
        </span>
      </el-tree>
    </div>
  </div>
</template>

<script>
import { t } from '@/locales'

export default {
  name: "TreeSidebar",
  props: {
    // Tree data
    treeData: {
      type: Array,
      default: () => []
    },
    // Title
    title: {
      type: String,
      default: t('Tree structure')
    },
    // Title icon class name
    titleIconClass: {
      type: String,
      default: 'el-icon-office-building'
    },
    // Whether to display the search box
    showSearch: {
      type: Boolean,
      default: true
    },
    // Search box placeholder
    searchPlaceholder: {
      type: String,
      default: t('Please enter a name')
    },
    // Whether to collapse the sidebar by default
    defaultCollapsed: {
      type: Boolean,
      default: false
    },
    // Tree configuration items
    treeProps: {
      type: Object,
      default: () => ({
        children: "children",
        label: "label"
      })
    },
    // Node unique identification field
    nodeKey: {
      type: String,
      default: 'id'
    },
    // Whether to expand or collapse when clicking on the node
    expandOnClickNode: {
      type: Boolean,
      default: false
    },
    // Whether to display the check box
    showCheckbox: {
      type: Boolean,
      default: false
    },
    // Whether it is strictly followed that father and son are not related to each other
    checkStrictly: {
      type: Boolean,
      default: false
    },
    // Whether to expand all nodes by default
    defaultExpandAll: {
      type: Boolean,
      default: false
    },
    // Default expanded node key Array
    defaultExpandedKeys: {
      type: Array,
      default: () => []
    },
    // Default width
    defaultWidth: {
      type: Number,
      default: 220
    },
    // The width when collapsed
    collapsedWidth: {
      type: Number,
      default: 20
    },
    // minimum width
    minWidth: {
      type: Number,
      default: 180
    },
    // Maximum width
    maxWidth: {
      type: Number,
      default: 400
    },
    // The width of local storage key
    storageKey: {
      type: String,
      default: 'tree-sidebar-width'
    },
    // Whether to enable local storage width
    enableStorage: {
      type: Boolean,
      default: true
    },
    // Custom filtering method
    filterMethod: {
      type: Function,
      default: null
    }
  },
  data() {
    return {
      searchKeyword: "",
      collapsed: this.defaultCollapsed,
      sidebarWidth: this.defaultCollapsed ? this.collapsedWidth : this.defaultWidth,
      isResizing: false,
      startX: 0,
      startWidth: 0,
      saveWidthTimer: null,
      rafId: null,
      isLoadingFromStorage: false,
      expandedAll: this.defaultExpandAll
    };
  },
  computed: {
    // Calculate whether all current expansions are
    isExpandedAll: {
      get() {
        return this.expandedAll;
      },
      set(val) {
        this.expandedAll = val;
      }
    }
  },
  watch: {
    collapsed(newVal, oldVal) {
      if (newVal !== oldVal) {
        this.handleCollapseChange(newVal);
        this.$emit("collapsed-change", newVal);
      }
    },
    // Monitor internal expansion status changes，triggers the expansion of the actual tree/Close
    expandedAll(newVal) {
      this.$nextTick(() => {
        if (newVal) {
          this.expandAllNodes();
        } else {
          this.collapseAllNodes();
        }
      });
      this.$emit("expanded-all-change", newVal);
    },
    // Monitor search keywords
    searchKeyword(val) {
      if (this.$refs.treeRef) {
        this.$refs.treeRef.filter(val);
        this.$emit("search", val);
      }
    }
  },
  mounted() {
    this.isLoadingFromStorage = true
    if (!this.collapsed && this.enableStorage) {
      const savedWidth = this.getSavedWidth();
      if (savedWidth !== null) {
        this.sidebarWidth = savedWidth;
      }
    }
    this.$nextTick(() => {
      this.isLoadingFromStorage = false
    })
    if (this.expandedAll) {
      this.$nextTick(() => {
        this.expandAllNodes();
      });
    }
  },
  beforeDestroy() {
    this.cleanup();
  },
  methods: {
    // Node filtering method
    filterNodeMethod(value, data) {
      if (this.filterMethod) {
        return this.filterMethod(value, data);
      }
      if (!value) return true;
      return data.label && data.label.indexOf(value) !== -1;
    },
    // Clean up timers and animation frames
    cleanup() {
      if (this.rafId) {
        cancelAnimationFrame(this.rafId);
        this.rafId = null;
      }
      if (this.saveWidthTimer) {
        clearTimeout(this.saveWidthTimer);
        this.saveWidthTimer = null;
      }
    },
    // ProcessCollapse/Expand status changes
    handleCollapseChange(isCollapsed) {
      if (isCollapsed) {
        this.saveWidthToStorage();
        this.sidebarWidth = this.collapsedWidth;
      } else {
        const savedWidth = this.getSavedWidth();
        this.sidebarWidth = savedWidth !== null ? savedWidth : this.defaultWidth;
      }
    },
    // Get the saved width
    getSavedWidth() {
      if (!this.enableStorage) {
        return null;
      }
      try {
        const savedWidth = localStorage.getItem(this.storageKey);
        if (savedWidth) {
          const width = parseInt(savedWidth, 10);
          if (!isNaN(width) && width >= this.minWidth && width <= this.maxWidth) {
            return width;
          }
        }
      } catch (error) {
        console.warn(`Failed to load sidebar width from storage with key ${this.storageKey}:`, error);
      }
      return null;
    },
    // Save width to local storage
    saveWidthToStorage() {
      if (this.collapsed || !this.enableStorage) return;
      try {
        localStorage.setItem(this.storageKey, this.sidebarWidth.toString());
      } catch (error) {
        console.warn(`Failed to save sidebar width to storage with key ${this.storageKey}:`, error);
      }
    },
    // Toggle sidebar to collapse/Expanded state
    toggleCollapsed() {
      this.collapsed = !this.collapsed;
    },
    // Toggle expansion/Collapse all nodes
    toggleExpandAll() {
      this.isExpandedAll = !this.isExpandedAll;
    },
    // Expand all nodes
    expandAllNodes() {
      if (!this.$refs.treeRef) return;
      const allNodes = this.getAllNodes(this.$refs.treeRef.root);
      allNodes.forEach(node => {
        if (node.expanded !== undefined && !node.expanded) {
          node.expanded = true;
        }
      });
    },
    // Get all nodes
    getAllNodes(rootNode) {
      const nodes = [];
      const traverse = (node) => {
        if (!node) return;
        nodes.push(node);
        if (node.childNodes && node.childNodes.length) {
          node.childNodes.forEach(child => traverse(child));
        }
      };
      traverse(rootNode);
      return nodes;
    },
    // Collapse all nodes
    collapseAllNodes() {
      if (!this.$refs.treeRef) return;
      const allNodes = this.getAllNodes(this.$refs.treeRef.root);
      allNodes.forEach(node => {
        if (node.expanded !== undefined && node.expanded) {
          node.expanded = false;
        }
      });
    },
    // Handle refresh operations
    handleRefresh() {
      this.$emit("refresh");
    },
    // Node click event
    onNodeClick(data, node, e) {
      this.$emit("node-click", data, node, e);
    },
    // Checkbox selected event
    onCheck(data, checkedInfo) {
      this.$emit("check", data, checkedInfo);
    },
    // Node expansion event
    onNodeExpand(data, node, e) {
      this.$emit("node-expand", data, node, e);
    },
    // Node collapse event
    onNodeCollapse(data, node, e) {
      this.$emit("node-collapse", data, node, e);
    },
    // Search processing
    onSearch() {
      // The search logic is already in watch Processed in
    },
    // Set the currently selected node
    setCurrentKey(key) {
      if (this.$refs.treeRef) {
        this.$refs.treeRef.setCurrentKey(key);
      }
    },
    // Get the currently selected node
    getCurrentNode() {
      if (this.$refs.treeRef) {
        return this.$refs.treeRef.getCurrentNode();
      }
      return null;
    },
    // Get the currently selected node key
    getCurrentKey() {
      if (this.$refs.treeRef) {
        return this.$refs.treeRef.getCurrentKey();
      }
      return null;
    },
    // Set the selected node keys（checkbox）
    setCheckedKeys(keys) {
      if (this.$refs.treeRef && this.showCheckbox) {
        this.$refs.treeRef.setCheckedKeys(keys);
      }
    },
    // Get the selected node keys（checkbox）
    getCheckedKeys() {
      if (this.$refs.treeRef && this.showCheckbox) {
        return this.$refs.treeRef.getCheckedKeys();
      }
      return [];
    },
    // Get the selected node（checkbox）
    getCheckedNodes() {
      if (this.$refs.treeRef && this.showCheckbox) {
        return this.$refs.treeRef.getCheckedNodes();
      }
      return [];
    },
    // Clear search
    clearSearch() {
      this.searchKeyword = "";
      if (this.$refs.treeRef) {
        this.$refs.treeRef.filter("");
      }
    },
    // Filter tree
    filter(value) {
      this.searchKeyword = value;
    },
    // Start resizing
    startResize(e) {
      e.preventDefault();
      e.stopPropagation();
      this.isResizing = true;
      this.startX = e.type === 'mousedown' ? e.clientX : e.touches[0].clientX;
      this.startWidth = this.sidebarWidth;
      
      if (e.type === 'mousedown') {
        document.addEventListener('mousemove', this.handleResizeMove);
        document.addEventListener('mouseup', this.stopResize);
      } else {
        document.addEventListener('touchmove', this.handleResizeMove, { passive: false });
        document.addEventListener('touchend', this.stopResize);
      }
      this.disableUserSelect();
    },
    // Handling resize moves
    handleResizeMove(e) {
      if (!this.isResizing) return;
      if (this.rafId) {
        cancelAnimationFrame(this.rafId);
      }
      this.rafId = requestAnimationFrame(() => {
        e.preventDefault();
        e.stopPropagation();
        const clientX = e.type === 'mousemove' ? e.clientX : e.touches[0].clientX;
        const deltaX = clientX - this.startX;
        const newWidth = this.startWidth + deltaX;
        const clampedWidth = Math.max(this.minWidth, Math.min(this.maxWidth, newWidth));
        if (Math.abs(clampedWidth - this.sidebarWidth) >= 1) {
          this.sidebarWidth = clampedWidth;
        }
      });
    },
    // Stop resizing
    stopResize() {
      if (!this.isResizing) return;
      this.isResizing = false;
      if (this.rafId) {
        cancelAnimationFrame(this.rafId);
        this.rafId = null;
      }
      this.startX = 0;
      this.startWidth = 0;
      document.removeEventListener('mousemove', this.handleResizeMove);
      document.removeEventListener('mouseup', this.stopResize);
      document.removeEventListener('touchmove', this.handleResizeMove);
      document.removeEventListener('touchend', this.stopResize);
      this.enableUserSelect();
      this.saveWidthToStorage();
    },
    // Disable user selection
    disableUserSelect() {
      document.body.style.userSelect = 'none';
      document.body.style.webkitUserSelect = 'none';
      document.body.style.mozUserSelect = 'none';
      document.body.style.msUserSelect = 'none';
    },
    // Enable user selection
    enableUserSelect() {
      document.body.style.userSelect = '';
      document.body.style.webkitUserSelect = '';
      document.body.style.mozUserSelect = '';
      document.body.style.msUserSelect = '';
    },
    // Reset width to default
    resetWidth() {
      this.sidebarWidth = this.defaultWidth;
      this.saveWidthToStorage();
    },
    // Get the current width
    getCurrentWidth() {
      return this.sidebarWidth;
    },
    // Set width
    setWidth(width) {
      if (typeof width === 'number' && width >= this.minWidth && width <= this.maxWidth) {
        this.sidebarWidth = width;
        if (!this.collapsed) {
          this.saveWidthToStorage();
        }
      }
    }
  }
};
</script>

<style lang="scss" scoped>
.tree-sidebar {
  flex-shrink: 0;
  width: 220px;
  background: #fff;
  border-right: 1px solid #e8eaed;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  position: relative;
  transition: width 0.25s ease;
  
  &.collapsed {
    width: 42px;
  }
  
  &.resizing {
    transition: none;
    will-change: width;
    
    * {
      pointer-events: none !important;
    }
  }
  
  &.no-initial-transition {
    transition: none;
  }
}

.resize-handle {
  position: absolute;
  top: 0;
  right: 0;
  width: 6px;
  height: 100%;
  cursor: col-resize;
  z-index: 20;
  background: transparent;
  transition: background 0.2s;
  
  &:hover {
    background: rgba(64, 158, 255, 0.3);
  }
  
  &.active {
    background: rgba(64, 158, 255, 0.5);
  }
}

.collapse-button-container {
  position: absolute;
  top: 50%;
  right: 0;
  transform: translateY(-50%);
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 15px;
  height: 20px;
  background: #fff;
  border-radius: 0 4px 4px 0;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
  transition: all 0.2s ease;
  
  .tree-sidebar.collapsed & {
    right: 0;
    background: #f7f8fa;
    border-radius: 0 4px 4px 0;
  }
  
  .tree-sidebar.resizing & {
    pointer-events: none;
  }
}

.collapse-button {
  font-size: 14px;
  color: #909399;
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: all 0.2s;
  
  &:hover {
    color: #409eff;
    background: #ecf5ff;
  }
}

.tree-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 10px;
  height: 40px;
  border-bottom: 1px solid #e8eaed;
  background: #f7f8fa;
  flex-shrink: 0;

  .tree-title {
    font-size: 13px;
    font-weight: 600;
    color: #303133;
    white-space: nowrap;
    overflow: hidden;
    display: flex;
    align-items: center;
    gap: 5px;

    i {
      color: #409eff;
      font-size: 14px;
    }
  }

  .tree-actions {
    display: flex;
    align-items: center;
    gap: 4px;
    flex-shrink: 0;
  }
}

.tree-action-icon {
  font-size: 14px;
  color: #909399;
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: all 0.2s;

  &:hover {
    color: #409eff;
    background: #ecf5ff;
  }
}

.tree-search {
  padding: 10px 10px 4px;
  flex-shrink: 0;
}

.tree-wrap {
  flex: 1;
  overflow-y: auto;
  padding: 6px 6px 12px;
  
  .tree-sidebar.resizing & {
    overflow: hidden;
  }

  &::-webkit-scrollbar {
    width: 4px;
  }

  &::-webkit-scrollbar-thumb {
    background: #dcdfe6;
    border-radius: 4px;
    
    &:hover {
      background: #c0c4cc;
    }
  }

  ::v-deep .el-tree-node__content {
    height: 32px;
    border-radius: 4px;
    margin-bottom: 1px;

    &:hover {
      background: #f0f7ff;
    }
  }

  ::v-deep .el-tree-node.is-current > .el-tree-node__content {
    background: #e6f0fd;
    color: #409eff;
    font-weight: 600;

    .node-icon {
      color: #409eff !important;
    }
  }
}

.tree-node {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  overflow: hidden;

  .node-icon {
    font-size: 14px;
    color: #f5a623;
    flex-shrink: 0;
  }

  .node-label {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

::v-deep .el-icon-document.node-icon {
  color: #909399 !important;
}
</style>