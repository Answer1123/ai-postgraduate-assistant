/**
 * 后端 API 基础地址
 * - 微信开发者工具调试：http://localhost:8080
 * - 真机调试/手机预览：改为电脑的局域网 IP 地址，例如 http://192.168.1.100:8080
 *   手机和电脑需连接同一 WiFi 网络
 */
// const BASE_URL = 'http://localhost:8080'
const BASE_URL = 'http://172.20.10.4:8080'


function request(method, url, data) {
  return new Promise((resolve, reject) => {
    const token = wx.getStorageSync('token')
    const header = { 'Content-Type': 'application/json' }
    if (token) {
      header['token'] = token
    }
    wx.request({
      url: BASE_URL + url,
      method: method,
      data: data,
      header: header,
      timeout: 30000,
      success(res) {
        const body = res.data || {}
        // 业务层错误（code !== 200），统一 reject
        if (body.code !== 200) {
          if (body.code === 401) {
            wx.removeStorageSync('token')
            wx.removeStorageSync('userId')
            wx.removeStorageSync('userInfo')
            wx.reLaunch({ url: '/pages/login/login' })
          }
          reject(new Error(body.msg || '请求失败'))
          return
        }
        // 业务成功
        resolve(body)
      },
      fail(err) {
        reject(new Error('网络异常：' + (err.errMsg || '无法连接服务器')))
      }
    })
  })
}

module.exports = {
  BASE_URL,
  // 用户认证
  login: (data) => request('POST', '/api/user/login', data),
  getUserInfo: () => request('GET', '/api/user/info'),
  logout: () => request('POST', '/api/user/logout'),
  updateUserInfo: (data) => request('PUT', '/api/user/update', data),

  // 错题管理
  addErrorQuestion: (data) => request('POST', '/api/error/add', data),
  getErrorList: () => request('GET', '/api/error/list'),
  deleteErrorQuestion: (data) => request('POST', '/api/error/delete', data),
  extractErrorQuestion: (filePath, subject, questionType) => {
    return new Promise((resolve, reject) => {
      const token = wx.getStorageSync('token') || ''
      wx.showLoading({ title: 'AI识别中...' })
      wx.uploadFile({
        url: BASE_URL + '/api/error/extract',
        filePath: filePath,
        name: 'file',
        formData: { subject, questionType },
        header: { token },
        success(res) {
          wx.hideLoading()
          try {
            const result = JSON.parse(res.data)
            if (result.code === 200) {
              resolve(result.data)
            } else if (result.code === 401) {
              wx.removeStorageSync('token')
              wx.removeStorageSync('userId')
              wx.removeStorageSync('userInfo')
              wx.reLaunch({ url: '/pages/login/login' })
              reject(new Error('未登录'))
            } else {
              reject(new Error(result.msg || '识别失败'))
            }
          } catch (e) {
            reject(new Error('响应解析失败'))
          }
        },
        fail(err) {
          wx.hideLoading()
          reject(new Error('网络异常：' + (err.errMsg || '上传失败')))
        }
      })
    })
  },
  updateErrorRemark: (data) => request('POST', '/api/error/updateRemark', data),

  // AI 诊断
  diagnose: (data) => request('POST', '/api/ai/diagnose', data),
  getDiagnosisHistory: () => request('GET', '/api/ai/diagnosis/history'),

  // 试题生成
  generatePaper: (data) => request('POST', '/api/ai/paper/generate', data),
  getPaperList: () => request('GET', '/api/ai/paper/list'),

  // 答题批改
  submitAnswer: (data) => request('POST', '/api/answer/submit', data),
  getAnswerHistory: () => request('GET', '/api/answer/history'),
  saveAnswerRecord: (data) => request('POST', '/api/answer/saveRecord', data),
  deleteAnswerRecord: (data) => request('POST', '/api/answer/delete', data)
}
