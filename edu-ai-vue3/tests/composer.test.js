import assert from 'node:assert/strict'
import test from 'node:test'
import { handleComposerEnter } from '../src/utils/composer.js'

function keyEvent(values = {}) {
  return { key: 'Enter', isComposing: false, keyCode: 13, shiftKey: false, altKey: false, ctrlKey: false, metaKey: false, prevented: false, preventDefault() { this.prevented = true }, ...values }
}

test('Enter sends once and prevents the native newline', () => {
  const event = keyEvent()
  let sends = 0
  handleComposerEnter(event, () => { sends += 1 })
  assert.equal(sends, 1)
  assert.equal(event.prevented, true)
})

test('IME confirmation and the Safari compatibility event never send or cancel composition', () => {
  for (const values of [{ isComposing: true }, { keyCode: 229 }]) {
    const event = keyEvent(values)
    let sends = 0
    handleComposerEnter(event, () => { sends += 1 })
    assert.equal(sends, 0)
    assert.equal(event.prevented, false)
  }
})

test('Shift+Enter and modified or ordinary typing retain native editing behavior', () => {
  for (const values of [{ shiftKey: true }, { ctrlKey: true }, { altKey: true }, { metaKey: true }, { key: 'a', keyCode: 65 }]) {
    const event = keyEvent(values)
    let sends = 0
    handleComposerEnter(event, () => { sends += 1 })
    assert.equal(sends, 0)
    assert.equal(event.prevented, false)
  }
})
