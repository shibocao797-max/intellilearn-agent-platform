<template>
  <el-form ref="genInfoForm" :model="info" :rules="rules" label-width="150px">
    <el-row>
      <el-col :span="12">
        <el-form-item prop="tplCategory">
          <span slot="label">{{ $t('Generate template') }}</span>
          <el-select v-model="info.tplCategory" @change="tplSelectChange">
            <el-option :label="$t('Single table（Add, delete, modify and check）')" value="crud" />
            <el-option :label="$t('Tree table（Add, delete, modify and check）')" value="tree" />
            <el-option :label="$t('Master and child table（Add, delete, modify and check）')" value="sub" />
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item prop="tplWebType">
          <span slot="label">{{ $t('Front-end type') }}</span>
          <el-select v-model="info.tplWebType">
            <el-option :label="$t('Vue2 Element UI Template')" value="element-ui" />
            <el-option :label="$t('Vue3 Element Plus Template')" value="element-plus" />
            <el-option :label="$t('Vue3 Element Plus TypeScript Template')" value="element-plus-typescript" />
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item prop="packageName">
          <span slot="label">
            {{ $t('Generate package path') }}
            <el-tooltip :content="$t('Java package for generated code, for example com.ruoyi.system')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
          </span>
          <el-input v-model="info.packageName" />
        </el-form-item>
      </el-col>

      <el-col :span="12">
        <el-form-item prop="moduleName">
          <span slot="label">
            {{ $t('Generate module name') }}
            <el-tooltip :content="$t('Module name, for example system')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
          </span>
          <el-input v-model="info.moduleName" />
        </el-form-item>
      </el-col>

      <el-col :span="12">
        <el-form-item prop="businessName">
          <span slot="label">
            {{ $t('Generate business name') }}
            <el-tooltip :content="$t('Feature identifier, for example user')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
          </span>
          <el-input v-model="info.businessName" />
        </el-form-item>
      </el-col>

      <el-col :span="12">
        <el-form-item prop="functionName">
          <span slot="label">
            {{ $t('Generate function name') }}
            <el-tooltip :content="$t('Class description, for example User')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
          </span>
          <el-input v-model="info.functionName" />
        </el-form-item>
      </el-col>

      <el-col :span="12">
        <el-form-item prop="formColNum">
          <span slot="label">
            {{ $t('Form layout') }}
            <el-tooltip :content="$t('Select the grid layout of the form')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
          </span>
          <el-select v-model="info.formColNum">
            <el-option :label="$t('Single column')" :value="1" />
            <el-option :label="$t('Double column')" :value="2" />
            <el-option :label="$t('Three columns')" :value="3" />
          </el-select>
        </el-form-item>
      </el-col>

      <el-col :span="12">
        <el-form-item prop="genView">
          <span slot="label">{{ $t('Extended functions') }}</span>
          <el-checkbox v-model="info.view">{{ $t('Generate details page') }}</el-checkbox>
        </el-form-item>
      </el-col>

      <el-col :span="12">
        <el-form-item prop="genType">
          <span slot="label">
            {{ $t('How to generate code') }}
            <el-tooltip :content="$t('Download a ZIP archive or generate files in a custom directory')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
          </span>
          <el-radio v-model="info.genType" label="0">{{ $t('zip Compressed package') }}</el-radio>
          <el-radio v-model="info.genType" label="1">{{ $t('Custom path') }}</el-radio>
        </el-form-item>
      </el-col>

      <el-col :span="12">
        <el-form-item>
          <span slot="label">
            {{ $t('Parent menu') }}
            <el-tooltip :content="$t('Parent menu for generated pages, for example System management')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
          </span>
          <treeselect
            :append-to-body="true"
            v-model="info.parentMenuId"
            :options="menus"
            :normalizer="normalizer"
            :show-count="true"
            :placeholder="$t('Please select system menu')"
          />
        </el-form-item>
      </el-col>

      <el-col :span="24" v-if="info.genType == '1'">
        <el-form-item prop="genPath">
          <span slot="label">
            {{ $t('Custom path') }}
            <el-tooltip :content="$t('Absolute output directory. Leave blank to use the current web project directory.')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
          </span>
          <el-input v-model="info.genPath">
            <el-dropdown slot="append">
              <el-button type="primary">
                {{ $t('Quick selection of recent paths') }}
                <i class="el-icon-arrow-down el-icon--right"></i>
              </el-button>
              <el-dropdown-menu slot="dropdown">
                <el-dropdown-item @click.native="info.genPath = '/'">{{ $t('Restore default build base path') }}</el-dropdown-item>
              </el-dropdown-menu>
            </el-dropdown>
          </el-input>
        </el-form-item>
      </el-col>
    </el-row>

    <el-row v-show="info.tplCategory == 'tree'">
      <h4 class="form-header">{{ $t('Other information') }}</h4>
      <el-col :span="12">
        <el-form-item>
          <span slot="label">
            {{ $t('Tree encoding field') }}
            <el-tooltip :content="$t('Tree node ID column, for example dept_id')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
          </span>
          <el-select v-model="info.treeCode" :placeholder="$t('Select')">
            <el-option
              v-for="(column, index) in info.columns"
              :key="index"
              :label="column.columnName + '：' + column.columnComment"
              :value="column.columnName"
            ></el-option>
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item>
          <span slot="label">
            {{ $t('Tree parent encoding field') }}
            <el-tooltip :content="$t('Parent node ID column, for example parent_id')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
          </span>
          <el-select v-model="info.treeParentCode" :placeholder="$t('Select')">
            <el-option
              v-for="(column, index) in info.columns"
              :key="index"
              :label="column.columnName + '：' + column.columnComment"
              :value="column.columnName"
            ></el-option>
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item>
          <span slot="label">
            {{ $t('Tree name field') }}
            <el-tooltip :content="$t('Tree node label column, for example dept_name')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
          </span>
          <el-select v-model="info.treeName" :placeholder="$t('Select')">
            <el-option
              v-for="(column, index) in info.columns"
              :key="index"
              :label="column.columnName + '：' + column.columnComment"
              :value="column.columnName"
            ></el-option>
          </el-select>
        </el-form-item>
      </el-col>
    </el-row>
    <el-row v-show="info.tplCategory == 'sub'">
      <h4 class="form-header">{{ $t('Related information') }}</h4>
      <el-col :span="12">
        <el-form-item>
          <span slot="label">
            {{ $t('The table name of the associated subtable') }}
            <el-tooltip :content="$t('Related child table, for example sys_user')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
          </span>
          <el-select v-model="info.subTableName" :placeholder="$t('Select')" @change="subSelectChange">
            <el-option
              v-for="(table, index) in tables"
              :key="index"
              :label="table.tableName + '：' + table.tableComment"
              :value="table.tableName"
            ></el-option>
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item>
          <span slot="label">
            {{ $t('The foreign key name associated with the subtable') }}
            <el-tooltip :content="$t('Child table foreign key, for example user_id')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
          </span>
          <el-select v-model="info.subTableFkName" :placeholder="$t('Select')">
            <el-option
              v-for="(column, index) in subColumns"
              :key="index"
              :label="column.columnName + '：' + column.columnComment"
              :value="column.columnName"
            ></el-option>
          </el-select>
        </el-form-item>
      </el-col>
    </el-row>
  </el-form>
