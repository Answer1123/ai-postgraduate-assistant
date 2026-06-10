const api = require('../../utils/api')

Page({
  data: {
    loggedIn: false,
    nickname: '考研人',
    stats: {
      errorCount: 0,
      paperCount: 0,
      answerCount: 0
    }
  },

  onShow() {
    this.checkAuth()
  },

  checkAuth() {
    const token = wx.getStorageSync('token')
    if (token) {
      this.setData({ loggedIn: true })
      this.loadUserInfo()
      this.loadStats()
    } else {
      this.setData({ loggedIn: false, nickname: '考研人' })
    }
  },

  loadUserInfo() {
    const app = getApp()
    const userInfo = app.globalData.userInfo || wx.getStorageSync('userInfo')
    if (userInfo) {
      this.setData({ nickname: userInfo.nickname || '考研人' })
    }
  },

  loadStats() {
    api.getErrorList().then(res => {
      const list = res.data || []
      this.setData({ 'stats.errorCount': list.length })
    }).catch(() => {})
    api.getPaperList().then(res => {
      const list = res.data || []
      this.setData({ 'stats.paperCount': list.length })
    }).catch(() => {})
    api.getAnswerHistory().then(res => {
      const list = res.data || []
      this.setData({ 'stats.answerCount': list.length })
    }).catch(() => {})
  },

  goToLogin() {
    wx.navigateTo({ url: '/pages/login/login' })
  },

  goTo(e) {
    const page = e.currentTarget.dataset.page
    const tabPages = ['errorQuestion']
    if (tabPages.includes(page)) {
      wx.switchTab({ url: `/pages/${page}/index` })
    } else {
      wx.navigateTo({ url: `/pages/${page}/index` })
    }
  }
})
