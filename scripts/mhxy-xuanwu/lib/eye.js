/**
 * 眼睛：截图（带帧缓存）/ 区域 OCR / 红字定位 / 找色
 *
 * 关键约定：
 * - 所有 region 都按 config.base（1920x889）写，这里统一换算成实机像素。
 * - OCR 返回的 bounds 是相对裁图的，这里已经加回偏移，所以返回的是全屏坐标，可直接点。
 * - 同一帧缓存 250ms，一步之内多次识别不会重复截图。
 */
const config = require('../config.js')

let frame = null
let frameAt = 0
const screen = { w: 0, h: 0, sx: 1, sy: 1 }

function shot(force) {
  const now = Date.now()
  if (!force && frame && now - frameAt < 250) return frame
  // 【绝对不要 recycle】AutoX 的 ScreenCapturer 内部缓存同一个 ImageWrapper，
  // 把旧帧 recycle 掉之后，captureScreen() 再返回的就是那张废图，images.pixel() 会抛
  // "image has been recycled"；而 waitCond 把异常吞成 false，伪装成「判据不成立」。
  // 2026-12-15 玄武堂就是这么连挂两轮、还顶着「没等到对话」的假象的。
  // 旧帧只丢引用，交给 GC。
  frame = captureScreen()
  if (!frame) throw new Error('截图返回空，检查截图权限或游戏是否在前台')
  frameAt = now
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
  // 预热 OCR（首次推理要加载模型，先烧一次，避免第一步超时）
  try {
    const t = images.clip(frame, 0, 0, 32, 16)
    try { paddle.ocr(t) } catch (e) {}
    t.recycle()
  } catch (e) {}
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

/**
 * 区域 OCR，返回 [{text, conf, x, y, w, h, cx, cy}]，按从上到下排序，坐标已换算成全屏像素。
 */
function ocr(region) {
  const r = toScreen(region)
  const src = shot(false)
  const img = images.clip(src, r[0], r[1], r[2], r[3])
  let raw = []
  try {
    raw = paddle.ocr(img) || []
  } finally {
    try { img.recycle() } catch (e) {}
  }
  const list = []
  const seen = {}
  // Rhino 的 const 是函数作用域、只认第一次赋值：放在循环里会导致第 2 个结果起全部复用
  // 第 1 条的文本/坐标（去重 key 也永远相同）。一律改成函数顶部声明 + 循环内赋值。
  var it, b, text, item, key
  for (let i = 0; i < raw.length; i++) {
    it = raw[i]
    b = it.bounds
    if (!b) continue
    text = String(it.words || '').replace(/\s+/g, '')
    if (!text) continue
    item = {
      text: text,
      conf: it.confidence,
      x: r[0] + b.left,
      y: r[1] + b.top,
      w: b.width(),
      h: b.height()
    }
    item.cx = item.x + Math.round(item.w / 2)
    item.cy = item.y + Math.round(item.h / 2)
    // paddle 有时会对同一位置吐出重复结果，去个重
    key = text + '@' + item.x + ',' + item.y
    if (seen[key]) continue
    seen[key] = 1
    list.push(item)
  }
  list.sort(function (a, b) { return (a.y - b.y) || (a.x - b.x) })
  return list
}

function match(text, patterns) {
  for (let i = 0; i < patterns.length; i++) {
    if (text.indexOf(patterns[i]) >= 0) return true
  }
  return false
}

/** 在识别结果里找第一个命中的条目 */
function hit(list, patterns) {
  for (let i = 0; i < list.length; i++) {
    if (match(list[i].text, patterns)) return list[i]
  }
  return null
}

/** 直接按区域找文字，命中返回条目，否则 null */
function findText(region, patterns) {
  return hit(ocr(region), patterns)
}

/** 轮询等文字出现，返回条目或 null */
function waitText(region, patterns, timeout, interval) {
  const end = Date.now() + (timeout || 5000)
  const gap = interval || 800
  // 循环里的 const 在 Rhino 只赋值一次：第 1 次没等到，r 就永远是 null
  var r
  do {
    r = findText(region, patterns)
    if (r) return r
    sleep(gap)
  } while (Date.now() < end)
  return null
}

/** 等文字消失（比如弹窗关掉了） */
function waitGone(region, patterns, timeout, interval) {
  const end = Date.now() + (timeout || 5000)
  const gap = interval || 800
  do {
    if (!findText(region, patterns)) return true
    sleep(gap)
  } while (Date.now() < end)
  return false
}

/** 区域内红色像素占采样的比例 */
function redRatio(x, y, w, h) {
  const img = shot(false)
  const stepX = Math.max(2, Math.round(4 * screen.sx))
  const stepY = Math.max(2, Math.round(4 * screen.sy))
  let sampled = 0
  let red = 0
  var xx, yy, c, cr, cg, cb
  for (yy = y + 2; yy < y + h - 1; yy += stepY) {
    for (xx = x + 2; xx < x + w - 1; xx += stepX) {
      c = images.pixel(img, xx, yy)
      sampled++
      cr = (c >> 16) & 0xff
      cg = (c >> 8) & 0xff
      cb = c & 0xff
      if (cr >= 150 && cg <= 110 && cb <= 110 && cr - cg >= 60) red++
    }
  }
  return sampled ? red / sampled : 0
}

/**
 * 区域内「彩色文字」像素占比：绿字或红字都算。
 *
 * 用来判断任务栏里还挂不挂着任务：
 *   有任务 → 任务名是彩色（绿「守护兽训练」实测 0.067、红「帮派守护」0.074）；
 *   打完了 → 只剩白色「打开活动看看吧」，彩色占比掉到 0.00。
 * 白字、灰底、场景贴图都不计入，所以阈值可以压得很低。
 */
function colorInk(region) {
  const r = toScreen(region)
  const img = shot(false)
  const step = Math.max(2, Math.round(2 * screen.sx))
  let sampled = 0
  let ink = 0
  var y, x, c, rr, gg, bb
  for (y = r[1]; y < r[1] + r[3]; y += step) {
    for (x = r[0]; x < r[0] + r[2]; x += step) {
      c = images.pixel(img, x, y)
      rr = (c >> 16) & 0xff
      gg = (c >> 8) & 0xff
      bb = c & 0xff
      sampled++
      if ((gg - rr >= 30 && gg - bb >= 20 && gg >= 120) ||
          (rr - gg >= 50 && rr >= 130)) ink++
    }
  }
  return sampled ? ink / sampled : 0
}

/**
 * 找任务栏里第一条红字（= 可点击的自动寻路目标）。
 * 先 OCR 逐行验色，OCR 没切出来时退化成横带像素扫描取最上面一条。
 */
function findRedLine(region) {
  const list = ocr(region)
  var it
  for (let i = 0; i < list.length; i++) {
    it = list[i]
    if (it.w < 40 * screen.sx) continue
    if (redRatio(it.x, it.y, it.w, it.h) >= config.redRatioMin) return it
  }
  return findRedBand(region)
}

function findRedBand(region) {
  const r = toScreen(region)
  const img = shot(false)
  const stepX = Math.max(2, Math.round(3 * screen.sx))
  const stepY = Math.max(2, Math.round(3 * screen.sy))
  const bandH = Math.max(10, Math.round(18 * screen.sy))
  const minRed = 12
  var y0, yy, xx, c, rr, gg, bb
  for (y0 = r[1]; y0 + bandH <= r[1] + r[3]; y0 += Math.round(bandH / 2)) {
    let cnt = 0
    let sumX = 0
    for (yy = y0; yy < y0 + bandH; yy += stepY) {
      for (xx = r[0]; xx < r[0] + r[2]; xx += stepX) {
        c = images.pixel(img, xx, yy)
        rr = (c >> 16) & 0xff
        gg = (c >> 8) & 0xff
        bb = c & 0xff
        if (rr >= 150 && gg <= 110 && bb <= 110 && rr - gg >= 60) {
          cnt++
          sumX += xx
        }
      }
    }
    if (cnt >= minRed) {
      return { text: '(红字横带)', conf: 0, x: r[0], y: y0, w: r[2], h: bandH,
        cx: Math.round(sumX / cnt), cy: y0 + Math.round(bandH / 2) }
    }
  }
  return null
}

function waitRedLine(region, timeout, interval) {
  const end = Date.now() + (timeout || 10000)
  const gap = interval || 1200
  var r
  do {
    r = findRedLine(region)
    if (r) return r
    sleep(gap)
  } while (Date.now() < end)
  return null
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
 * 实测踩过：日志打印「弹窗已关闭（探针 195,209,252）」，探针值明明还是开着的淡紫。
 */
function rgbSample(basePoints, force) {
  const img = shot(!!force)
  const out = []
  // 这里原来在循环里 const x/y/c：Rhino 下从第 2 个点起读的还是第 1 个点的坐标，
  // 「同帧多点」直接失效。必须函数顶部声明。
  var x, y, c
  for (let i = 0; i < basePoints.length; i++) {
    x = Math.round(basePoints[i][0] * screen.sx)
    y = Math.round(basePoints[i][1] * screen.sy)
    c = images.pixel(img, x, y)
    out.push({ r: (c >> 16) & 0xff, g: (c >> 8) & 0xff, b: c & 0xff })
  }
  return out
}

/** 轮询某个条件，成立返回 true */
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
 * 在右半边找「青色对话按钮」条，返回最近的那一条的中心与包围盒；没找到返回 null。
 *
 * 两步走：
 *   1) 逐采样行统计青色像素，一行里横向跨度够宽、密度够高才算「按钮行」；
 *   2) 把连续的按钮行聚成一条按钮带，再按预期 y 取最近的一条。
 * 为什么不能只取「最上面一条」：对话框里「给我些任务」(px y 596~712) 和
 * 「我要取消任务」(px y 736~840) 只隔 24px，混成一团后算出的中心点会落在两个按钮中间，点空。
 *
 * 判定除颜色外还要求 B-G>=8 且 G-R>=20，用来排除左下角挂机条那排按钮 (68,78,82)。
 *
 * @param stepBase   采样步长（基准像素），12~16 即可
 * @param hintBaseY  预期按钮的基准 y（用来在多条带里挑最近的一条）
 * @param force      是否强制重截一张图
 */