</template>

<script>
import { t } from '@/locales'

import Treeselect from "@riophae/vue-treeselect"
import "@riophae/vue-treeselect/dist/vue-treeselect.css"

export default {
  components: { Treeselect },
  props: {
    info: {
      type: Object,
      default: null
    },
    tables: {
      type: Array,
      default: null
    },
    menus: {
      type: Array,
      default: []
    }
  },
  data() {
    return {
      subColumns: [],
      rules: {
        tplCategory: [
          { required: true, message: t("Please select a generation template"), trigger: "blur" }
        ],
        packageName: [
          { required: true, message: t("Please enter the generated package path"), trigger: "blur" }
        ],
        moduleName: [
          { required: true, message: t("Please enter the generated module name"), trigger: "blur" }
        ],
        businessName: [
          { required: true, message: t("Please enter the generated business name"), trigger: "blur" }
        ],
        functionName: [
          { required: true, message: t("Please enter the generated function name"), trigger: "blur" }
        ]
      }
    }
  },
  watch: {
    'info.subTableName': function(val) {
      this.setSubTableColumns(val)
    },
    'info.tplWebType': function(val) {
      if (val === '') {
        this.info.tplWebType = "element-ui"
      }
    }
  },
  methods: {
    /** Convert menu data structure */
    normalizer(node) {
      if (node.children && !node.children.length) {
        delete node.children
      }
      return {
        id: node.menuId,
        label: node.menuName,
        children: node.children
      }
    },
    /** Select subtable name to trigger */
    subSelectChange(value) {
      this.info.subTableFkName = ''
    },
    /** Select Generate Template Trigger */
    tplSelectChange(value) {
      if (value !== 'sub') {
        this.info.subTableName = ''
        this.info.subTableFkName = ''
      }
    },
    /** Set related foreign keys */
    setSubTableColumns(value) {
      for (var item in this.tables) {
        const name = this.tables[item].tableName
        if (value === name) {
          this.subColumns = this.tables[item].columns
          break
        }
      }
    }
  }
}
</script>
