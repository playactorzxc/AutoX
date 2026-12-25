/**
 * 眼睛：截图（带帧缓存）/ 同帧多点取色 / 区域内颜色墨水占比 / 白字暗底占比
 *
 * 关键约定：
 * - 所有 region 都按 config.base（1920x889）写，这里统一换算成实机像素。
 * - 同一帧缓存 250ms：一步之内连续判断多个探针时不会各截一张图，
 *   避免「一个点读到开、一个点读到关」这种自相矛盾。
 * - 不用 OCR：paddle 在 execScriptFile 启动的引擎里读不出文字（沿用玄武堂实测结论）。
 */
const config = require('../config.js')

let frame = null
let frameAt = 0
const screen = { w: 0, h: 0, sx: 1, sy: 1 }

function shot(force) {
  const now = Date.now()
  if (!force && frame && now - frameAt < 250) return frame
  const prev = frame
  const img = captureScreen()
  if (!img) throw new Error('截图返回空，检查截图权限或游戏是否在前台')
  frame = img
  frameAt = now
  // 主动回收上一帧（2026-12-22 实机踩坑：不回收时每帧新增 2720x1260 Bitmap(13.7MB)
  // + matchTemplate 生成的 OpenCV Mat，46s 约 220 帧把 AutoX 进程 PSS 撑到 4.7GB，
  // 随后来华为 iAware 清理被杀进程）。
  // 安全条件：只有 prev !== img 才回收——ScreenCapturer.captureImageWrapper() 在拿不到
  // 新帧（屏幕静止/连拍）时会原样返回内部缓存的同一个 ImageWrapper，同一对象绝不能回收，
  // 否则后续 images.pixel 会抛 "image has been recycled"。
  // 若真拿到的是新对象，说明缓存已指向新帧，旧 wrapper 不再被 ScreenCapturer 引用，回收安全。
  if (prev && prev !== img) {
    try { prev.recycle() } catch (e0) {}
  }
  return frame
}

function init() {
  const img = shot(true)
  screen.w = img.getWidth()
  screen.h = img.getHeight()
  screen.sx = screen.w / config.base.w
  screen.sy = screen.h / config.base.h
  if (screen.h > screen.w) {
    throw new Error('截图是竖屏 ' + screen.w + 'x' + screen.h + '，游戏是横屏，必须用 requestScreenCapture(true)')
  }
}

function sx() { return screen.sx }
function sy() { return screen.sy }
function size() { return { w: screen.w, h: screen.h } }

function toScreen(region) {
  const x = Math.max(0, Math.round(region[0] * screen.sx))
  const y = Math.max(0, Math.round(region[1] * screen.sy))
  const w = Math.max(2, Math.min(Math.round(region[2] * screen.sx), screen.w - x))
  const h = Math.max(2, Math.min(Math.round(region[3] * screen.sy), screen.h - y))
  return [x, y, w, h]
}

/** 取某个「基准坐标」处的颜色（用于颜色探针）；force=true 时强制重截一张 */
function rgbAt(bp, force) {
  const x = Math.round(bp[0] * screen.sx)
  const y = Math.round(bp[1] * screen.sy)
  const c = images.pixel(shot(!!force), x, y)
  return { r: (c >> 16) & 0xff, g: (c >> 8) & 0xff, b: c & 0xff }
}

/**
 * 从【同一帧】读多个基准点的颜色，返回和 basePoints 等长的数组。
 *
 * 为什么必须同帧：面板开着/关着的画面变化很快，两个点如果各截一张图，
 * 就可能一个读到「开」、一个读到「关」，判据自相矛盾。
 */
function rgbSample(basePoints, force) {
  const img = shot(!!force)
  const out = []
  for (let i = 0; i < basePoints.length; i++) {
    // 循环体内不能用 const：Rhino 1.7.14 的 const 只在第一次赋值生效，
    // 后续迭代会一直停留在第一个点的坐标/颜色上（用 let 正常）。
    let x = Math.round(basePoints[i][0] * screen.sx)
    let y = Math.round(basePoints[i][1] * screen.sy)
    let c = images.pixel(img, x, y)
    out.push({ r: (c >> 16) & 0xff, g: (c >> 8) & 0xff, b: c & 0xff })
  }
  return out
}

/** 轮询某个条件，成立返回 true（异常吞成 false，截图通道错误请调用方另外强采一次） */
function waitCond(fn, timeout, interval) {
  const end = Date.now() + (timeout || 5000)
  const gap = interval || 400
  do {
    let ok = false
    try { ok = !!fn() } catch (e) { ok = false }
    if (ok) return true
    sleep(gap)
  } while (Date.now() < end)
  return false
}

/**
 * 区域内某种颜色「墨水」的占比。
 *
 * kind = 'red'   ：红字/红底的红色（r>=90, r-g>=35, r-b>=35）
 * kind = 'green' ：绿色任务标题的绿色（g>=95, g-r>=25, g-b>=15）
 *
 * 门槛取的是「有颜色偏向」而不是固定亮度，所以对话压暗时仍然成立，
 * 不会被压暗骗成「没任务」。另外用 stepBase=2 采样，与参考截图复算口径一致。
 */
