
import { t } from '@/locales'
/**
 * Password strength rules
 * According to parameters chrtype Dynamically generate verification rules
 *
 * chrtype Description：
 *   0 - any character（Default）
 *   1 - Pure numbers（0-9）
 *   2 - Pure letters（a-z / A-Z）
 *   3 - letters + Number（must also contain）
 *   4 - letters + Number + Special characters（must also contain，Special characters：~!@#$%^&*()-=_+）
 */
import cache from '@/plugins/cache'

// Regular rules corresponding to each type、Error message
const PWD_RULES = {
  '0': { pattern: /^[^<>"'|\\]+$/, message: t('Password cannot contain illegal characters：< > " \' \\ |') },
  '1': { pattern: /^[0-9]+$/, message: t('Password can only be numbers（0-9）') },
  '2': { pattern: /^[a-zA-Z]+$/, message: t('The password can only be English letters（a-z、A-Z）') },
  '3': { pattern: /^(?=.*[a-zA-Z])(?=.*[0-9])[a-zA-Z0-9]+$/, message: t('Password must contain both letters and numbers') },
  '4': { pattern: /^(?=.*[A-Za-z])(?=.*\d)(?=.*[~!@#$%^&*()\-=_+])[A-Za-z\d~!@#$%^&*()\-=_+]+$/, message: t('Password must contain both letters、Numbers and special characters（~!@#$%^&*()-=_+）') }
}

export default {
  data() {
    return {
      // Password restriction type
      pwdChrType: cache.session.get('pwrChrtype') || '0'
    }
  },
  computed: {
    // Default password verification
    pwdValidator() {
      const rule = PWD_RULES[this.pwdChrType] || PWD_RULES['0']
      return [
        { required: true, message: t('Password cannot be empty'), trigger: 'blur' },
        { min: 6, max: 20, message: t('Password length must be between 6 and 20  between'), trigger: 'blur' },
        { pattern: rule.pattern, message: rule.message, trigger: 'blur' }
      ]
    },
    // Input validator for the password prompt
    pwdPromptValidator() {
      const rule = PWD_RULES['0']
      return (value) => {
        if (!value || value.length < 6 || value.length > 20) {
          return t('Password length must be between 6 and 20  between')
        }
        if (!rule.pattern.test(value)) {
          return rule.message
        }
      }
    },
    // Personal center password verification
    infoPwdValidator() {
      const rule = PWD_RULES[this.pwdChrType] || PWD_RULES['0']
      return [
        { required: true, message: t('New password cannot be empty'), trigger: 'blur' },
        { min: 6, max: 20, message: t('New password length must be between 6 and 20  between'), trigger: 'blur' },
        { pattern: rule.pattern, message: rule.message, trigger: 'blur' }
      ]
    },
    // Registration page password verification
    registerPwdValidator() {
      const rule = PWD_RULES['0']
      return [
        { required: true, message: t('Please enter your password'), trigger: 'blur' },
        { min: 6, max: 20, message: t('User password length must be between 6 and 20  between'), trigger: 'blur' },
        { pattern: rule.pattern, message: rule.message, trigger: 'blur' }
      ]
    }
  }
}
