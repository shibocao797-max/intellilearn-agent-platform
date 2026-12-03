import request from '@/utils/request'

/**
 * Get the current user portrait
 */
export function getProfile() {
  return request({
    url: '/edu/profile',
    method: 'get'
  })
}

/**
 * Portrait details（Contains dimension analysis）
 */
export function getProfileDetail() {
  return request({
    url: '/edu/profile/detail',
    method: 'get'
  })
}
