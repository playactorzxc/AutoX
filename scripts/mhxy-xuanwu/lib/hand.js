/**
 * 手：点击（带抖动与随机延时）/ 连点 / 按名字点固定点
 * dryRun 时只打印不点，用于首跑校验锚点。
 */
const config = require('../config.js')
const eye = require('./eye.js')
const Log = require('./log.js')

function rand(a, b) { return a + Math.round(Math.random() * (b - a)) }
function jitter(v) { return v + Math.round((Math.random() * 2 - 1) * config.tapJitter) }

// 自动寻路期间禁止点击的截止时间戳
let quietUntil = 0

/**
 * 从现在起 ms 毫秒内禁止任何点击。
 *
 * 触发自动寻路后必须调用：那一刻点任何地方（哪怕落在看起来"空白"的世界里）都会让角色
 * 停止寻路、原地站住，然后脚本还以为在跑，下一轮又点任务栏重来。
 * 更糟的是乱点还可能顺手点出别的弹窗 —— 实测 18:31 那一下点出「帮派响应」，
 * 它的 ✕ 盖住了活动面板的 ✕，后面整轮都卡在「弹窗关不掉」。
 */
function lockout(ms) {
  const t = Date.now() + (ms || 0)
  if (t > quietUntil) quietUntil = t
  if (ms > 0) Log.i('寻路保护：接下来 ' + Math.round(ms / 1000) + 's 不点任何地方')
}

/** 离解锁还剩多少毫秒 */
function quietLeft() {
  return Math.max(0, quietUntil - Date.now())
}

/**
 * 提前解除寻路保护（2026-12-25 加，给「摄妖香」过期弹窗点「使用」用）。
 * 弹窗是 UI 层，点它自己的「使用」按钮不会当点到地面打断寻路；
 * 调用方点完按原截止时间把剩余保护还回去（见 main.js handleIncensePopup）。
 */
function clearLockout() {
  quietUntil = 0
}

function tap(x, y, why) {
  const px = Math.round(x)
  const py = Math.round(y)
  const left = quietLeft()
  if (left > 0) {
    // 不等待也不硬点：直接放弃这一下。调用方要么本来就不该在这时候点，
    // 要么会自己重试（acceptTask/openActivity 都是循环重试）。
    Log.w('寻路保护中，跳过点击 ' + (why || '') + '（还剩 ' + Math.ceil(left / 1000) + 's）@' + px + ',' + py)
    return false
  }
  if (config.dryRun) {
    Log.w('[dry] 点 ' + px + ',' + py + ' ← ' + (why || ''))
    return true
  }
  click(jitter(px), jitter(py))
  sleep(rand(config.delays.afterTap[0], config.delays.afterTap[1]))
  if (why) Log.i('点 ' + why + ' @' + px + ',' + py)
  return true
}

/** 点一个识别到的文字条目（点中心） */
function tapItem(item, why) {
  tap(item.cx, item.cy, why || item.text)
}

/** 点 config.points 里的固定点（自动换算分辨率）；返回是否真的点下去了 */
function tapPoint(name, why) {
  const p = config.points[name]
  if (!p) throw new Error('未定义的固定点: ' + name)
  return tap(Math.round(p[0] * eye.sx()), Math.round(p[1] * eye.sy()), why || name)
}

/** 连点两次关结算/对话，间隔 800ms */
function tapTwice(why) {
  tapPoint('safeTap', (why || '连点') + ' 第1次')
  sleep(800)
  tapPoint('safeTap', (why || '连点') + ' 第2次')
}

module.exports = {
  tap: tap,
  tapItem: tapItem,
  tapPoint: tapPoint,
  tapTwice: tapTwice,
  lockout: lockout,
  quietLeft: quietLeft,
  clearLockout: clearLockout,
  rand: rand
}
