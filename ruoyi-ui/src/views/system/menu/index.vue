<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch">
      <el-form-item :label="$t('Menu name')" prop="menuName">
        <el-input
          v-model="queryParams.menuName"
          :placeholder="$t('Please enter the menu name')"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('Status')" prop="status">
        <el-select v-model="queryParams.status" :placeholder="$t('Menu status')" clearable>
          <el-option
            v-for="dict in dict.type.sys_normal_disable"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">{{ $t('Search') }}</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">{{ $t('Reset') }}</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['system:menu:add']"
        >{{ $t('Add') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-check"
          size="mini"
          @click="handleSaveSort"
          v-hasPermi="['system:menu:edit']"
        >{{ $t('Save sort') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="info"
          plain
          icon="el-icon-sort"
          size="mini"
          @click="toggleExpandAll"
        >{{ $t('Expand/fold') }}</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table
      v-if="refreshTable"
      v-loading="loading"
      :data="menuList"
      row-key="menuId"
      :default-expand-all="isExpandAll"
      :tree-props="{children: 'children', hasChildren: 'hasChildren'}"
    >
      <el-table-column prop="menuName" :label="$t('Menu name')" :show-overflow-tooltip="true" width="220">
        <template slot-scope="scope">
            <svg-icon :icon-class="scope.row.icon" />
            <span class="ml5">{{ $t(scope.row.menuName) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="menuName" :label="$t('Type')" :show-overflow-tooltip="true" width="100">
        <template slot-scope="scope">
          <el-tag v-if="scope.row.menuType === 'M' && scope.row.isFrame === '0'" type="danger" size="small">{{ $t('External links') }}</el-tag>
          <el-tag v-else-if="scope.row.menuType === 'M'" type="primary" size="small">{{ $t('Table of Contents') }}</el-tag>
          <el-tag v-else-if="scope.row.menuType === 'C' && scope.row.isFrame === '0'" type="danger" size="small">{{ $t('External links') }}</el-tag>
          <el-tag v-else-if="scope.row.menuType === 'C'" type="success" size="small">{{ $t('Menu') }}</el-tag>
          <el-tag v-else-if="scope.row.menuType === 'F'" type="warning" size="small">{{ $t('Button') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="orderNum" :label="$t('Sort')" width="200">
        <template slot-scope="scope">
          <el-input-number v-model="scope.row.orderNum" controls-position="right" :min="0" size="mini" style="width: 88px" />
        </template>
      </el-table-column>
      <el-table-column prop="perms" :label="$t('Permission identification')" :show-overflow-tooltip="true" />
      <el-table-column prop="component" :label="$t('Component path')" :show-overflow-tooltip="true" />
      <el-table-column prop="status" :label="$t('Status')" width="80">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column :label="$t('Actions')" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['system:menu:edit']"
          >{{ $t('Edit') }}</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-plus"
            @click="handleAdd(scope.row)"
            v-hasPermi="['system:menu:add']"
          >{{ $t('Add') }}</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['system:menu:remove']"
          >{{ $t('Delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- Add or modify menu dialog box -->
    <el-dialog :title="title" :visible.sync="open" width="680px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="24">
            <el-form-item :label="$t('Previous menu')" prop="parentId">
              <treeselect
                v-model="form.parentId"
                :options="menuOptions"
                :normalizer="normalizer"
                :show-count="true"
                :placeholder="$t('Select the upper menu')"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="$t('Menu type')" prop="menuType">
              <el-radio-group v-model="form.menuType">
                <el-radio label="M">{{ $t('Table of Contents') }}</el-radio>
                <el-radio label="C">{{ $t('Menu') }}</el-radio>
                <el-radio label="F">{{ $t('Button') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12" v-if="form.menuType != 'F'">
            <el-form-item :label="$t('Menu icon')" prop="icon">
              <el-popover
                placement="bottom-start"
                width="460"
                trigger="click"
                @show="$refs['iconSelect'].reset()"
              >
                <IconSelect ref="iconSelect" @selected="selected" :active-icon="form.icon" />
                <el-input slot="reference" v-model="form.icon" :placeholder="$t('Click the select icon')" readonly>
                  <svg-icon
                    v-if="form.icon"
                    slot="prefix"
                    :icon-class="form.icon"
                    style="width: 25px;"
                  />
                  <i v-else slot="prefix" class="el-icon-search el-input__icon" />
                </el-input>
              </el-popover>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('Show sorting')" prop="orderNum">
              <el-input-number v-model="form.orderNum" controls-position="right" :min="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="$t('Menu name')" prop="menuName">
              <el-input v-model="form.menuName" :placeholder="$t('Please enter the menu name')" />
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.menuType == 'C'">
            <el-form-item prop="routeName">
              <el-input v-model="form.routeName" :placeholder="$t('Please enter the route name')" />
              <span slot="label">
                <el-tooltip :content="$t('Unique route name. Defaults to the capitalized route path, for example User for user.')" placement="top">
                <i class="el-icon-question"></i>
                </el-tooltip>
                {{ $t('Route name') }}
              </span>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12" v-if="form.menuType != 'F'">
            <el-form-item prop="isFrame">
              <span slot="label">
                <el-tooltip :content="$t('If you choose external link, the routing address needs to be`http(s)://`Beginning')" placement="top">
                <i class="el-icon-question"></i>
                </el-tooltip>
                {{ $t('Whether to link externally') }}
              </span>
              <el-radio-group v-model="form.isFrame">
                <el-radio label="0">{{ $t('Yes') }}</el-radio>
                <el-radio label="1">{{ $t('No') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.menuType != 'F'">
            <el-form-item prop="path">
              <span slot="label">
                <el-tooltip :content="$t('Route path, for example user. External links must begin with http:// or https://.')" placement="top">
                <i class="el-icon-question"></i>
                </el-tooltip>
                {{ $t('routing address') }}
              </span>
              <el-input v-model="form.path" :placeholder="$t('Please enter the routing address')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12" v-if="form.menuType == 'C'">
            <el-form-item prop="component">
              <span slot="label">
                <el-tooltip :content="$t('Component path relative to views, for example system/user/index')" placement="top">
                <i class="el-icon-question"></i>
                </el-tooltip>
                {{ $t('Component path') }}
              </span>
              <el-input v-model="form.component" :placeholder="$t('Please enter the component path')" />
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.menuType != 'M'">
            <el-form-item prop="perms">
              <el-input v-model="form.perms" :placeholder="$t('Please enter the permission ID')" maxlength="100" />
              <span slot="label">
                <el-tooltip :content="$t('Permission characters defined in the controller，e.g.：@PreAuthorize(`@ss.hasPermi(\u0027system:user:list\u0027)`)')" placement="top">
                <i class="el-icon-question"></i>
                </el-tooltip>
                {{ $t('Permission key') }}
              </span>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12" v-if="form.menuType == 'C'">
            <el-form-item prop="query">
              <el-input v-model="form.query" :placeholder="$t('Please enter routing parameters')" maxlength="255" />
              <span slot="label">
                <el-tooltip :content="$t('Default route parameters, for example `{\u0022id\u0022: 1, \u0022name\u0022: \u0022ry\u0022}`')" placement="top">
                <i class="el-icon-question"></i>
                </el-tooltip>
                {{ $t('Routing parameters') }}
              </span>
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.menuType == 'C'">
            <el-form-item prop="isCache">
              <span slot="label">
                <el-tooltip :content="$t('Enable keep-alive caching. The component name must match the route name.')" placement="top">
                <i class="el-icon-question"></i>
                </el-tooltip>
                {{ $t('Whether to cache') }}
              </span>
              <el-radio-group v-model="form.isCache">
                <el-radio label="0">{{ $t('cache') }}</el-radio>
                <el-radio label="1">{{ $t('Do not cache') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12" v-if="form.menuType != 'F'">
            <el-form-item prop="visible">
              <span slot="label">
                <el-tooltip :content="$t('Hidden routes remain accessible but do not appear in the sidebar.')" placement="top">
                <i class="el-icon-question"></i>
                </el-tooltip>
                {{ $t('Show status') }}
              </span>
              <el-radio-group v-model="form.visible">
                <el-radio
                  v-for="dict in dict.type.sys_show_hide"
                  :key="dict.value"
                  :label="dict.value"
                >{{dict.label}}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item prop="status">
              <span slot="label">
                <el-tooltip :content="$t('Disabled routes are hidden from the sidebar and cannot be accessed.')" placement="top">
                <i class="el-icon-question"></i>
                </el-tooltip>
                {{ $t('Menu status') }}
              </span>
              <el-radio-group v-model="form.status">
                <el-radio
                  v-for="dict in dict.type.sys_normal_disable"
                  :key="dict.value"
                  :label="dict.value"
                >{{dict.label}}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">{{ $t('Confirm') }} </el-button>
        <el-button @click="cancel">{{ $t('Cancel') }} </el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { t } from '@/locales'

import { listMenu, getMenu, delMenu, addMenu, updateMenu, updateMenuSort } from "@/api/system/menu"
import Treeselect from "@riophae/vue-treeselect"
import "@riophae/vue-treeselect/dist/vue-treeselect.css"
import IconSelect from "@/components/IconSelect"

export default {
  name: "Menu",
  dicts: ['sys_show_hide', 'sys_normal_disable'],
  components: { Treeselect, IconSelect },
  data() {
    return {
      // Overlay
      loading: true,
      // Show search filters
      showSearch: true,
      // Menu table tree data
      menuList: [],
      // Menu tree options
      menuOptions: [],
      // Dialog title
      title: "",
      // Dialog visibility
      open: false,
      // Whether to expand，Collapse all by default
      isExpandAll: false,
      // Re-render table state
      refreshTable: true,
      // Record original ordering，for comparing changes
      originalOrders: {},
      // Query parameters
      queryParams: {
        menuName: undefined,
        visible: undefined
      },
      // Form values
      form: {},
      // Form validation
      rules: {
        menuName: [
          { required: true, message: t("Menu name cannot be empty"), trigger: "blur" }
        ],
        orderNum: [
          { required: true, message: t("Menu order cannot be empty"), trigger: "blur" }
        ],
        path: [
          { required: true, message: t("Routing address cannot be empty"), trigger: "blur" }
        ]
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    // Select icon
    selected(name) {
      this.form.icon = name
    },
    /** Query menu list */
    getList() {
      this.loading = true
      listMenu(this.queryParams).then(response => {
        this.menuList = this.handleTree(response.data, "menuId")
        // Record the original sort value
        this.recordOriginalOrders(this.menuList)
        this.loading = false
      })
    },
    /** Convert menu data structure */
    normalizer(node) {
      if (node.children && !node.children.length) {
        delete node.children
      }
      return {
        id: node.menuId,
        label: t(node.menuName),
        children: node.children
      }
    },
    /** Query menu drop-down tree structure */
    getTreeselect() {
      listMenu().then(response => {
        this.menuOptions = []
        const menu = { menuId: 0, menuName: t('Main category'), children: [] }
        menu.children = this.handleTree(response.data, "menuId")
        this.menuOptions.push(menu)
      })
    },
    // Cancel action
    cancel() {
      this.open = false
      this.reset()
    },
    // Reset form
    reset() {
      this.form = {
        menuId: undefined,
        parentId: 0,
        menuName: undefined,
        icon: undefined,
        menuType: "M",
        orderNum: undefined,
        isFrame: "1",
        isCache: "0",
        visible: "0",
        status: "0"
      }
      this.resetForm("form")
    },
    /** Search action */
    handleQuery() {
      this.getList()
    },
    /** Reset search */
    resetQuery() {
      this.resetForm("queryForm")
      this.handleQuery()
    },
    /** Add action */
    handleAdd(row) {
      this.reset()
      this.getTreeselect()
      if (row != null && row.menuId) {
        this.form.parentId = row.menuId
      } else {
        this.form.parentId = 0
      }
      this.open = true
      this.title = t("Add menu")
    },
    /** Expand/Folding operation */
    toggleExpandAll() {
      this.refreshTable = false
      this.isExpandAll = !this.isExpandAll
      this.$nextTick(() => {
        this.refreshTable = true
      })
    },
    /** Edit action */
    handleUpdate(row) {
      this.reset()
      this.getTreeselect()
      getMenu(row.menuId).then(response => {
        this.form = response.data
        this.open = true
        this.title = t("Modify menu")
      })
    },
    /** Submit action */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.menuId != undefined) {
            updateMenu(this.form).then(() => {
              this.$modal.msgSuccess(t("Updated successfully"))
              this.open = false
              this.getList()
            })
          } else {
            addMenu(this.form).then(() => {
              this.$modal.msgSuccess(t("Added successfully"))
              this.open = false
              this.getList()
            })
          }
        }
      })
    },
    /** Recursive record original sorting */
    recordOriginalOrders(list) {
      list.forEach(item => {
        this.originalOrders[item.menuId] = item.orderNum
        if (item.children && item.children.length) {
          this.recordOriginalOrders(item.children)
        }
      })
    },
    /** Save sort */
    handleSaveSort() {
      const changedMenuIds = []
      const changedOrderNums = []
      const collectChanged = (list) => {
        list.forEach(item => {
          if (String(this.originalOrders[item.menuId]) !== String(item.orderNum)) {
            changedMenuIds.push(item.menuId)
            changedOrderNums.push(item.orderNum)
          }
          if (item.children && item.children.length) {
            collectChanged(item.children)
          }
        })
      }
      collectChanged(this.menuList)
      if (changedMenuIds.length === 0) {
        this.$modal.msgWarning(t("No sort modification detected"))
        return
      }
      updateMenuSort({ menuIds: changedMenuIds.join(","), orderNums: changedOrderNums.join(",") }).then(() => {
        this.$modal.msgSuccess(t("Sorting saved successfully"))
        this.recordOriginalOrders(this.menuList)
      })
    },
    /** Delete action */
    handleDelete(row) {
      this.$modal.confirm(t('Delete menu "{name}"?', { name: row.menuName })).then(function() {
        return delMenu(row.menuId)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(t("Deleted successfully"))
      }).catch(() => {})
    }
  }
}
</script>
