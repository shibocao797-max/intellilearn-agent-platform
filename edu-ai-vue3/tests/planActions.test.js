import test from 'node:test'
import assert from 'node:assert/strict'
import { resolvePlanAction } from '../src/utils/planActions.js'

test('English practice and diagnostic plans route to practice', () => {
  for (const title of ['Practice SQL joins', 'Run a diagnostic quiz', 'Exercise arrays']) {
    assert.equal(resolvePlanAction({ title }).route, '/quiz')
  }
})

test('English learning goals and conversations route to chat', () => {
  for (const title of ['Set a learning goal', 'Continue the conversation', 'Chat about Java']) {
    assert.equal(resolvePlanAction({ title }).route, '/chat')
  }
})

test('English profile review actions refresh the profile', () => {
  for (const title of ['Refresh learner profile', 'Review recent progress', 'Update the plan']) {
    assert.equal(resolvePlanAction({ title }).type, 'refresh')
  }
})

test('Existing Chinese plans keep their actions', () => {
  assert.equal(resolvePlanAction({ title: '\u7ec3\u4e60' }).route, '/quiz')
  assert.equal(resolvePlanAction({ title: '\u5b66\u4e60\u76ee\u6807' }).route, '/chat')
  assert.equal(resolvePlanAction({ description: '\u66f4\u65b0\u753b\u50cf' }).type, 'refresh')
  assert.equal(resolvePlanAction({}), null)
  assert.equal(resolvePlanAction(null), null)
})