function findTealBlock(stepBase, hintBaseY, force) {
  // 注意：AutoX 这份 Rhino 的 const/let 是「函数作用域」而不是块作用域，
  // 同一个函数里出现两次同名 const 会直接抛 "redeclaration of const"，
  // 所以这里全部用 var 并且只在函数开头声明一次。
  var img = shot(!!force)
  var t = config.probes.teal
  var tol = config.probes.tealTol
  var srch = config.dialogSearch
  var step = Math.max(4, Math.round((stepBase || 14) * screen.sx))
  var stepY = Math.max(4, Math.round((stepBase || 14) * screen.sy))
  var x0 = Math.max(0, Math.round(srch.x0 * screen.sx))
  var x1 = Math.min(screen.w - 1, Math.round(srch.x1 * screen.sx))
  var yStart = Math.round(screen.h * srch.y0)
  var yEnd = Math.round(screen.h * srch.y1)
  var minSpan = Math.round(config.tealMinSpan * screen.sx)
  var maxSpan = Math.round(config.tealMaxSpan * screen.sx)
  var minRowSpan = Math.round(config.tealMinRowSpan * screen.sx)
  // 按钮上压着一行白字，会把一行的青色切成几段短杠，所以允许跨越文字间隙；
  // 间隙上限取得比场景里零散贴图的间距小，噪点接不上来。
  var gapTol = Math.max(Math.round(step * 2.5), Math.round(config.tealGap * screen.sx))
  var rows = []
  var bands = []
  var good = []
  var y, x, i, c, rr, gg, bb, ok, span, whiteN, ww, cells, wA, wB
  var runS, runPrev, runN, bestS, bestE, bestN
  var cur, row, band, pick, hintY, best, d, j, cyA, cyB, dy, overlapX, narrowW, pairs

  // 1) 逐行统计：只取「最长的一段连续命中」，右侧场景零散贴图就不会拽偏中心点
  for (y = yStart; y < yEnd; y += stepY) {
    runS = -1
    runPrev = -1
    runN = 0
    bestS = -1
    bestE = -1
    bestN = 0
    for (x = x0; x < x1; x += step) {
      c = images.pixel(img, x, y)
      rr = (c >> 16) & 0xff
      gg = (c >> 8) & 0xff
      bb = c & 0xff
      ok = Math.abs(rr - t[0]) <= tol && Math.abs(gg - t[1]) <= tol && Math.abs(bb - t[2]) <= tol &&
        (bb - gg) >= 8 && (gg - rr) >= 20
      if (!ok) continue
      if (runS < 0 || (x - runPrev) > gapTol) {
        runS = x
        runN = 0
      }
      runPrev = x
      runN++
      if ((x - runS) > (bestE - bestS)) {
        bestS = runS
        bestE = x
        bestN = runN
      }
    }
    if (bestS < 0 || bestN < 4) continue
    span = bestE - bestS
    // 单行门槛很低：文字会把一行切短，整条带的宽度在后面统一判
    if (span < minRowSpan) continue
    // 按钮是整块纯色，密度低的一段多半是场景贴图
    if (bestN * step < span * config.tealDensity) continue
    rows.push({ y: y, n: bestN, minX: bestS, maxX: bestE })
  }
  if (!rows.length) return null

  // 2) 连续行聚类成按钮带（只允许相邻采样行，中间空一行就断开）
  cur = null
  for (i = 0; i < rows.length; i++) {
    row = rows[i]
    if (cur && (row.y - cur.y1) <= stepY * 1.2) {
      cur.y1 = row.y
      cur.n += row.n
      cur.rows++
      // 横向范围取整条带的并集：文字把某一行截短也不影响最终宽度和中心点
      if (row.minX < cur.bx0) cur.bx0 = row.minX
      if (row.maxX > cur.bx1) cur.bx1 = row.maxX
      if (row.n > cur.bestN) cur.bestN = row.n
    } else {
      cur = { y0: row.y, y1: row.y, n: row.n, rows: 1, bestN: row.n,
        bx0: row.minX, bx1: row.maxX }
      bands.push(cur)
    }
  }

  // 3) 只留够高、宽度在区间内、并且里面真有白字的带。
  //
  // 【白字必须细采样再数】原来在逐行扫描时顺手按 step(≈20px) 数白点：
  // 字的笔画才 4~6px 宽，隔 20px 采一次基本打不中，白点数全靠运气。
  // 2026-12-15 14:22 实测真对话：上条「给我些任务」白字占比 0.050、
  // 下条「我要取消任务」细采样 0.089，但旧算法只数到 0.0119 —— 刚好低于
  // 0.012 阈值把下条丢掉 → 成不了对 → 整屏返回 null → 日志「没等到对话」。
  // 现在统一按 band 的包围盒用 3px 基准步长细采样，两个真按钮都稳定在 5%~9%。
  for (i = 0; i < bands.length; i++) {
    band = bands[i]
    if (band.rows < config.tealMinRows) continue
    ww = band.bx1 - band.bx0
    if (ww < minSpan) continue
    if (ww > maxSpan) continue
    band.whiteRatio = whiteRatioIn(img, band.bx0, band.y0, band.bx1, band.y1)
    if (band.whiteRatio < config.tealWhiteMin) continue
    good.push(band)
  }
  if (!good.length) return null

  // 4) 必须是【两条】上下相邻的按钮。
  //
  // 真对话固定是「给我些任务」+「我要取消任务」两条。实测（2720x1260 真机截图）：
  //   上条 cy=655 x=2049..2509 宽 460，下条 cy=785 x=2049..2509 宽 460，中心间距 130px。
  // 而野外场景里的青色贴图通常是孤立一条 —— 只按单条判就会误点，
  // 这一点打在世界画面上会直接打断正在跑的自动寻路（实测 18:31：点完参加才 2 秒，
  // 对话根本还没弹，却扫出一条 640px 宽的假按钮，点下去寻路就断了）。
  var pairs = []
  for (i = 0; i < good.length; i++) {
    for (j = i + 1; j < good.length; j++) {
      var cyA = (good[i].y0 + good[i].y1) / 2
      var cyB = (good[j].y0 + good[j].y1) / 2
      var dy = Math.abs(cyB - cyA)
      var overlapX = Math.min(good[i].bx1, good[j].bx1) - Math.max(good[i].bx0, good[j].bx0)
      var narrowW = Math.min(good[i].bx1 - good[i].bx0, good[j].bx1 - good[j].bx0)
      wA = good[i].bx1 - good[i].bx0
      wB = good[j].bx1 - good[j].bx0
      if (dy < 55 * screen.sy || dy > 130 * screen.sy) continue
      if (overlapX < narrowW * 0.6) continue
      // 两条按钮是同一个模板，宽度必然一致；差太多说明其中一条是别的东西
      if (Math.abs(wA - wB) > 80 * screen.sx) continue
      pairs.push(cyA < cyB ? good[i] : good[j])
    }
  }
  if (!pairs.length) return null

  // 5) 有预期 y 就取最近的一条（=「给我些任务」），否则取最上面一条
  pick = pairs[0]
  if (hintBaseY) {
    hintY = hintBaseY * screen.sy
    best = 1e9
    for (i = 0; i < pairs.length; i++) {
      d = Math.abs((pairs[i].y0 + pairs[i].y1) / 2 - hintY)
      if (d < best) {
        best = d
        pick = pairs[i]
      }
    }
  }
  return {
    cx: Math.round((pick.bx0 + pick.bx1) / 2),
    cy: Math.round((pick.y0 + pick.y1) / 2),
    n: pick.bestN,
    w: Math.round(pick.whiteRatio * 1000) / 1000,
    x0: pick.bx0,
    x1: pick.bx1,
    y0: pick.y0,
    y1: pick.y1
  }
}

