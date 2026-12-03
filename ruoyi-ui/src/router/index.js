
import { t } from '@/locales'
import Vue from 'vue'
import Router from 'vue-router'

Vue.use(Router)

/* Layout */
import Layout from '@/layout'

/**
 * Note: Routing configuration items
 *
 * hidden: true                     // When setting true , the route will not appear in the sidebar. e.g. 401，login and other pages，Or as some edit pages/edit/1
 * alwaysShow: true                 // When you have a route below children The declared route is greater than 1 hours，will automatically become nested mode--Such as component page
 *                                  // When there is only one，will display that sub-route as the root route in the sidebar--Such as boot page
 *                                  // If you want to ignore the routing below children The number of declarations shows your root route
 *                                  // You can set alwaysShow: true，This way it will ignore the previously defined rules，Always display the root route
 * redirect: noRedirect             // When setting noRedirect , the route cannot be clicked in the breadcrumb navigation
 * name:'router-name'               // Set the name of the route，Must be filled in otherwise use<keep-alive>Various problems may arise when
 * query: '{"id": 1, "name": "ry"}' // Default passing parameters for access routes
 * roles: ['admin', 'common']       // Role permissions to access routing
 * permissions: ['a:a:a', 'b:b:b']  // Access menu permissions for routing
 * meta : {
    noCache: true                   // If set to true，will not be <keep-alive> cache(Default false)
    title: 'title'                  // Set the name of the route displayed in the sidebar and breadcrumbs
    icon: 'svg-name'                // Set the icon of this route，Corresponding path src/assets/icons/svg
    breadcrumb: false               // If set to false，will not be in breadcrumb Shown in breadcrumbs
    activeMenu: '/system/user'      // When the route sets this attribute，will highlight the corresponding sidebar。
  }
 */

// Public route
export const constantRoutes = [
  {
    path: '/redirect',
    component: Layout,
    hidden: true,
    children: [
      {
        path: '/redirect/:path(.*)',
        component: () => import('@/views/redirect')
      }
    ]
  },
  {
    path: '/login',
    component: () => import('@/views/login'),
    hidden: true
  },
  {
    path: '/register',
    component: () => import('@/views/register'),
    hidden: true
  },
  {
    path: '/404',
    component: () => import('@/views/error/404'),
    hidden: true
  },
  {
    path: '/401',
    component: () => import('@/views/error/401'),
    hidden: true
  },
  {
    path: '',
    component: Layout,
    redirect: 'index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/index'),
        name: 'Index',
        meta: { title: t('Home page'), icon: 'dashboard', affix: true }
      }
    ]
  },
  {
    path: '/lock',
    component: () => import('@/views/lock'),
    hidden: true,
    meta: { title: t('Lock screen') }
  },
  {
    path: '/user',
    component: Layout,
    hidden: true,
    redirect: 'noredirect',
    children: [
      {
        path: 'profile',
        component: () => import('@/views/system/user/profile/index'),
        name: 'Profile',
        meta: { title: t('My account'), icon: 'user' }
      }
    ]
  }
]

// Dynamic routing，Dynamically load based on user permissions
export const dynamicRoutes = [
  {
    path: '/system/user-auth',
    component: Layout,
    hidden: true,
    permissions: ['system:user:edit'],
    children: [
      {
        path: 'role/:userId(\\d+)',
        component: () => import('@/views/system/user/authRole'),
        name: 'AuthRole',
        meta: { title: t('Assign roles'), activeMenu: '/system/user' }
      }
    ]
  },
  {
    path: '/system/role-auth',
    component: Layout,
    hidden: true,
    permissions: ['system:role:edit'],
    children: [
      {
        path: 'user/:roleId(\\d+)',
        component: () => import('@/views/system/role/authUser'),
        name: 'AuthUser',
        meta: { title: t('Assign users'), activeMenu: '/system/role' }
      }
    ]
  },
  {
    path: '/system/dict-data',
    component: Layout,
    hidden: true,
    permissions: ['system:dict:list'],
    children: [
      {
        path: 'index/:dictId(\\d+)',
        component: () => import('@/views/system/dict/data'),
        name: 'Data',
        meta: { title: t('Dictionary data'), activeMenu: '/system/dict' }
      }
    ]
  },
  {
    path: '/monitor/job-log',
    component: Layout,
    hidden: true,
    permissions: ['monitor:job:list'],
    children: [
      {
        path: 'index/:jobId(\\d+)',
        component: () => import('@/views/monitor/job/log'),
        name: 'JobLog',
        meta: { title: t('Scheduling log'), activeMenu: '/monitor/job' }
      }
    ]
  },
  {
    path: '/tool/gen-edit',
    component: Layout,
    hidden: true,
    permissions: ['tool:gen:edit'],
    children: [
      {
        path: 'index/:tableId(\\d+)',
        component: () => import('@/views/tool/gen/editTable'),
        name: 'GenEdit',
        meta: { title: t('Modify build configuration'), activeMenu: '/tool/gen' }
      }
    ]
  }
]

// Prevent routing errors from being reported by clicking multiple times in succession
let routerPush = Router.prototype.push
let routerReplace = Router.prototype.replace
// push
Router.prototype.push = function push(location) {
  return routerPush.call(this, location).catch(err => err)
}
// replace
Router.prototype.replace = function push(location) {
  return routerReplace.call(this, location).catch(err => err)
}

export default new Router({
  mode: 'history', // Remove url in#
  scrollBehavior: () => ({ y: 0 }),
  routes: constantRoutes
})
