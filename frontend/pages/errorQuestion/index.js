const api = require('../../utils/api')

const SUBJECTS = ['数学', '英语', '政治', '408']
const QUESTION_TYPES = ['选择题', '填空题', '解答题']

Page({
  data: {
    // 表单
    imagePath: '',
    subjectIndex: 0,
    typeIndex: 0,
    remark: '',

    // AI 提取结果
    extracting: false,
    extracted: false,

    // 解析后的结构化内容
    material: '',           // 材料部分（可编辑）
    questions: [],          // [{index, content, wrongAnswer, correctAnswer, selected}]

    // 列表
    list: [],

    // 选项
    subjects: SUBJECTS,
    questionTypes: QUESTION_TYPES
  },

  onShow() {
    this.loadList()
  },

  // ========== 图片选择 ==========
  chooseImage() {
    this.setData({
      imagePath: '',
      extracted: false,
      material: '',
      questions: [],
      remark: ''
    })
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      sizeType: ['compressed'],
      success: (res) => {
        this.setData({ imagePath: res.tempFiles[0].tempFilePath })
      }
    })
  },

  // ========== 表单事件 ==========
  onSubjectChange(e) {
    this.setData({ subjectIndex: e.detail.value })
  },
  onTypeChange(e) {
    this.setData({ typeIndex: e.detail.value })
  },
  onRemarkInput(e) {
    this.setData({ remark: e.detail.value })
  },

  // ========== 材料编辑 ==========
  onMaterialInput(e) {
    this.setData({ material: e.detail.value })
  },

  // ========== 题目编辑 ==========
  onQuestionInput(e) {
    const idx = e.currentTarget.dataset.index
    const key = 'questions[' + idx + '].content'
    this.setData({ [key]: e.detail.value })
  },

  onWrongAnswerInput(e) {
    const idx = e.currentTarget.dataset.index
    const key = 'questions[' + idx + '].wrongAnswer'
    this.setData({ [key]: e.detail.value })
  },

  onCorrectAnswerInput(e) {
    const idx = e.currentTarget.dataset.index
    const key = 'questions[' + idx + '].correctAnswer'
    this.setData({ [key]: e.detail.value })
  },

  toggleQuestion(e) {
    const idx = e.currentTarget.dataset.index
    const key = 'questions[' + idx + '].selected'
    this.setData({ [key]: !this.data.questions[idx].selected })
  },

  // ========== AI 识别 ==========
  startExtract() {
    if (!this.data.imagePath) {
      wx.showToast({ title: '请先选择或拍摄图片', icon: 'none' })
      return
    }
    this.setData({ extracting: true, extracted: false })
    const subject = SUBJECTS[this.data.subjectIndex]
    const questionType = QUESTION_TYPES[this.data.typeIndex]
    api.extractErrorQuestion(this.data.imagePath, subject, questionType)
      .then(data => {
        const raw = data.content || ''
        this.parseAIResult(raw)
        this.setData({ extracting: false, extracted: true })
        wx.showToast({ title: '识别成功，请确认并编辑', icon: 'success' })
      })
      .catch(err => {
        this.setData({ extracting: false })
        wx.showToast({ title: err.message || '识别失败', icon: 'none' })
      })
  },

  // 解析 AI 返回的结构化内容
  parseAIResult(raw) {
    let material = ''
    let questions = []

    const lines = raw.split('\n')
    let currentSection = ''
    let currentContent = []
    const sections = []

    for (const line of lines) {
      const materialMatch = line.match(/^【材料】/)
      const questionMatch = line.match(/^【题目(\d+)】/)
      if (materialMatch) {
        if (currentSection) {
          sections.push({ type: currentSection, content: currentContent.join('\n').trim() })
        }
        currentSection = 'material'
        currentContent = []
      } else if (questionMatch) {
        if (currentSection) {
          sections.push({ type: currentSection, content: currentContent.join('\n').trim() })
        }
        currentSection = 'question_' + questionMatch[1]
        currentContent = []
      } else {
        currentContent.push(line)
      }
    }
    if (currentSection) {
      sections.push({ type: currentSection, content: currentContent.join('\n').trim() })
    }

    for (const sec of sections) {
      if (sec.type === 'material') {
        material = sec.content
      } else if (sec.type.startsWith('question_')) {
        const idx = parseInt(sec.type.split('_')[1])
        questions.push({
          index: idx,
          content: sec.content,
          wrongAnswer: '',
          correctAnswer: '',
          selected: true
        })
      }
    }

    if (questions.length === 0 && raw.trim()) {
      questions.push({ index: 1, content: raw.trim(), wrongAnswer: '', correctAnswer: '', selected: true })
    }

    this.setData({ material, questions })
  },

  // ========== 保存单道错题 ==========
  saveQuestion(e) {
    const idx = e.currentTarget.dataset.index
    const question = this.data.questions[idx]
    if (!question || !question.content.trim()) {
      wx.showToast({ title: '题目内容为空', icon: 'none' })
      return
    }

    // 组装最终内容：材料（如有）+ 当前题目
    let finalContent = ''
    if (this.data.material.trim()) {
      finalContent += '【材料】\n' + this.data.material.trim() + '\n\n'
    }
    finalContent += '【题目' + question.index + '】\n' + question.content.trim()

    wx.showLoading({ title: '保存中' })
    api.addErrorQuestion({
      content: finalContent,
      subject: SUBJECTS[this.data.subjectIndex],
      questionType: QUESTION_TYPES[this.data.typeIndex],
      wrongAnswer: question.wrongAnswer,
      correctAnswer: question.correctAnswer,
      remark: this.data.remark
    }).then(() => {
      wx.hideLoading()
      wx.showToast({ title: '已保存' })
      this.loadList()
      // 标记已保存
      const key = 'questions[' + idx + '].selected'
      this.setData({ [key]: false })
    }).catch(err => {
      wx.hideLoading()
      wx.showToast({ title: err.message || '保存失败', icon: 'none' })
    })
  },

  // ========== 清空重录 ==========
  resetForm() {
    this.setData({
      imagePath: '',
      extracted: false,
      material: '',
      questions: [],
      remark: ''
    })
  },

  // ========== 列表 ==========
  loadList() {
    api.getErrorList().then(res => {
      this.setData({ list: res.data || [] })
    }).catch(() => {})
  },

  deleteQuestion(e) {
    const id = e.currentTarget.dataset.id
    wx.showModal({
      title: '提示',
      content: '确认删除这条错题？',
      success: (r) => {
        if (r.confirm) {
          api.deleteErrorQuestion({ id }).then(() => {
            wx.showToast({ title: '已删除' })
            this.loadList()
          })
        }
      }
    })
  }
})
