<template>
  <el-form ref="form" :model="user" :rules="formRules" :disabled="submitting" label-width="80px">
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
      <el-button type="primary" size="mini" :loading="submitting" @click="submit">{{ $t('Save') }}</el-button>
      <el-button type="danger" size="mini" :disabled="submitting" @click="close">{{ $t('Close') }}</el-button>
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
      submitting: false,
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
    async submit() {
      if (this.submitting) return
      this.submitting = true
      try {
        const valid = await this.$refs["form"].validate()
        if (!valid) return
        await updateUserPwd(this.user.oldPassword, this.user.newPassword)
        this.user.oldPassword = undefined
        this.user.newPassword = undefined
        this.user.confirmPassword = undefined
        await this.$store.dispatch('FedLogOut')
        this.$modal.msgSuccess(t('Password updated. Sign in again.'))
        await this.$router.replace('/login')
      } catch (error) {
        // Validation and the request layer present their own errors.
      } finally {
        this.submitting = false
      }
    },
    close() {
      this.$tab.closePage()
    }
  }
}
</script>
