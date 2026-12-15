/**
 * 日志：控制台 + 文件 + 悬浮窗状态条
 * 悬浮窗用 TextView 直接构造（不走 XML 字面量），没有权限时静默降级。
 */
const config = require('../config.js')

let tv = null
let win = null
let filePath = config.logDir + '/' + ts('date') + '.log'

function pad(n) { return n < 10 ? '0' + n : '' + n }

function ts(kind) {
  const d = new Date()
  const day = '' + d.getFullYear() + pad(d.getMonth() + 1) + pad(d.getDate())
  if (kind === 'date') return day
  return day + ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds())
}

function ensureFloaty() {
  if (!config.useFloaty || win) return
  try {
    tv = new android.widget.TextView(context)
    tv.setTextColor(colors.parseColor('#FFFFFF'))
    tv.setBackgroundColor(colors.parseColor('#99000000'))
    tv.setTextSize(11)
    tv.setPadding(16, 10, 16, 10)
    tv.setText('玄武堂：准备中')
    win = floaty.rawWindow(tv)
    win.setPosition(24, 180)
    win.setTouchable(false)
  } catch (e) {
    win = null
    tv = null
  }
}

function setStatus(text) {
  if (!tv) return
  try {
    ui.run(function () {
      tv.setText(text)
    })
  } catch (e) { /* 窗口已关闭 */ }
}

function write(level, msg) {
  const line = '[' + ts() + '] ' + level + ' ' + msg
  console.log(line)
  try {
    files.ensureDir(filePath)
    files.append(filePath, line + '\n')
  } catch (e) { /* 存储不可写时只走控制台 */ }
}

function i(msg) { write('I', msg); setStatus(stripFileMsg(msg)) }
function w(msg) { write('W', msg); setStatus('⚠ ' + stripFileMsg(msg)) }
function e(msg) { write('E', msg); setStatus('✗ ' + stripFileMsg(msg)) }

function stripFileMsg(msg) { return String(msg).length > 40 ? String(msg).slice(0, 40) + '…' : String(msg) }

function close() {
  try { win && win.close() } catch (e) {}
  tv = null
  win = null
}

module.exports = {
  init: ensureFloaty,
  i: i,
  w: w,
  e: e,
  status: setStatus,
  close: close,
  path: filePath
}
