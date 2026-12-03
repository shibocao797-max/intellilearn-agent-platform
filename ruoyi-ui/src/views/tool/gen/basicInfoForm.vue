<template>
  <el-form ref="basicInfoForm" :model="info" :rules="rules" label-width="150px">
    <el-row>
      <el-col :span="12">
        <el-form-item :label="$t('Table name')" prop="tableName">
          <el-input :placeholder="$t('Enter the table name')" v-model="info.tableName" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="$t('Table description')" prop="tableComment">
          <el-input :placeholder="$t('Enter')" v-model="info.tableComment" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="$t('Entity class name')" prop="className">
          <el-input :placeholder="$t('Enter')" v-model="info.className" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="$t('Author')" prop="functionAuthor">
          <el-input :placeholder="$t('Enter')" v-model="info.functionAuthor" />
        </el-form-item>
      </el-col>
      <el-col :span="24">
        <el-form-item :label="$t('Notes')" prop="remark">
          <el-input type="textarea" :rows="3" v-model="info.remark"></el-input>
        </el-form-item>
      </el-col>
    </el-row>
  </el-form>
</template>

<script>
import { t } from '@/locales'

export default {
  props: {
    info: {
      type: Object,
      default: null
    }
  },
  data() {
    return {
      rules: {
        tableName: [
          { required: true, message: t("Please enter the table name"), trigger: "blur" }
        ],
        tableComment: [
          { required: true, message: t("Please enter a table description"), trigger: "blur" }
        ],
        className: [
          { required: true, message: t("Please enter the entity class name"), trigger: "blur" }
        ],
        functionAuthor: [
          { required: true, message: t("Please enter the author"), trigger: "blur" }
        ]
      }
    }
  }
}
</script>
