const api = require('../../utils/api')
const SUBJECTS = ['数学', '英语', '政治', '408']
const TYPE_NAMES = ['选择题', '填空题', '解答题']

Page({
  data: {
    subjectIndex: 0,
    generating: false,
    // 题型配置
    typeConfigs: [
      { name: '选择题', count: 3, checked: true },
      { name: '填空题', count: 2, checked: true },
      { name: '解答题', count: 2, checked: true }
    ],
    subjects: SUBJECTS,
    // 生成的试题
    paper: null,       // { title, questions: [...] }
    // 列表
    list: []
  },

  onShow() {
    this.loadList()
  },

  onSubjectChange(e) {
    this.setData({ subjectIndex: e.detail.value, paper: null })
  },

  // ===== 题型多选 =====
  toggleType(e) {
    const idx = e.currentTarget.dataset.index
    const key = 'typeConfigs[' + idx + '].checked'
    this.setData({ [key]: !this.data.typeConfigs[idx].checked })
  },

  decreaseCount(e) {
    const idx = e.currentTarget.dataset.index
    const cfg = this.data.typeConfigs[idx]
    if (cfg.count > 0) {
      this.setData({ ['typeConfigs[' + idx + '].count']: cfg.count - 1 })
    }
  },

  increaseCount(e) {
    const idx = e.currentTarget.dataset.index
    const cfg = this.data.typeConfigs[idx]
    if (cfg.count < 10) {
      this.setData({ ['typeConfigs[' + idx + '].count']: cfg.count + 1 })
    }
  },

  // ===== 生成试题 =====
  generatePaper() {
    // 构建请求
    const questionTypes = {}
    let total = 0
    this.data.typeConfigs.forEach(cfg => {
      if (cfg.checked && cfg.count > 0) {
        questionTypes[cfg.name] = cfg.count
        total += cfg.count
      }
    })

    if (total === 0) {
      wx.showToast({ title: '请至少选择一种题型', icon: 'none' })
      return
    }

    this.setData({ generating: true, paper: null })
    const subject = SUBJECTS[this.data.subjectIndex]

    api.generatePaper({ subject, questionTypes }).then(res => {
      this.setData({ generating: false })
      wx.showToast({ title: '生成成功' })
      const paperId = res.data.paperId
      if (paperId) {
        wx.navigateTo({ url: '/pages/examPaper/detail?id=' + paperId })
      }
      this.loadList()
    }).catch(err => {
      this.setData({ generating: false })
      wx.showToast({ title: err.message || '生成失败', icon: 'none' })
    })
  },

  // ===== 列表 =====
  loadList() {
    api.getPaperList().then(res => {
      this.setData({ list: res.data || [] })
    }).catch(() => {})
  },

  viewPaper(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: `/pages/examPaper/detail?id=${id}` })
  }
})