/**
 * 小范围细采样白字占比（给 findTealBlock 判「按钮上压着白字」用）。
 * 步长固定 3 基准像素（实机约 4px），字的笔画至少能采到几次，不会像粗采样那样靠运气。
 */
function whiteRatioIn(img, x0, y0, x1, y1) {
  var stepW = Math.max(2, Math.round(3 * screen.sx))
  var xx, yy, c, n, w
  n = 0
  w = 0
  for (yy = y0; yy <= y1; yy += stepW) {
    for (xx = x0; xx <= x1; xx += stepW) {
      c = images.pixel(img, xx, yy)
      if (((c >> 16) & 0xff) >= 200 && ((c >> 8) & 0xff) >= 200 && (c & 0xff) >= 200) w++
      n++
    }
  }
  return n ? w / n : 0
}

/**
 * 区域内白色文字像素占比。
 *
 * 配合 colorInk 用：任务栏「打完了」的时候不只是彩字没了，
 * 而是换成一行白色「打开活动看看吧」。
 * 只看彩字消失会被「寻路途中任务栏被遮住」骗到 —— 那时彩字也没了，
 * 但也不会出现这行白字。实测打完 white≈0.11，被遮挡时远低于此。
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
 * 区域内「暗像素」占比：亮度和 ≤ maxSum 的采样点比例。
 * 给战斗判据用（顶部回合牌底色实机和约 129，白字和约 700，分得很开）。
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

/**
 * 提示行用色：
 *   正常帧——纯黄 (253,253,1) / 纯白 (254,254,254)；
 *   压暗帧——整屏被对话/面板的半透明遮罩乘了约 0.5（实测白 254→135、黄 253→127），
 *           两种颜色都还在同一相对位置，只是亮度减半。
 */
