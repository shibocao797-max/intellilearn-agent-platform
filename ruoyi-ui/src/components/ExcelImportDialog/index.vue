<template>
  <el-dialog :title="title" :visible.sync="visible" :width="width" append-to-body @close="handleClose">
    <el-upload ref="uploadRef" :limit="1" accept=".xlsx, .xls" :headers="headers" :action="uploadUrl" :disabled="isUploading" :on-progress="handleProgress" :on-success="handleSuccess" :auto-upload="false" drag>
      <i class="el-icon-upload"></i>
      <div class="el-upload__text">{{ $t('Drop a file here or') }} <em>{{ $t('click to upload') }}</em></div>
      <div class="el-upload__tip text-center" slot="tip">
        <div class="el-upload__tip" slot="tip">
          <el-checkbox v-model="updateSupport"> {{ updateSupportLabel }} </el-checkbox>
        </div>
        <span>{{ $t('Accepted formats: .xls and .xlsx.') }}</span>
        <el-link v-if="templateUrl" type="primary" :underline="false" style="font-size: 12px; vertical-align: baseline" @click="handleDownloadTemplate">{{ $t('Download template') }}</el-link>
      </div>
    </el-upload>
    <div slot="footer" class="dialog-footer">
      <el-button type="primary" @click="handleSubmit">{{ $t('Confirm') }} </el-button>
      <el-button @click="visible = false">{{ $t('Cancel') }} </el-button>
    </div>
  </el-dialog>
</template>

<script>
import { t } from '@/locales'

import { getToken } from '@/utils/auth'

export default {
  props: {
    // Dialog title
    title: {
      type: String,
      default: t('Data import')
    },
    // Dialog width
    width: {
      type: String,
      default: '400px'
    },
    // Upload interface address（Must pass）
    action: {
      type: String,
      required: true
    },
    // Template download interface address，If not uploaded, the download template link will not be displayed.
    templateAction: {
      type: String,
      default: ''
    },
    // Template file name
    templateFileName: {
      type: String,
      default: 'template'
    },
    // Override update checkbox description text
    updateSupportLabel: {
      type: String,
      default: t('Whether to update existing data')
    }
  },
  data() {
    return {
      visible: false,
      isUploading: false,
      updateSupport: false,
      headers: { Authorization: 'Bearer ' + getToken() }
    }
  },
  computed: {
    uploadUrl() {
      return process.env.VUE_APP_BASE_API + this.action + '?updateSupport=' + (this.updateSupport ? 1 : 0)
    },
    templateUrl() {
      return !!this.templateAction
    }
  },
  methods: {
    // Open dialog box（for parent components to pass ref call）
    open() {
      this.updateSupport = false
      this.isUploading = false
      this.visible = true
      this.$nextTick(() => {
        if (this.$refs.uploadRef) {
          this.$refs.uploadRef.clearFiles()
        }
      })
    },
    // Clean up on shutdown
    handleClose() {
      this.isUploading = false
      if (this.$refs.uploadRef) {
        this.$refs.uploadRef.clearFiles()
      }
    },
    // Download template
    handleDownloadTemplate() {
      this.download(this.templateAction, {}, `${this.templateFileName}_${new Date().getTime()}.xlsx`)
    },
    // Upload progress
    handleProgress() {
      this.isUploading = true
    },
    // Upload successful
    handleSuccess(response) {
      this.visible = false
      this.isUploading = false
      if (this.$refs.uploadRef) {
        this.$refs.uploadRef.clearFiles()
      }
      this.$alert(response.msg, t('Import results'), { dangerouslyUseHTMLString: false })
      this.$emit('success')
    },
    // Submit upload
    handleSubmit() {
      const files = this.$refs.uploadRef.uploadFiles
      if (!files || files.length === 0) {
        this.$modal.msgError(t('Select a file to upload.'))
        return
      }
      const name = files[0].name.toLowerCase()
      if (!name.endsWith('.xls') && !name.endsWith('.xlsx')) {
        this.$modal.msgError(t('Select an .xls or .xlsx file.'))
        return
      }
      this.$refs.uploadRef.submit()
    }
  }
}
</script>
