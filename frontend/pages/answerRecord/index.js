const api = require('../../utils/api')

Page({
  data: {
    list: []
  },

  onShow() {
    this.loadList()
  },

  loadList() {
    api.getAnswerHistory().then(res => {
      const list = (res.data || []).map(item => {
        item.scoreLabel = (item.score || 0) >= 60 ? 'pass' : 'fail'
        return item
      })
      this.setData({ list })
    }).catch(() => {})
  },

  viewDetail(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: `/pages/answerRecord/detail?id=${id}` })
  },

  deleteRecord(e) {
    const id = e.currentTarget.dataset.id
    wx.showModal({
      title: '提示',
      content: '确认删除这条答题记录？',
      success: (r) => {
        if (r.confirm) {
          api.deleteAnswerRecord({ id }).then(() => {
            wx.showToast({ title: '已删除' })
            this.loadList()
          }).catch(() => {})
        }
      }
    })
  }
})
