<template>
  <el-form ref="form" :model="form" :rules="rules" label-width="80px">
    <el-form-item :label="$t('Display name')" prop="nickName">
      <el-input v-model="form.nickName" maxlength="30" />
    </el-form-item> 
    <el-form-item :label="$t('Phone number')" prop="phonenumber">
      <el-input v-model="form.phonenumber" maxlength="11" />
    </el-form-item>
    <el-form-item :label="$t('Email')" prop="email">
      <el-input v-model="form.email" maxlength="50" />
    </el-form-item>
    <el-form-item :label="$t('Gender')">
      <el-radio-group v-model="form.sex">
        <el-radio label="0">{{ $t('Male') }}</el-radio>
        <el-radio label="1">{{ $t('Female') }}</el-radio>
      </el-radio-group>
    </el-form-item>
    <el-form-item>
      <el-button type="primary" size="mini" @click="submit">{{ $t('Save') }}</el-button>
      <el-button type="danger" size="mini" @click="close">{{ $t('Close') }}</el-button>
    </el-form-item>
  </el-form>
</template>

<script>
import { t } from '@/locales'

import { updateUserProfile } from "@/api/system/user"

export default {
  props: {
    user: {
      type: Object
    }
  },
  data() {
    return {
      form: {},
      // Form validation
      rules: {
        nickName: [
          { required: true, message: t("User nickname cannot be empty"), trigger: "blur" }
        ],
        email: [
          { required: true, message: t("Email address cannot be empty"), trigger: "blur" },
          {
            type: "email",
            message: t("Please enter the correct email address"),
            trigger: ["blur", "change"]
          }
        ],
        phonenumber: [
          { required: true, message: t("Mobile phone number cannot be empty"), trigger: "blur" },
          {
            pattern: /^1[3|4|5|6|7|8|9][0-9]\d{8}$/,
            message: t("Please enter the correct mobile phone number"),
            trigger: "blur"
          }
        ]
      }
    }
  },
  watch: {
    user: {
      handler(user) {
        if (user) {
          this.form = { nickName: user.nickName, phonenumber: user.phonenumber, email: user.email, sex: user.sex }
        }
      },
      immediate: true
    }
  },
  methods: {
    submit() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          updateUserProfile(this.form).then(() => {
            this.$modal.msgSuccess(t("Updated successfully"))
            this.user.phonenumber = this.form.phonenumber
            this.user.email = this.form.email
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
