const api = require('../../utils/api')
const { mdToHtml } = require('../../utils/markdown')
const SUBJECTS = ['数学', '英语', '政治', '408']

Page({
  data: {
    subjectIndex: 0,
    loading: false,
    result: null,
    analysisHtml: '',
    history: [],
    historyDetail: null,
    historyDetailHtml: '',
    subjects: SUBJECTS
  },

  onShow() {
    this.loadHistory()
  },

  onSubjectChange(e) {
    this.setData({ subjectIndex: e.detail.value, result: null, analysisHtml: '' })
  },

  loadHistory() {
    api.getDiagnosisHistory().then(res => {
      this.setData({ history: res.data || [] })
    }).catch(() => {})
  },

  // 点击历史记录查看详情
  viewHistory(e) {
    const idx = e.currentTarget.dataset.index
    const item = this.data.history[idx]
    if (!item) return
    const analysisHtml = mdToHtml(item.analysis || '暂无详细分析内容')
    this.setData({
      historyDetail: item,
      historyDetailHtml: analysisHtml
    })
  },

  closeHistoryDetail() {
    this.setData({ historyDetail: null, historyDetailHtml: '' })
  },

  startDiagnose() {
    this.setData({ loading: true, result: null, analysisHtml: '' })
    const subject = SUBJECTS[this.data.subjectIndex]
    api.diagnose({ subject }).then(res => {
      this.setData({ loading: false })
      const data = res.data
      data.weakList = data.weakPoints ? data.weakPoints.split(',') : []
      // markdown 转 HTML
      const analysisHtml = mdToHtml(data.analysis || '')
      this.setData({ result: data, analysisHtml })
      wx.showToast({ title: '诊断完成' })
      this.loadHistory()
    }).catch(err => {
      this.setData({ loading: false })
      wx.showToast({ title: err.message || '诊断失败', icon: 'none' })
    })
  }
})
