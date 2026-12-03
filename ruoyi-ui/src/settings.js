module.exports = {
  /**
   * Web page title
   */
  title: process.env.VUE_APP_TITLE,

  /**
   * Sidebar theme Dark theme theme-dark，Light theme theme-light
   */
  sideTheme: 'theme-dark',

  /**
   * System layout configuration
   */
  showSettings: true,

  /**
   * Menu navigation mode 1、Pure left 2、Mix（Left+top） 3、Pure top
   */
  navType: 1,

  /**
   * Whether to display tagsView
   */
  tagsView: true,

  /**
   * Persistence tab
   */
  tagsViewPersist: false,

  /**
   * Show tab icon
   */
  tagsIcon: false,

  /**
   * Tab style：card Card（Default）、chrome Google Chrome style
   */
  tagsViewStyle: 'card',

  /**
   * Whether to fix the head
   */
  fixedHeader: true,

  /**
   * Whether to display logo
   */
  sidebarLogo: true,

  /**
   * Whether to display dynamic titles
   */
  dynamicTitle: false,

  /**
   * Whether to display the bottom copyright
   */
  footerVisible: false,

  /**
   * Copyright text content at the bottom
   */
  footerContent: '© 2026 IntelliLearn Agent Platform'
}
