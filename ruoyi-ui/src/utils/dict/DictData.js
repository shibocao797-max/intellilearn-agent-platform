import { t } from '@/locales'

/**
 * @classdesc Dictionary data
 * @property {String} label tag
 * @property {*} value tag
 * @property {Object} raw Original data
 */
export default class DictData {
  constructor(label, value, raw) {
    this.label = t(label)
    this.value = value
    this.raw = raw
  }
}
