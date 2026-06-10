const api = require('../../utils/api')
const BASE_URL = api.BASE_URL

Page({
  data: {
    nickname: '考研人',
    avatar: '/images/profile.png'  // 本地路径或临时文件路径
  },

  onShow() {
    this.loadUserInfo()
  },

  // 检查是否已登录，未登录跳转登录页
  checkLogin() {
    const token = wx.getStorageSync('token')
    if (!token) {
      wx.reLaunch({ url: '/pages/login/login' })
      return false
    }
    return true
  },

  // 将远程头像 URL 下载到本地临时文件并返回本地路径
  downloadAvatar(remoteUrl) {
    return new Promise((resolve) => {
      if (!remoteUrl || remoteUrl === '/images/profile.png') {
        resolve('/images/profile.png')
        return
      }
      // wx.downloadFile 在真机调试时与 wx.request 走同样的网络通道
      wx.downloadFile({
        url: remoteUrl,
        success: (res) => {
          if (res.statusCode === 200) {
            resolve(res.tempFilePath)  // 本地临时文件路径
          } else {
            resolve('/images/profile.png')
          }
        },
        fail: () => {
          resolve('/images/profile.png')
        }
      })
    })
  },

  // 把远程 url 转为完整的可请求地址
  buildAvatarUrl(avatarPath) {
    if (!avatarPath) return ''
    if (avatarPath.startsWith('http://') || avatarPath.startsWith('https://')) {
      return avatarPath
    }
    if (avatarPath.startsWith('/')) {
      return BASE_URL + avatarPath
    }
    return avatarPath
  },

  loadUserInfo() {
    if (!this.checkLogin()) return
    api.getUserInfo().then(res => {
      const u = res.data
      this.setData({
        nickname: u.nickname || '考研人',
        avatar: '/images/profile.png'
      })
      // 如果有头像，下载到本地再用本地路径展示
      if (u.avatar) {
        const remoteUrl = this.buildAvatarUrl(u.avatar)
        this.downloadAvatar(remoteUrl).then(localPath => {
          this.setData({ avatar: localPath })
          // 同步缓存（存本地路径，下次 onShow 直接用）
          const app = getApp()
          app.globalData.userInfo = { nickname: u.nickname, avatar: localPath }
          wx.setStorageSync('userInfo', { nickname: u.nickname, avatar: localPath })
        })
      }
    }).catch(() => {
      // fallback to cache
      const app = getApp()
      const userInfo = app.globalData.userInfo || wx.getStorageSync('userInfo')
      if (userInfo) {
        this.setData({
          nickname: userInfo.nickname || '考研人',
          avatar: userInfo.avatar || '/images/profile.png'
        })
      }
    })
  },

  // ---- 编辑昵称 ----
  editNickname() {
    if (!this.checkLogin()) return
    wx.showModal({
      title: '修改昵称',
      editable: true,
      placeholderText: '请输入新昵称',
      content: this.data.nickname === '考研人' ? '' : this.data.nickname,
      success: (res) => {
        if (res.confirm && res.content && res.content.trim()) {
          const nickname = res.content.trim()
          wx.showLoading({ title: '保存中' })
          api.updateUserInfo({ nickname }).then(result => {
            wx.hideLoading()
            this.setData({ nickname })
            const app = getApp()
            const info = app.globalData.userInfo || {}
            info.nickname = nickname
            app.globalData.userInfo = info
            wx.setStorageSync('userInfo', info)
            wx.showToast({ title: '昵称已更新' })
          }).catch(err => {
            wx.hideLoading()
            wx.showToast({ title: err.message || '更新失败', icon: 'none' })
          })
        }
      }
    })
  },

  // ---- 编辑头像 ----
  editAvatar() {
    if (!this.checkLogin()) return
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      sizeType: ['compressed'],
      success: (res) => {
        const tempFilePath = res.tempFiles[0].tempFilePath
        const token = wx.getStorageSync('token') || ''
        wx.showLoading({ title: '上传中' })
        wx.uploadFile({
          url: BASE_URL + '/api/user/avatar',
          filePath: tempFilePath,
          name: 'file',
          header: { token },
          success: (uploadRes) => {
            wx.hideLoading()
            try {
              const result = JSON.parse(uploadRes.data)
              if (result.code === 200) {
                // 上传成功后重新加载用户信息（自动下载新头像到本地）
                this.loadUserInfo()
                wx.showToast({ title: '头像已更新' })
              } else if (result.code === 401) {
                wx.removeStorageSync('token')
                wx.removeStorageSync('userId')
                wx.removeStorageSync('userInfo')
                wx.reLaunch({ url: '/pages/login/login' })
              } else {
                wx.showToast({ title: result.msg || '上传失败', icon: 'none' })
              }
            } catch (e) {
              wx.showToast({ title: '上传失败', icon: 'none' })
            }
          },
          fail: () => {
            wx.hideLoading()
            wx.showToast({ title: '网络异常', icon: 'none' })
          }
        })
      }
    })
  },

  goToErrorQuestion() {
    wx.switchTab({ url: '/pages/errorQuestion/index' })
  },

  goToDiagnosis() {
    wx.navigateTo({ url: '/pages/diagnosis/index' })
  },

  goToExamPaper() {
    wx.navigateTo({ url: '/pages/examPaper/index' })
  },

  goToAnswerRecord() {
    wx.navigateTo({ url: '/pages/answerRecord/index' })
  },

  handleLogout() {
    wx.showModal({
      title: '提示',
      content: '确认退出登录？',
      success: (res) => {
        if (res.confirm) {
          api.logout().catch(() => {})
          wx.removeStorageSync('token')
          wx.removeStorageSync('userId')
          wx.removeStorageSync('userInfo')
          getApp().globalData.token = ''
          getApp().globalData.userId = 0
          getApp().globalData.userInfo = null
          wx.reLaunch({ url: '/pages/login/login' })
        }
      }
    })
  }
})
