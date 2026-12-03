<template>
  <el-form ref="form" :model="user" :rules="formRules" label-width="80px">
    <el-form-item :label="$t('Old password')" prop="oldPassword">
      <el-input v-model="user.oldPassword" :placeholder="$t('Please enter the old password')" type="password" show-password/>
    </el-form-item>
    <el-form-item :label="$t('New password')" prop="newPassword" :rules="infoPwdValidator">
      <el-input v-model="user.newPassword" :placeholder="$t('Please enter new password')" type="password" show-password/>
    </el-form-item>
    <el-form-item :label="$t('Confirm password')" prop="confirmPassword">
      <el-input v-model="user.confirmPassword" :placeholder="$t('Please confirm new password')" type="password" show-password/>
    </el-form-item>
    <el-form-item>
      <el-button type="primary" size="mini" @click="submit">{{ $t('Save') }}</el-button>
      <el-button type="danger" size="mini" @click="close">{{ $t('Close') }}</el-button>
    </el-form-item>
  </el-form>
</template>

<script>
import { t } from '@/locales'

import { updateUserPwd } from "@/api/system/user"
import passwordRule from "@/utils/passwordRule"

export default {
  mixins: [passwordRule],
  data() {
    return {
      user: {
        oldPassword: undefined,
        newPassword: undefined,
        confirmPassword: undefined
      }
    }
  },
  computed: {
    formRules() {
      return {
        oldPassword: [
          { required: true, message: t("The old password cannot be empty"), trigger: "blur" }
        ],
        confirmPassword: [
          { required: true, message: t("Confirm password cannot be empty"), trigger: "blur" },
          {
            validator: (rule, value, callback) => {
              if (this.user.newPassword !== value) {
                callback(new Error(t("The passwords entered twice are inconsistent.")))
              } else {
                callback()
              }
            }, trigger: "blur"
          }
        ]
      }
    }
  },
  methods: {
    submit() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          updateUserPwd(this.user.oldPassword, this.user.newPassword).then(() => {
            this.$modal.msgSuccess(t("Updated successfully"))
          })
        }
      })
    },
    close() {
      this.$tab.closePage()
    }
  }
}
</script>