function hintYellow(r, g, b, dim) {
  if (!dim) return r >= 200 && g >= 200 && b <= 90
  // 压暗版：r≈g 且远大于 b；|r-g|<=24 用来挡黄绿色背景（树叶实测 g-r 有 30~90）
  return r >= 85 && g >= 85 && Math.abs(r - g) <= 24 && b <= Math.min(r, g) * 0.35
}
function hintWhite(r, g, b, dim) {
  if (!dim) return r >= 200 && g >= 200 && b >= 200
  // 压暗版白字：灰白且不偏色（max-min<=24），阈值 90 留出 0.35~0.55 遮罩倍率的余量
  var mn = Math.min(Math.min(r, g), b)
  var mx = Math.max(Math.max(r, g), b)
  return mn >= 90 && mx - mn <= 24
}

/** hintRow 的一趟扫描（正常/压暗两套阈值共用）：找黄字块并验左右两侧是否都有白字 */
function hintScan(img, r, stepX, stepY, dim) {
  var rows = []
  var clusters = []
  var best = { hit: false, y: 0, wl: 0, wr: 0, dim: dim }
  var y, x, c, rr, gg, bb, cnt, xmin, xmax, i, cl, wl, wr, yy
  // 1) 逐行找黄字像素
  for (y = r[1]; y < r[1] + r[3]; y += stepY) {
    cnt = 0
    xmin = 999999
    xmax = -1
    for (x = r[0]; x < r[0] + r[2]; x += stepX) {
      c = images.pixel(img, x, y)
      rr = (c >> 16) & 0xff
      gg = (c >> 8) & 0xff
      bb = c & 0xff
      if (hintYellow(rr, gg, bb, dim)) {
        cnt++
        if (x < xmin) xmin = x
        if (x > xmax) xmax = x
      }
    }
    if (cnt >= config.hintYellowMin) rows.push([y, xmin, xmax])
  }
  // 2) 极近的黄字行并成一块（字块内部有断行，下划线又离字底几行）：
  //    簇结构 [x0, x1, y0, y1]，行间空隙 <= 8 实机像素算同一块
  for (i = 0; i < rows.length; i++) {
    if (clusters.length > 0 && rows[i][0] - clusters[clusters.length - 1][3] <= 8) {
      cl = clusters[clusters.length - 1]
      if (rows[i][1] < cl[0]) cl[0] = rows[i][1]
      if (rows[i][2] > cl[1]) cl[1] = rows[i][2]
      cl[3] = rows[i][0]
    } else {
      clusters.push([rows[i][1], rows[i][2], rows[i][0], rows[i][0]])
    }
  }
  // 3) 每块验「黄字左右两侧都有白字」
  for (i = 0; i < clusters.length; i++) {
    cl = clusters[i]
    wl = 0
    wr = 0
    for (yy = cl[2]; yy <= cl[3]; yy += stepY) {
      for (x = r[0]; x < r[0] + r[2]; x += stepX) {
        c = images.pixel(img, x, yy)
        if (hintWhite((c >> 16) & 0xff, (c >> 8) & 0xff, c & 0xff, dim)) {
          if (x < cl[0] - 4) wl++
          else if (x > cl[1] + 4) wr++
        }
      }
    }
    if (wl >= config.hintWhiteLeftMin && wr >= config.hintWhiteRightMin) {
      return { hit: true, y: Math.round((cl[2] + cl[3]) / 2), wl: wl, wr: wr, dim: dim }
    }
    if (wl + wr > best.wl + best.wr) {
      best = { hit: false, y: Math.round((cl[2] + cl[3]) / 2), wl: wl, wr: wr, dim: dim }
    }
  }
  return best
}

