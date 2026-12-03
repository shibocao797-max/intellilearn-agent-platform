
import { t } from '@/locales'
import { Message, MessageBox, Notification, Loading } from 'element-ui'

let loadingInstance

export default {
  // Message prompt
  msg(content) {
    Message.info(content)
  },
  // Error message
  msgError(content) {
    Message.error(content)
  },
  // Success message
  msgSuccess(content) {
    Message.success(content)
  },
  // Warning message
  msgWarning(content) {
    Message.warning(content)
  },
  // Pop-up prompt
  alert(content) {
    MessageBox.alert(content, t("Notice"))
  },
  // Error message
  alertError(content) {
    MessageBox.alert(content, t("Notice"), { type: 'error' })
  },
  // Success prompt
  alertSuccess(content) {
    MessageBox.alert(content, t("Notice"), { type: 'success' })
  },
  // Warning prompt
  alertWarning(content) {
    MessageBox.alert(content, t("Notice"), { type: 'warning' })
  },
  // Notification prompt
  notify(content) {
    Notification.info(content)
  },
  // Error notification
  notifyError(content) {
    Notification.error(content)
  },
  // Success notification
  notifySuccess(content) {
    Notification.success(content)
  },
  // Warning notification
  notifyWarning(content) {
    Notification.warning(content)
  },
  // Confirmation form
  confirm(content) {
    return MessageBox.confirm(content, t("Notice"), {
      confirmButtonText: t('Confirm'),
      cancelButtonText: t('Cancel'),
      type: "warning",
    })
  },
  // Submission content
  prompt(content) {
    return MessageBox.prompt(content, t("Notice"), {
      confirmButtonText: t('Confirm'),
      cancelButtonText: t('Cancel'),
      type: "warning",
    })
  },
  // Open mask layer
  loading(content) {
    loadingInstance = Loading.service({
      lock: true,
      text: content,
      spinner: "el-icon-loading",
      background: "rgba(0, 0, 0, 0.7)",
    })
  },
  // Turn off the mask layer
  closeLoading() {
    loadingInstance.close()
  }
}
