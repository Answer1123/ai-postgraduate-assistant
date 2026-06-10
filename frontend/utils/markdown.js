/**
 * 轻量级 Markdown 转 HTML（适配微信 rich-text）
 * 支持：段落、粗体、行内代码、列表、换行符转义
 */
function mdToHtml(text) {
  if (!text) return ''

  // Step 0: 处理字面 \n（后端 JSON 提取时保留的转义反斜杠）→ 真实换行
  let html = text
    .replace(/\\n/g, '\n')
    .replace(/\\t/g, '  ')

  // Step 1: 保护 markdown 语法 → 占位符
  const bolds = []
  const codes = []
  html = html
    .replace(/\*\*(.+?)\*\*/g, (_, c) => { bolds.push(c); return '\x00B' + (bolds.length - 1) + '\x00' })
    .replace(/`(.+?)`/g, (_, c) => { codes.push(c); return '\x00C' + (codes.length - 1) + '\x00' })

  // Step 2: 转义 HTML 特殊字符
  html = html
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')

  // Step 3: 恢复粗体和代码
  bolds.forEach((c, i) => { html = html.replace('\x00B' + i + '\x00', '<strong>' + c + '</strong>') })
  codes.forEach((c, i) => { html = html.replace('\x00C' + i + '\x00', '<code style="background:#eee;padding:2rpx 6rpx;border-radius:4rpx;font-size:0.9em;">' + c + '</code>') })

  // Step 4: 处理换行、列表和段落
  html = html
    // 列表项：行首的 - 或 * 或 数字. → 添加缩进
    .replace(/^[\s]*[-*]\s+/gm, '&emsp;• ')
    .replace(/^[\s]*(\d+)[.、]\s+/gm, '&emsp;$1. ')

  // 按连续换行分割段落
  const paragraphs = html
    .replace(/\n\n+/g, '\x00P\x00')
    .replace(/\n/g, '<br/>')
    .split('\x00P\x00')
    .filter(p => p.trim())

  if (paragraphs.length === 0) return ''

  return paragraphs.map(p =>
    '<p style="margin:0 0 16rpx 0;line-height:1.8;font-size:26rpx;color:#444;">' + p + '</p>'
  ).join('')
}

module.exports = { mdToHtml }