/**
 * 任务栏「打完提示行」检测：「打开活动看看吧」在不在。
 *
 * 【为什么不再用 textSpanRel】2026-12-15 实测两个方向都错：
 *   - 有任务的「采药探险」帧（nq3/nq4）文字行稀疏，只量到 78px < 100 → 被当成没任务，
 *     每轮接完任务都报「任务栏里没有任务，这次没接上」，三连败停脚本；
 *   - 只剩提示行的打完帧（m1/cur10/after_finish）半透明面板把场景亮点也算成文字，
 *     量到 144px > 100 → 被当成还有任务。
 * 提示行本身有很硬的签名：白「打开」+ 纯黄「活动」（实机 253,253,1，带下划线）+ 白「看看吧」。
 *   - 有任务的帧里任务名绿、地名红、正文白，整块没有纯黄；
 *   - 「剩余X分钟」的数字也是纯黄，但它左边只有「剩余」一个白词、右边没有任何白字，
 *     所以判据要求【黄字块左右两侧都有白字】，把它排除掉；
 *   - 带/不带摄妖香两种布局的提示行上下差约 90 实机像素，区域给足高度、不锚固定行。
 * 真机 16 帧复算（步长 x4 / y3 实机像素）：
 *   打完 7 帧：提示行黄块 y467~497 / x2305~2369，左白 39~46、右白 100~129 样本；
 *   有任务 6 帧：只有剩余分钟黄块（y350~374），右白恒为 0；
 *   被活动面板/战斗盖住的帧：没有任何黄块。
 * 【压暗回退】2026-12-15 15:22 采药探险结算后弹出「若木流光」NPC 对话，整屏被遮罩压暗一半
 * （白 254→135、黄 253→127），正常阈值读不到提示行 → waitBattle 干等 150s 超时。
 * 所以正常阈值不命中时再按压暗阈值扫一遍（只多一次扫描）；有任务的帧被压暗后照样不命中
 * （整屏压暗模拟测试 nq4/cur1/6801982 均 False，只剩剩余分钟黄块、右白恒 0）。
 *
 * 返回 { hit, y, wl, wr, dim }：hit = 提示行在不在；y/wl/wr/dim 写日志用。
 */
