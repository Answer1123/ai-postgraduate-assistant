const api = require('../../utils/api')

Page({
  data: {
    record: {}
  },

  onLoad(options) {
    const id = options.id
    api.getAnswerHistory().then(res => {
      const list = res.data || []
      const record = list.find(item => item.id == id)
      if (record) {
        this.setData({ record })
      }
    })
  }
})
