const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')

async function loadGenerator(file) {
  const source = fs.readFileSync(path.join(__dirname, '../src/utils/generator', file), 'utf8')
    .replace("import { exportDefault, titleCase } from '@/utils/index'",
      "const exportDefault = 'export default '; const titleCase = value => value[0].toUpperCase() + value.slice(1)")
    .replace("import { trigger } from './config'", "const trigger = { 'el-input': 'blur' }")
  return import(`data:text/javascript;base64,${Buffer.from(source).toString('base64')}`)
}

test('generated required-field messages keep readable English word boundaries', async () => {
  const { makeUpJs } = await loadGenerator('js.js')
  const generated = makeUpJs({
    formModel: 'formData',
    formRules: 'rules',
    fields: [{ tag: 'el-input', vModel: 'topic', label: 'Topic', required: true, defaultValue: '' }]
  }, 'file')
  assert.match(generated, /message: 'Topic is required'/)
})

test('generated upload hints retain configured types and file size', async () => {
  const { makeUpHtml } = await loadGenerator('html.js')
  const generated = makeUpHtml({
    formModel: 'formData', formRules: 'rules', formRef: 'form', labelWidth: 100,
    fields: [{
      layout: 'colFormItem', tag: 'el-upload', vModel: 'attachment', label: 'Attachment',
      span: 24, action: '/upload', accept: '.pdf', fileSize: 5, sizeUnit: 'MB',
      showTip: true, 'auto-upload': true
    }]
  }, 'file')
  assert.match(generated, /Accepted types: \.pdf\. Maximum file size: 5MB\./)
})