function hintRow() {
  var r = toScreen(config.hintArea)
  var img = shot(false)
  var stepX = Math.max(2, Math.round(3 * screen.sx))
  var stepY = Math.max(2, Math.round(2 * screen.sy))
  var res = hintScan(img, r, stepX, stepY, false)
  if (res.hit) return res
  var dim = hintScan(img, r, stepX, stepY, true)
  if (dim.hit) return dim
  return res
}

/**
 * 【已废弃，仅留作对照】区域内「有文字的行」覆盖的纵向跨度（实机像素）。
 * build 2026121513 起任务栏判据改用 hintRow（提示行黄字），本函数不再被调用。
 *
 * 原来用来判任务栏里还有没有任务，不依赖颜色、也不锚定具体行位置 —— 因为任务栏有
 * 两种布局：带摄妖香时会有「剩余X分钟」框、任务名是彩色；没有摄妖香时直接是
 * 灰白描述，整块还会上移。唯一稳定的是高度：
 *   有任务（两种布局都算）实测跨度 180~216px，打完只剩一行提示，跨度 32px。
 *
 * 判是否有文字用「非黑」阈值（r+g+b > 180）：任务栏底色是黑，文字灰白也够亮。
 */
function textSpan(region, stepBase, minPerRow) {
  var r = toScreen(region)
  var img = shot(false)
  var stepX = Math.max(2, Math.round((stepBase || 4) * screen.sx))
  var stepY = Math.max(2, Math.round((stepBase || 4) * screen.sy))
  var perRow = minPerRow || 6
  var y, x, c, n, first, last
  first = -1
  last = -1
  for (y = r[1]; y < r[1] + r[3]; y += stepY) {
    n = 0
    for (x = r[0]; x < r[0] + r[2]; x += stepX) {
      c = images.pixel(img, x, y)
      if ((((c >> 16) & 0xff) + ((c >> 8) & 0xff) + (c & 0xff)) > 180) n++
    }
    if (n >= perRow) {
      if (first < 0) first = y
      last = y
    }
  }
  if (first < 0) return 0
  return last - first
}

