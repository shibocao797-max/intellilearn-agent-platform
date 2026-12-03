import request from '@/utils/request'

/**
 * Get a learning overview
 */
export function getReportSummary() {
  return request({
    url: '/edu/report/summary',
    method: 'get'
  })
}

/**
 * Get detailed report
 */
export function getReportDetailed() {
  return request({
    url: '/edu/report/detailed',
    method: 'get'
  })
}
