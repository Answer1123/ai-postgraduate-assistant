const api = require('../../utils/api')

Page({
  data: {
    paperTitle: '',
    questions: [],
    submitted: false,
    correctCount: 0,
    wrongCount: 0,
    refCount: 0
  },

  onLoad(options) {
    const paperId = options.id
    this.setData({ paperId })
    this.loadPaper(paperId)
  },

  loadPaper(id) {
    api.getPaperList().then(res => {
      const list = res.data || []
      const paper = list.find(item => item.id == id)
      if (paper) {
        const questions = this.parsePaperContent(paper.content || '')
        this.setData({ paperTitle: paper.title || '考研试题', questions })
      }
    }).catch(() => {})
  },

  parsePaperContent(content) {
    try {
      let start = content.indexOf('{')
      let end = content.lastIndexOf('}')
      if (start >= 0 && end > start) {
        const parsed = JSON.parse(content.substring(start, end + 1))
        if (parsed.questions && Array.isArray(parsed.questions)) {
          return parsed.questions.map(q => ({
            ...q,
            typeClass: q.type === '填空题' ? 'fill' : q.type === '解答题' ? 'essay' : 'choice',
            userAnswer: '',
            result: '',
            labels: (q.options || []).map(() => '')
          }))
        }
      }
    } catch (e) {
      console.error('parse error', e)
    }
    return [{
      type: '题目', typeClass: 'choice', number: 1, content, options: [], answer: '',
      userAnswer: '', result: '', labels: []
    }]
  },

  computeLabels(questions, submitted) {
    return questions.map(q => ({
      ...q,
      labels: (q.options || []).map(opt => {
        if (!submitted) return ''
        if (q.answer === opt) return 'correct'
        if (q.userAnswer === opt && q.result === 'wrong') return 'wrong'
        return ''
      })
    }))
  },

  // 选择题 radio change
  onRadioChange(e) {
    if (this.data.submitted) return
    const idx = e.currentTarget.dataset.qidx
    this.setData({ ['questions[' + idx + '].userAnswer']: e.detail.value })
  },

  // 填空题/解答题输入
  onTextInput(e) {
    const idx = e.currentTarget.dataset.index
    this.setData({ ['questions[' + idx + '].userAnswer']: e.detail.value })
  },

  // 提交
  submitAll() {
    const questions = this.data.questions
    let emptyCount = 0
    questions.forEach(q => { if (!q.userAnswer.trim()) emptyCount++ })
    if (emptyCount > 0) {
      wx.showToast({ title: '还有 ' + emptyCount + ' 道题未作答', icon: 'none' })
      return
    }

    const graded = questions.map(q => {
      let result = ''
      if (q.type === '解答题') {
        result = '参考'
      } else {
        const extractLetter = (s) => {
          const m = s.trim().match(/^([A-Da-d])/)
          return m ? m[1].toUpperCase() : s.trim().toUpperCase()
        }
        result = extractLetter(q.userAnswer) === extractLetter(q.answer) ? 'correct' : 'wrong'
      }
      return { ...q, result }
    })

    let correctCount = 0, wrongCount = 0, refCount = 0
    graded.forEach(q => {
      if (q.result === 'correct') correctCount++
      else if (q.result === 'wrong') wrongCount++
      else if (q.result === '参考') refCount++
    })

    this.setData({ questions: this.computeLabels(graded, true), submitted: true, correctCount, wrongCount, refCount })
    wx.showToast({ title: '批改完成' })

    // 同步答题记录
    api.saveAnswerRecord({
      paperId: this.data.paperId,
      details: JSON.stringify(graded.map(q => ({
        type: q.type, number: q.number, content: q.content,
        userAnswer: q.userAnswer, answer: q.answer, result: q.result
      }))),
      correctCount, wrongCount, refCount
    }).catch(() => {})
  }
})