/**
 * 区域内「有文字的行」覆盖的纵向跨度（实机像素），阈值按区域自身底色动态定。
 *
 * 【为什么不能用固定阈值】原来判「有文字」用的是 r+g+b > 180，注释里写着「任务栏底色是黑」——
 * 这条注释是错的。实测任务栏面板底色是 (86,87,73)，和是 246，本身就过 180，于是【整块面板
 * 都被当成文字】，跨度恒等于整个区域的高度（216px），「打完了」永远判不出来。
 * 2026-12-14 19:01 就是这么翻车的：点完丰碑任务栏已经变成「打开活动看看吧」，
 * 脚本仍判「还有任务」，白等 90s 后又去补点了一次碑。
 *
 * 现在改成相对判据：
 *   1. 先把区域内所有采样点的亮度和取出来，排序取【中位数】当作这一帧的面板底色；
 *   2. 只把比中位数亮 margin 以上的点算「文字」（文字白/绿/金都比底色亮 100 以上）；
 *   3. 一行里够亮的点要达到 minPerRow 才算是文字行 —— 面板边框是一条约 18 个采样点的
 *      竖线，每行都有，不设这个门槛它会把最小行顶到区域顶部，跨度照样失真。
 * 实测（2720x1260，区域 px 2240..2620 / y 390..640，step 6，margin 110，minPerRow 25）：
 *   有任务（第 10 环丰碑）：文字行从 y≈478 一直到 y≈638+，跨度 160 以上；
 *   打完（只剩「打开活动看看吧」）：只有 y 468~492 一行，跨度 24。
 */
