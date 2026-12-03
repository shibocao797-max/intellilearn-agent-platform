import request from '@/utils/request'

/**
 * Get the question list
 */
export function getQuizList(params) {
  return request({
    url: '/edu/quiz/user/list',
    method: 'get',
    params
  })
}

/**
 * Get question details
 */
export function getQuizDetail(id) {
  return request({
    url: '/edu/quiz/detail/' + id,
    method: 'get'
  })
}

/**
 * Submit answer
 */
export function submitAnswer(data) {
  return request({
    url: '/edu/quiz/submit',
    method: 'post',
    data
  })
}

/**
 * Get answer records
 */
export function getQuizRecords(params) {
  return request({
    url: '/edu/quiz/records',
    method: 'get',
    params
  })
}

/**
 * Get answer statistics
 */
export function getQuizStats() {
  return request({
    url: '/edu/quiz/stats',
    method: 'get'
  })
}

/**
 * AI Guided explanation
 */
export function aiExplain(data) {
  return request({
    url: '/edu/quiz/ai-explain',
    method: 'post',
    data
  })
}
