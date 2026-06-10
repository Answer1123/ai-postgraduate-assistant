const api = require('../../utils/api')

Page({
  handleLogin() {
    wx.showLoading({ title: '登录中' })
    wx.login({
      success: (res) => {
        if (res.code) {
          api.login({ code: res.code }).then(result => {
            wx.hideLoading()
            const data = result.data
            wx.setStorageSync('token', data.token)
            wx.setStorageSync('userId', data.userId)
            wx.setStorageSync('userInfo', {
              nickname: data.nickname,
              avatar: data.avatar
            })
            getApp().globalData.token = data.token
            getApp().globalData.userId = data.userId
            getApp().globalData.userInfo = {
              nickname: data.nickname,
              avatar: data.avatar
            }
            wx.reLaunch({ url: '/pages/index/index' })
          }).catch(err => {
            wx.hideLoading()
            wx.showToast({ title: err.message || '登录失败', icon: 'none' })
          })
        } else {
          wx.hideLoading()
          wx.showToast({ title: '获取登录信息失败', icon: 'none' })
        }
      },
      fail: () => {
        wx.hideLoading()
        wx.showToast({ title: '登录失败', icon: 'none' })
      }
    })
  }
})