function textSpanRel(region, stepBase, minPerRow, margin) {
  var r = toScreen(region)
  var img = shot(false)
  var stepX = Math.max(2, Math.round((stepBase || 4) * screen.sx))
  var stepY = Math.max(2, Math.round((stepBase || 4) * screen.sy))
  var need = minPerRow || 25
  var mg = (margin === undefined || margin === null) ? 110 : margin
  var x, y, c, i, n, first, last, cols, rows, med, thr, sorted
  var sums = []
  var colList = []
  var rowList = []
  for (y = r[1]; y < r[1] + r[3]; y += stepY) rowList.push(y)
  for (x = r[0]; x < r[0] + r[2]; x += stepX) colList.push(x)
  rows = rowList.length
  cols = colList.length
  if (rows <= 0 || cols <= 0) return 0
  for (i = 0; i < rows; i++) {
    for (n = 0; n < cols; n++) {
      c = images.pixel(img, colList[n], rowList[i])
      sums[i * cols + n] = ((c >> 16) & 0xff) + ((c >> 8) & 0xff) + (c & 0xff)
    }
  }
  sorted = sums.slice(0)
  sorted.sort(function (a, b) { return a - b })
  med = sorted[Math.floor(sorted.length / 2)]
  thr = med + mg
  first = -1
  last = -1
  for (i = 0; i < rows; i++) {
    n = 0
    for (x = 0; x < cols; x++) {
      if (sums[i * cols + x] > thr) n++
    }
    if (n >= need) {
      if (first < 0) first = rowList[i]
      last = rowList[i]
    }
  }
  if (first < 0) return 0
  return last - first
}

function release() {
  // 只丢引用，绝不能 recycle —— 这张图是 ScreenCapturer 缓存里的那一张，
  // recycle 会把刚重建好的截图通道也一起毒死（表现为「重建后立刻又 recycled」）。
  frame = null
  frameAt = 0
}

module.exports = {
  init: init,
  shot: shot,
  ocr: ocr,
  hit: hit,
  match: match,
  findText: findText,
  waitText: waitText,
  waitGone: waitGone,
  findRedLine: findRedLine,
  waitRedLine: waitRedLine,
  redRatio: redRatio,
  colorInk: colorInk,
  whiteInk: whiteInk,
  darkInk: darkInk,
  hintRow: hintRow,
  textSpan: textSpan,
  textSpanRel: textSpanRel,
  rgbAt: rgbAt,
  rgbSample: rgbSample,
  waitCond: waitCond,
  findTealBlock: findTealBlock,
  sx: sx,
  sy: sy,
  size: size,
  toScreen: toScreen,
  release: release
}
