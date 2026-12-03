<template>
  <!-- Create table -->
  <el-dialog :title="$t('Create table')" :visible.sync="visible" width="800px" top="5vh" append-to-body>
    <span>{{ $t('Create table statement(Support multiple table creation statements)：') }}</span>
    <el-input type="textarea" :rows="10" :placeholder="$t('Please enter text')" v-model="content"></el-input>
    <div slot="footer" class="dialog-footer">
      <el-button type="primary" @click="handleCreateTable">{{ $t('Confirm') }} </el-button>
      <el-button @click="visible = false">{{ $t('Cancel') }} </el-button>
    </div>
  </el-dialog>
</template>

<script>
import { t } from '@/locales'

import { createTable } from "@/api/tool/gen"
export default {
  data() {
    return {
      // Overlay
      visible: false,
      // Text content
      content: ""
    }
  },
  methods: {
    // Show pop-up box
    show() {
      this.visible = true
    },
    /** Create button action */
    handleCreateTable() {
      if (this.content === "") {
        this.$modal.msgError(t("Please enter the table creation statement"))
        return
      }
      createTable({ sql: this.content, tplWebType: 'element-ui' }).then(res => {
        this.$modal.msgSuccess(res.msg)
        if (res.code === 200) {
          this.visible = false
          this.$emit("ok")
        }
      })
    }
  }
}
</script>
