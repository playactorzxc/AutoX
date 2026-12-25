/**
 * 手：点击（带抖动与随机延时）/ 按名字点固定点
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
 * 停止寻路、原地站住。实测玄武堂时乱点还会点出别的弹窗。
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
 * 提前解除寻路保护。
 * 用在「目的地对话/选项框已经弹出来」的时候：对话框出现就说明自动寻路已经走完这一段，
 * 这时候点选项不会打断寻路，再傻等 42s 反而可能让框自己消失（2026-12-21 实测）。
 */
function clearLockout() {
  quietUntil = 0
}

function tap(x, y, why) {
  const px = Math.round(x)
  const py = Math.round(y)
  const left = quietLeft()
  if (left > 0) {
    Log.w('寻路保护中，跳过点击 ' + (why || '') + '（还剩 ' + Math.ceil(left / 1000) + 's）@' + px + ',' + py)
    return false
  }
  // 前台保护（2026-12-22 19:47 踩坑：微信在前台时脚本拿微信画面误判「战斗中」，还在微信上点了一下）：
  // 前台既不是游戏也不是 systemui（toast/悬浮窗）时，绝不点击；取不到包名（null）时按旧行为放行。
  try {
    let pkg = currentPackage()
    if (pkg && pkg !== config.gamePkg && pkg !== 'com.android.systemui') {
      Log.w('前台是 ' + pkg + '（不是游戏），跳过点击 ' + (why || '') + ' @' + px + ',' + py)
      return false
    }
  } catch (e0) {}
  if (config.dryRun) {
    Log.w('[dry] 点 ' + px + ',' + py + ' ← ' + (why || ''))
    return true
  }
  click(jitter(px), jitter(py))
  sleep(rand(config.delays.afterTap[0], config.delays.afterTap[1]))
  if (why) Log.i('点 ' + why + ' @' + px + ',' + py)
  return true
}

/** 点 config.points 里的固定点（自动换算分辨率）；返回是否真的点下去了 */
function tapPoint(name, why) {
  const p = config.points[name]
  if (!p) throw new Error('未定义的固定点: ' + name)
  return tap(Math.round(p[0] * eye.sx()), Math.round(p[1] * eye.sy()), why || name)
}

module.exports = {
  tap: tap,
  tapPoint: tapPoint,
  lockout: lockout,
  clearLockout: clearLockout,
  quietLeft: quietLeft,
  rand: rand
}