function colorInkRatio(region, kind, stepBase, force) {
  const r = toScreen(region)
  const img = shot(!!force)
  const stepX = Math.max(2, Math.round((stepBase || 2) * screen.sx))
  const stepY = Math.max(2, Math.round((stepBase || 2) * screen.sy))
  let sampled = 0
  let ink = 0
  let y, x, c, rr, gg, bb
  for (y = r[1]; y < r[1] + r[3]; y += stepY) {
    for (x = r[0]; x < r[0] + r[2]; x += stepX) {
      c = images.pixel(img, x, y)
      rr = (c >> 16) & 0xff
      gg = (c >> 8) & 0xff
      bb = c & 0xff
      sampled++
      if (kind === 'red') {
        if (rr >= 90 && (rr - gg) >= 35 && (rr - bb) >= 35) ink++
      } else if (kind === 'green') {
        if (gg >= 95 && (gg - rr) >= 25 && (gg - bb) >= 15) ink++
      }
    }
  }
  return sampled ? ink / sampled : 0
}

function redRatio(region, stepBase, force) {
  return colorInkRatio(region, 'red', stepBase, force)
}

/**
 * 在 region 里找红色文字像素的包围盒，返回全屏坐标的中心点（可直接 hand.tap）；找不到返回 null。
 * 阈值比 redRatio 更严一点（r>=120 且明显偏红），用来定位任务描述里的红字
 * （地名+坐标 / 鬼名），点它触发客户端自动寻路。
 */
function redBox(region, force) {
  var r = toScreen(region)
  var img = shot(!!force)
  var stepX = Math.max(2, Math.round(2 * screen.sx))
  var stepY = Math.max(2, Math.round(2 * screen.sy))
  var minX = -1, maxX = -1, minY = -1, maxY = -1, cnt = 0, sumX = 0, sumY = 0
  var y, x, c, rr, gg, bb
  for (y = r[1]; y < r[1] + r[3]; y += stepY) {
    for (x = r[0]; x < r[0] + r[2]; x += stepX) {
      c = images.pixel(img, x, y)
      rr = (c >> 16) & 0xff
      gg = (c >> 8) & 0xff
      bb = c & 0xff
      if (rr >= 120 && (rr - gg) >= 60 && (rr - bb) >= 60 && gg <= 110) {
        cnt++
        sumX += x
        sumY += y
        if (minX < 0 || x < minX) minX = x
        if (x > maxX) maxX = x
        if (minY < 0 || y < minY) minY = y
        if (y > maxY) maxY = y
      }
    }
  }
  if (cnt < 8) return null
  return {
    cx: Math.round(sumX / cnt),
    cy: Math.round(sumY / cnt),
    n: cnt,
    x0: minX,
    x1: maxX,
    y0: minY,
    y1: maxY
  }
}

function greenRatio(region, stepBase, force) {
  return colorInkRatio(region, 'green', stepBase, force)
}

/**
 * 区域内「白色文字」像素占比（r,g,b 都 >= 200），与 xuanwu eye.js 同口径。
 * 给战斗回合牌判据用（白字「第 N 回合」）。
 */
function whiteInk(region) {
  const r = toScreen(region)
  const img = shot(false)
  const step = Math.max(2, Math.round(2 * screen.sx))
  let sampled = 0
  let white = 0
  var y, x, c, rr, gg, bb
  for (y = r[1]; y < r[1] + r[3]; y += step) {
    for (x = r[0]; x < r[0] + r[2]; x += step) {
      c = images.pixel(img, x, y)
      rr = (c >> 16) & 0xff
      gg = (c >> 8) & 0xff
      bb = c & 0xff
      sampled++
      if (rr >= 200 && gg >= 200 && bb >= 200) white++
    }
  }
  return sampled ? white / sampled : 0
}

/**
 * 区域内「暗像素」占比：三通道和 <= maxSum 的采样点比例。
 * 给战斗回合牌判据用（牌底实机三通道和约 129，白字和约 700，分得很开）。
 */
function darkInk(region, maxSum) {
  const r = toScreen(region)
  const img = shot(false)
  const step = Math.max(2, Math.round(2 * screen.sx))
  const lim = (maxSum === undefined || maxSum === null) ? 150 : maxSum
  var y, x, c, n, dark
  n = 0
  dark = 0
  for (y = r[1]; y < r[1] + r[3]; y += step) {
    for (x = r[0]; x < r[0] + r[2]; x += step) {
      c = images.pixel(img, x, y)
      n++
      if (((c >> 16) & 0xff) + ((c >> 8) & 0xff) + (c & 0xff) <= lim) dark++
    }
  }
  return n ? dark / n : 0
}

function release() {
  // 同样不 recycle：那是 ScreenCapturer 的缓存对象，丢引用即可
  frame = null
  frameAt = 0
}

module.exports = {
  init: init,
  shot: shot,
  rgbAt: rgbAt,
  rgbSample: rgbSample,
  waitCond: waitCond,
  redRatio: redRatio,
  greenRatio: greenRatio,
  redBox: redBox,
  whiteInk: whiteInk,
  darkInk: darkInk,
  sx: sx,
  sy: sy,
  size: size,
  toScreen: toScreen,
  release: release
}
