/**
 * 梦幻西游 · 畅玩服「再续前缘」—— 封妖任务（蓬莱仙岛）自动扫怪循环
 *
 * 一轮流程（用户 2026-12-22 口述 + 建邺城实机截图 fy_map_180602 / fy_dialog_180607 标定）：
 *   前提：人先自己站到封妖地图（蓬莱仙岛），脚本不做活动面板「参加」入口。
 *   1) 不停截图，在场景里找名字带「远古」前缀的妖怪名牌：
 *        用 AutoX 原生 OpenCV 模板匹配（images.matchTemplate，TM_CCOEFF_NORMED + 金字塔）
 *        匹配 assets/yuangu.png（基准 49x24 的「远古」两字模板，运行时按屏幕缩放）；
 *        每个候选再用「模板黄色笔画采样点命中率」二次校验（实机石纹误报 NCC 0.764 但
 *        命中率 0；真名牌 0.83~0.91），做到既准又快（2720x1260 匹配 65~80ms、截图 20~40ms）。
 *   2) 找到后从「远古」往右按列扫黄字，量出整个名字的右边界 → 名字水平中心 = 模型中心；
 *      点击点 = (名字中心 x, 名字文字顶边往上 26 基准 px)。
 *      （大海龟实测：名字 y282..303 / 中心 x770，模型在 x727..803 / y220..278，
 *        点 (770,256) 落在龟壳中部。）
 *   3) 弹出 NPC 对话 + 右侧「请选择要做的事」双按钮面板：
 *        上「少说废话，开打」/ 下「青山不转，绿水长流，我们后会有期」；
 *        先用 8 个青色底探针确认面板在，再用白字模板「少说废话，开打」确认是开打选项
 *        （传送确认等别的双按钮框在同一个位置，文字模板对不上），然后点上面按钮中心 (1522,462)。
 *   4) 进自动战斗（60~120s）：顶部「第 N 回合」回合牌判据（沿用钟馗校准），
 *      期间处理「意外奖励」窗口和「选择召唤兽自动技能」窗口；回合牌消失 = 战斗结束，
 *      有结算对话就点 ✕ 关掉，然后回到第 1 步继续扫怪。
 *
 * 不做每日次数上限（面板 0/5 不管），打满也继续扫怪；直到手动停止或连续失败 3 次。
 * 抢怪被抢/点偏（没弹出选项框）不算失败，只记 miss 继续扫；真正的失败是
 * 选项框点不掉、战斗超时、截图通道坏了修不好这类硬错误。
 *
 * 刷新轮次规则（用户 2026-12-22 补充）：
 *   - 点妖怪后弹出「正在战斗中」面板 = 被别人抢了 → 关掉面板，在地图里找下一只远古妖怪；
 *   - 每次刷新（一轮怪，野外约 10 分钟一轮）最多尝试 5 次（点开「少说废话，开打」进入战斗 /
 *     被抢弹出非开打面板 各算 1 次）→ 达到 5 次就停止点击，原地等待下一轮刷新
 *     （画面里还有残余的怪也不点）；本轮清空后再次出现远古名牌 = 下一轮刷新，计数清零恢复抢怪；
 *   - 同一轮里点过的位置不重复点（tried）；没弹任何面板（点偏/走位）不算尝试次数。
 *
 * 原地蹲守（用户 2026-12-23 要求）：
 *   - 放弃「往下方移动找下一只」和「自动回 (90,128)」两段逻辑，角色站着不动：
 *     扫描 → 点怪 → 开打/被抢 → 回场景继续扫描；清空 / 5 次上限也原地等下一轮刷新。
 *
 * 摄妖香过期弹窗（用户 2026-12-25 要求：遇到摄妖香弹窗点「使用」）：
 *   - 右下角淡紫面版（标题「摄妖香」+ 香炉 + 红色「使用」按钮 + 右上角 ✕）会盖住扫描区右下角；
 *     判据 = config.incense 三组探针同帧投票（红「使用」5 点 ≥4 + 淡紫底 5 点 ≥4 + ✕ 深蓝 3 点 ≥1），
 *     命中就点红「使用」按钮基准 (1744,712)，等 0.9s 复核消失；连点 4 次还在改点 ✕ 兜底。
 *     插入点：扫描循环每帧、等选项框循环、等开战/战斗中循环、主循环开头、兜底 recover。
 *
 * 「法宝秘方」弹窗（用户 2026-12-25 要求：法宝任务弹窗要点「我愿意」）：
 *   - 封妖后会弹出居中淡紫面板「法宝秘方」（远古灵鹤：「…你可愿意学？」蓝「算了」/红「我愿意」）；
 *     判据 = config.fabao 四组探针同帧投票（淡紫面板 6 点 ≥5 + 红「我愿意」6 点 ≥5 + 蓝「算了」6 点 ≥4 + ✕ ≥1），
 *     命中就点红「我愿意」按钮基准 (1113,589)，等 1s 复核消失；一直不消失就重试点「我愿意」（不再点 ✕，
 *     点 ✕ 可能放弃法宝任务）。插入点与摄妖香弹窗相同：扫描每帧、等选项框、等开战/战斗中、主循环开头、recover。
 *
 * 不用 OCR（实机验证 paddle 在 execScriptFile 引擎里读不出任何文字）。
 */

const ROOT = '/sdcard/脚本/mhxy-fengyao'
const CRASH = ROOT + '/shots/crash.log'

/**
 * 版本号：每次改完推送就 +1。启动日志第一行会打出来，
 * 用来确认设备上跑的到底是哪一版（adb push 只换文件，在跑的实例还是旧代码）。
 */
const BUILD = 2026122304

/** 出问题要留下痕迹：加载期的错误没人接，只能自己写文件 */
function recordCrash(tag, e) {
  const msg = '[' + new Date().toLocaleString() + '] ' + tag + '：' +
    String((e && e.message) || e) + '\n' + String((e && e.stack) || '') + '\n'
  try { console.error(msg) } catch (e1) {}
  try {
    files.ensureDir(CRASH)
    files.append(CRASH, msg)
  } catch (e2) {}
}

/** 给手机上一个看得见的反馈 */
function notify(msg) {
  try { toast(msg) } catch (e) {}
  try { if (Log) Log.i('[提示] ' + msg) } catch (e) {}
}

/** exit() / 手动停止 都会抛 ScriptInterruptedException，这是正常结束，不是崩溃 */
function isStopSignal(e) {
  let n = ''
  try { n = String(e.javaException ? e.javaException.getClass().getName() : (e && e.name)) } catch (e1) {}
  if (n.indexOf('ScriptInterrupted') >= 0) return true
  return String((e && e.message) || '').indexOf('ScriptInterrupted') >= 0
}

let config, eye, hand, Log
try { toast('封妖 build ' + BUILD + ' 启动中…') } catch (e0) {}
try {
  config = require('./config.js')
  eye = require('./lib/eye.js')
  hand = require('./lib/hand.js')
  Log = require('./lib/log.js')
} catch (e) {
  recordCrash('加载模块失败', e)
  try { toastLog('加载模块失败：' + e.message) } catch (e1) {}
  exit()
}

let store = null
try { store = storages.create('mhxy_fengyao_v1') } catch (e) { recordCrash('打开存储失败', e) }

let running = true
let done = 0
let lastDoneAt = 0

/* ---------------- 模板与识别相关全局状态 ---------------- */

let tplNameBase = null   // 基准 49x24 的名牌模板原图
let tplName = null       // 按屏幕缩放的模板（实际匹配用）
let tplFightBase = null  // 基准 202x32 的「少说废话，开打」白字模板原图
let tplFight = null      // 按屏幕缩放的模板
let strokePts = []       // 名牌模板里的黄色笔画采样点（模板基准坐标 [x,y]）
let lastScanBestSim = 0  // 最近一次扫描里最高的 NCC 分数（心跳日志用）
let lastScanBestHit = 0  // 对应候选的笔画命中率
let rejectLogAt = 0      // 上一次「候选被笔画校验挡掉」日志的时间（节流，别刷屏）

/**
 * 本刷新（一轮怪）的尝试状态（用户 2026-12-22 补充的规则）：
 *   attempts  本轮已尝试次数（点出开打选项框 / 被抢弹出「正在战斗中」面板 各算 1 次）
 *   tried     本轮点过的怪位置（基准坐标 [{x,y}]，同位置不再重复点）
 *   waiting   达到 maxAttempts 后停止点击，原地等下一轮刷新
 *   cleared   等待期间画面上的本轮怪是否已经清空（连续 clearedQuietMs 没有远古名牌）
 */
let wave = { attempts: 0, tried: [], waiting: false, cleared: false, noNameSince: 0, waitSince: 0 }

// 「意外奖励」窗口关窗尝试计数（每场战斗清 0）
let rewardDismissSeen = 0
let rewardDismissIdx = 0

function pad(n) { return n < 10 ? '0' + n : '' + n }

function todayKey() {
  const d = new Date()
  return '' + d.getFullYear() + pad(d.getMonth() + 1) + pad(d.getDate())
}

/**
 * 确保游戏在前台。返回 true = 游戏（或 systemui 短暂抢焦点）在前台可以继续判据/点击；
 * false = 拉不回来（比如用户正在用微信），调用方必须跳过本轮，绝不能拿别的 App 画面做探针。
 * 2026-12-22 19:40 / 19:47 踩过：微信在前台、6s 拉不回游戏后，脚本拿微信画面判成「战斗中」
 * 并在微信上点了一下 @1927,944。
 */
function ensureGame() {
  let pkg = null
  try { pkg = currentPackage() } catch (e) { pkg = null }
  if (pkg === config.gamePkg) return true
  // com.android.systemui 是 toast / 悬浮窗 / 通知栏 短暂抢焦点（点怪后常有，持续 1~2s），
  // 截图里仍然是游戏画面，直接当游戏在前台处理，不要拉回游戏——
  // 实机踩过：观察 1s 仍 systemui 就 app.launchPackage + 4×1.5s 等待，每次都白卡 6 秒
  // （18:35:02、18:48:22、19:09:14），把延迟弹出的选项框/面板也拖慢了。
  if (pkg === 'com.android.systemui') return true
  if (!pkg) return true
  Log.w('前台是 ' + pkg + '，拉回游戏')
  try {
    app.launchPackage(config.gamePkg)
    for (let i = 0; i < 4; i++) {
      sleep(1500)
      let p2 = null
      try { p2 = currentPackage() } catch (e2) { p2 = null }
      if (p2 === config.gamePkg) return true
      if (p2 === 'com.android.systemui') return true
    }
  } catch (e) {
    Log.e('拉起游戏失败：' + e.message)
  }
  return false
}

/* ---------------- 颜色判据 ---------------- */

/**
 * 名牌「远古」的黄色文字像素（严格版，用于按列求名字右边界 / 搭模板笔画点）：
 * 基准截图名字本体实测核心色 (209,211,88)/(201,207,101)/(180,170,81) 等；
 * 石板米黄（175,162,122 均值）饱和度不够，被 r-b>=60 挡掉。
 */
function isTextYellow(r, g, b) {
  return r >= 165 && g >= 150 && b <= 135 && (r - b) >= 60 && (g - b) >= 45
}

/** 模板自身取笔画点用的黄字判据（模板是未压暗的原始截图，口径稍宽） */
function isTplYellow(r, g, b) {
  return r >= 150 && g >= 115 && b <= 140 && (r - b) >= 50 && (g - b) >= 30
}

/** 实机帧上校验笔画点的黄字判据（容忍缩放/抗锯齿/渲染差异，偏松；误报位置 0 命中） */
function isStrokeYellow(r, g, b) {
  return r >= 135 && g >= 105 && b <= 150 && (r - b) >= 45 && (g - b) >= 30
}

/** 选项按钮青色底：(46~50, 97~99, 109~114)，容差带下见 config.option */
function isOptionTeal(c) {
  return c.r >= 30 && c.r <= 85 &&
    c.g >= 78 && c.g <= 125 &&
    c.b >= 92 && c.b <= 140 &&
    (c.g - c.r) >= 25 && (c.b - c.g) >= 2
}

/** 底部 NPC 对话框深藏青底：(37~43, 49~58, 63~72)（与钟馗项目同一口径） */
function isDialogBg(c) {
  if (c.r < 26 || c.r > 60) return false
  if (c.g < 40 || c.g > 75) return false
  if (c.b < 50 || c.b > 90) return false
  if ((c.g - c.r) < 6 || (c.g - c.r) > 28) return false
  if ((c.b - c.g) < 5 || (c.b - c.g) > 30) return false
  return (c.b - c.r) >= 12
}

/* ---------------- 界面状态探针 ---------------- */

/** 底部 NPC 对话框（选项框下面的对话条 / 结算框 / 普通对话）开着？ */
function isBottomDialog(force) {
  const cs = eye.rgbSample(config.probes.dialogBg, force)
  return isDialogBg(cs[0]) && isDialogBg(cs[1]) && isDialogBg(cs[2])
}

/** 把基准 region 换成实机原始像素 region（给 images.matchTemplate 用，clamp 到图像内） */
function rawRegion(region, img) {
  const sx = eye.sx()
  const sy = eye.sy()
  let x = Math.max(0, Math.round(region[0] * sx))
  let y = Math.max(0, Math.round(region[1] * sy))
  let w = Math.min(Math.round(region[2] * sx), img.getWidth() - x)
  let h = Math.min(Math.round(region[3] * sy), img.getHeight() - y)
  return [x, y, Math.max(2, w), Math.max(2, h)]
}

/**
 * 「少说废话，开打」白字模板在选项面板上按钮区域的匹配分数（0~1，未达门槛也返回分数）。
 * 用当前帧缓存（eye.shot(false)）；force 时先强采一帧。
 * 上按钮区域基准 [1260,418,540,92]，实机约 765x130px，匹配很快（几毫秒）。
 */
function fightTextScore(force) {
  const img = eye.shot(!!force)
  const reg = rawRegion(config.option.fightTextRegion, img)
  let res = null
  try {
    res = images.matchTemplate(img, tplFight, {
      threshold: 0.35,
      weakThreshold: 0.30,
      max: 1,
      region: reg
    })
  } catch (e) {
    Log.w('开打文字模板匹配异常：' + e.message)
    return 0
  }
  if (!res || res.matches.length === 0) return 0
  return Number(res.matches[0].similarity)
}

/**
 * 「请选择要做的事」双按钮面板 + 上按钮确实是「少说废话，开打」。
 * 第一步：8 个青色底探针必须全中（上按钮 4 点 + 下按钮 4 点，基准坐标见 config.option）；
 * 第二步：上按钮区域里白字模板「少说废话，开打」相似度 ≥ fightTextThresh。
 */
function isFengyaoOption(force) {
  const op = config.option
  const cs = eye.rgbSample(op.upperTeal.concat(op.lowerTeal), !!force)
  let i
  for (i = 0; i < cs.length; i++) {
    if (!isOptionTeal(cs[i])) return false
  }
  return fightTextScore(false) >= op.fightTextThresh
}

/* ---------------- 战斗中弹窗探针（沿用钟馗校准，同一套战斗 UI） ---------------- */

/** 战斗中「意外奖励」窗口（盖住回合牌的那个）开着？ */
function isRewardPopup(force) {
  const rp = config.rewardPopup
  if (force) eye.shot(true)
  const rd = eye.redRatio(rp.region, 2, false)
  const wt = eye.whiteInk(rp.region)
  return rd >= rp.redMin && wt >= rp.whiteMin
}

/** 正在战斗中？顶部中间「第 N 回合」回合牌（深色底 + 白字）或者意外奖励窗口 */
function isInBattle(force) {
  const bp = config.battleProbe
  if (force) eye.shot(true)
  const w = eye.whiteInk(bp.region)
  const d = eye.darkInk(bp.region, bp.darkMaxSum)
  if (w >= bp.whiteMin && d >= bp.darkMin) return true
  return isRewardPopup(false)
}

/** 战斗中误触「自动」弹出的「选择召唤兽自动技能」窗口（浅蓝底 + 防御/攻击）开着？ */
function isPetAutoWin(force) {
  const cs = eye.rgbSample(config.probes.petAuto, force)
  const m = cs[0]
  let i, c
  for (i = 0; i < cs.length; i++) {
    c = cs[i]
    if (c.r < 140 || c.r > 190 || c.g < 160 || c.b < 200) return false
    if ((c.g - c.r) < 8 || (c.b - c.g) < 30) return false
    if (Math.abs(c.r - m.r) > 16 || Math.abs(c.g - m.g) > 16 || Math.abs(c.b - m.b) > 16) return false
  }
  return true
}

/* ---------------- 摄妖香过期弹窗（用户 2026-12-25：遇到弹窗点「使用」） ---------------- */

let incenseTries = 0   // 当前这个弹窗已连续点了多少次（消失后清零；≥5 改点弹窗 ✕）
let incenseTapAt = 0   // 上次点弹窗的时间（节流 1.5s，防每帧狂点）
let incenseDone = 0    // 本次运行累计点掉弹窗次数（日志用）

/** 红「使用」按钮：ca6 实测 (210,71,74)/(215,81,88)/(214,82,90)；ca7 无弹窗帧最多 1 点过线 */
function isIncenseRed(c) {
  return c.r >= 170 && c.g <= 120 && c.b <= 120 && (c.r - c.g) >= 80
}

/** 淡紫面板底：ca6 实测 (188~200, 200~212, 237~244)，b-r ≥ 37；ca7 0 点 */
function isIncenseBg(c) {
  return c.r >= 170 && c.g >= 185 && c.b >= 215 && (c.b - c.r) >= 25
}

/** 弹窗右上角 ✕ 的深蓝字形：ca6 实测 (34,58,138)/(42,65,143)/(76,96,159)；ca7 0 点 */
function isIncenseX(c) {
  return c.r <= 80 && c.g <= 100 && c.b >= 100 && (c.b - c.r) >= 60
}

/**
 * 右下角「摄妖香」过期弹窗开着？三组探针同一帧投票（点位与阈值见 config.incense）：
 * 红「使用」按钮 ≥4/5 且 淡紫面板底 ≥4/5 且 ✕ 深蓝 ≥1/3。
 * 离线复算工作区约 400 张 2720x1260 历史帧（含战斗/对话/地图/野怪/各种弹窗）：
 * 只有 4 张真弹窗帧全中（ca6 与 023/024/025），其余全部不中，0 误报。
 */
function isIncensePopup(force) {
  const ic = config.incense
  const cr = eye.rgbSample(ic.red, !!force)
  let i, n = 0
  for (i = 0; i < cr.length; i++) if (isIncenseRed(cr[i])) n++
  if (n < ic.redMin) return false
  const cb = eye.rgbSample(ic.bg, false)
  n = 0
  for (i = 0; i < cb.length; i++) if (isIncenseBg(cb[i])) n++
  if (n < ic.bgMin) return false
  const cx = eye.rgbSample(ic.xMark, false)
  n = 0
  for (i = 0; i < cx.length; i++) if (isIncenseX(cx[i])) n++
  return n >= ic.xMin
}

/**
 * 点掉右下角「摄妖香」过期弹窗：点红色「使用」按钮 (1744,712)，等 0.9s 复核消失。
 * 连续点了 4 次还在（正常不会发生）第 5 次起改点弹窗右上角 ✕ 兜底；超过 6 次退避 3s。
 * 返回 true = 弹窗确实关掉了；false = 还在 / 被 1.5s 节流拦住（调用方睡一会儿再判断）。
 */
function handleIncensePopup(tag) {
  const now = Date.now()
  if (now - incenseTapAt < 1500) return false
  incenseTapAt = now
  incenseTries++
  if (incenseTries > 6) {
    Log.w('「摄妖香」弹窗已点 ' + incenseTries + ' 次仍不消失，先退避 3s 再看')
    sleep(3000)
    incenseTapAt = Date.now()
    return false
  }
  const useClose = incenseTries >= 5
  const pt = useClose ? config.points.incenseCloseX : config.points.incenseUse
  const px = Math.round(pt[0] * eye.sx())
  const py = Math.round(pt[1] * eye.sy())
  Log.i((tag ? tag + '：' : '') + '发现右下角「摄妖香」过期弹窗（红使用/淡紫底/✕ 探针命中），点' +
    (useClose ? '弹窗 ✕' : '「使用」') + '（第 ' + incenseTries + ' 次）')
  // 本来设了寻路保护的（别的流程里可能设过）：先临时解除让这一下能点下去，
  // 点完按原截止时间还回去，别把整段保护清掉
  const quietUntil = Date.now() + hand.quietLeft()
  hand.clearLockout()
  hand.tap(px, py, useClose ? '摄妖香弹窗-关闭✕' : '摄妖香弹窗-使用')
  if (quietUntil > Date.now()) hand.lockout(quietUntil - Date.now())
  sleep(900)
  if (!isIncensePopup(true)) {
    if (!useClose) incenseDone++
    Log.i('「摄妖香」弹窗已关闭' + (useClose ? '（点 ✕ 关掉）' :
      '（已点「使用」，本次运行累计 ' + incenseDone + ' 次）'))
    incenseTries = 0
    return true
  }
  Log.w('点完「摄妖香」弹窗还在（已试 ' + incenseTries + ' 次），稍后重试')
  return false
}

/* ---------------- 「法宝秘方」弹窗（用户 2026-12-25：要点「我愿意」） ---------------- */

let fabaoTries = 0   // 当前这个弹窗已连续点了多少次（消失后清零）
let fabaoTapAt = 0   // 上次点弹窗的时间（节流 1.5s）
let fabaoDone = 0    // 本次运行累计点掉次数（日志用）

/** 淡紫面板底：nb2 实测 (192,209,254)/(195,211,254)/(190,207,252)，b-r ≥ 61 */
function isFabaoPanel(c) {
  return c.r >= 160 && c.g >= 175 && c.b >= 235 && (c.b - c.r) >= 25
}

/** 红「我愿意」按钮：nb2 实测 (241,113,129)/(210,63,77)/(226,80,97)，按钮框 px x1414..1740 y792..878 */
function isFabaoRed(c) {
  return c.r >= 170 && c.g <= 140 && c.b <= 150 && (c.r - c.g) >= 70
}

/** 蓝「算了」按钮：nb2 实测 (81,147,225)/(46,89,195)/(45,88,194)，按钮框 px x974..1302 y792..878 */
function isFabaoBlue(c) {
  return c.b >= 170 && c.r <= 110 && c.g >= 70 && c.g <= 170 && (c.b - c.r) >= 90
}

/** 弹窗右上角 ✕ 深蓝字形：nb2 实测 (41,64,141)，✕ 框 px x1774..1842 y322..378 */
function isFabaoX(c) {
  return c.r <= 90 && c.g <= 110 && c.b >= 110 && (c.b - c.r) >= 60
}

function holderJudge(pts, minN, pred, force) {
  const cs = eye.rgbSample(pts, !!force)
  let i, n = 0
  for (i = 0; i < cs.length; i++) if (pred(cs[i])) n++
  return n >= minN
}

/**
 * 「法宝秘方」弹窗开着？四组探针同一帧投票（点位与阈值见 config.fabao）：
 * 淡紫面板 ≥5/6 且 红「我愿意」≥5/6 且 蓝「算了」≥4/6 且 ✕ 深蓝 ≥1/3。
 * 离线复算工作区约 400 张 2720x1260 历史帧：只有 nb2.png（16:20:29 实机弹窗）命中，0 误报。
 */
function isFabaoPopup(force) {
  const fb = config.fabao
  if (!holderJudge(fb.panel, fb.panelMin, isFabaoPanel, force)) return false
  if (!holderJudge(fb.red, fb.redMin, isFabaoRed, false)) return false
  if (!holderJudge(fb.blue, fb.blueMin, isFabaoBlue, false)) return false
  return holderJudge(fb.xMark, fb.xMin, isFabaoX, false)
}

/**
 * 点掉「法宝秘方」弹窗：点红色「我愿意」按钮基准 (1113,589)，等 1s 复核消失并记日志。
 * 用户要求点「我愿意」而不是 ✕（✕/算了 等于放弃这次法宝秘方），所以点了还在就重试点「我愿意」，
 * 不点 ✕；1.5s 节流；连续超过 6 次仍不消失退避 3s。
 * 返回 true = 弹窗确实消失了；false = 还在 / 被节流拦住（调用方睡一会儿再判断）。
 */
function handleFabaoPopup(tag) {
  const now = Date.now()
  if (now - fabaoTapAt < 1500) return false
  fabaoTapAt = now
  fabaoTries++
  if (fabaoTries > 6) {
    Log.w('「法宝秘方」弹窗已点「我愿意」' + fabaoTries + ' 次仍不消失，先退避 3s 再看')
    sleep(3000)
    fabaoTapAt = Date.now()
    return false
  }
  const pt = config.points.fabaoAgree
  const px = Math.round(pt[0] * eye.sx())
  const py = Math.round(pt[1] * eye.sy())
  Log.i((tag ? tag + '：' : '') + '发现「法宝秘方」弹窗（淡紫面板/红我愿意/蓝算了/✕ 探针命中），点「我愿意」（第 ' +
    fabaoTries + ' 次）')
  const quietUntil = Date.now() + hand.quietLeft()
  hand.clearLockout()
  hand.tap(px, py, '法宝秘方-我愿意')
  if (quietUntil > Date.now()) hand.lockout(quietUntil - Date.now())
  sleep(1000)
  if (!isFabaoPopup(true)) {
    fabaoDone++
    Log.i('「法宝秘方」弹窗已消失（已点「我愿意」，本次运行累计 ' + fabaoDone + ' 次）')
    fabaoTries = 0
    return true
  }
  Log.w('点完「我愿意」弹窗还在（已试 ' + fabaoTries + ' 次），稍后重试')
  return false
}

/**
 * 关战斗中的「意外奖励」窗口（「请点面对着你的角色关闭窗口」）。
 * 按 config.points.rewardDismiss 轮流点队伍角色站位；点队友不影响自动战斗。
 * 最多试 24 下（约 30s），之后只等它自己关。
 */
function dismissRewardPopup() {
  const pts = config.points.rewardDismiss
  rewardDismissSeen++
  if (rewardDismissSeen > 24) {
    if (rewardDismissSeen === 25) Log.w('「意外奖励」窗口点了 24 下还在，先等它自己关，战斗没停')
    sleep(1500)
    return
  }
  const p = pts[rewardDismissIdx % pts.length]
  rewardDismissIdx++
  Log.w('战斗中弹出「意外奖励」窗口（盖住回合牌），点队伍角色关窗口（第 ' + rewardDismissSeen + ' 次）')
  hand.clearLockout()
  hand.tap(Math.round(p[0] * eye.sx()), Math.round(p[1] * eye.sy()), '关意外奖励窗口')
  sleep(1300)
}

/* ---------------- 模板加载与「远古」名牌识别 ---------------- */

/** 从基准名牌模板里挑出黄色笔画采样点（每隔 strokeStep 个基准像素取一个） */
function buildStrokePts() {
  strokePts = []
  const w = tplNameBase.getWidth()
  const h = tplNameBase.getHeight()
  const step = config.match.strokeStep
  let y, x, c, r, g, b
  for (y = 0; y < h; y += step) {
    for (x = 0; x < w; x += step) {
      c = images.pixel(tplNameBase, x, y)
      r = (c >> 16) & 0xff
      g = (c >> 8) & 0xff
      b = c & 0xff
      if (isTplYellow(r, g, b)) strokePts.push([x, y])
    }
  }
}

/** 加载模板并按实机分辨率缩放（模板 PNG 是基准 1920x889 口径） */
function initTemplates() {
  tplNameBase = images.read(ROOT + '/' + config.nameTpl)
  if (!tplNameBase) throw new Error('读不到名牌模板 ' + ROOT + '/' + config.nameTpl)
  tplFightBase = images.read(ROOT + '/' + config.option.fightTextTpl)
  if (!tplFightBase) throw new Error('读不到开打文字模板 ' + ROOT + '/' + config.option.fightTextTpl)
  const sx = eye.sx()
  const sy = eye.sy()
  tplName = images.scale(tplNameBase, sx, sy, 'LINEAR')
  tplFight = images.scale(tplFightBase, sx, sy, 'LINEAR')
  buildStrokePts()
  Log.i('模板已加载：名牌 ' + tplNameBase.getWidth() + 'x' + tplNameBase.getHeight() +
    ' → ' + tplName.getWidth() + 'x' + tplName.getHeight() +
    '，开打文字 ' + tplFightBase.getWidth() + 'x' + tplFightBase.getHeight() +
    ' → ' + tplFight.getWidth() + 'x' + tplFight.getHeight() +
    '，笔画采样点 ' + strokePts.length + ' 个')
}

/**
 * 在候选位置 (mx,my)（实机原始像素，模板左上角）按模板笔画采样点逐点取色，
 * 返回黄色命中率。真名牌约 0.77~1.0（偏移 ±2px 也 ≥0.76），石纹误报 0。
 */
function strokeHit(img, mx, my) {
  const sx = eye.sx()
  const sy = eye.sy()
  const w = img.getWidth()
  const h = img.getHeight()
  let hit = 0
  let tot = 0
  let k, p, px, py, c, r, g, b
  for (k = 0; k < strokePts.length; k++) {
    p = strokePts[k]
    px = mx + Math.round(p[0] * sx)
    py = my + Math.round(p[1] * sy)
    if (px < 0 || py < 0 || px >= w || py >= h) continue
    tot++
    c = images.pixel(img, px, py)
    r = (c >> 16) & 0xff
    g = (c >> 8) & 0xff
    b = c & 0xff
    if (isStrokeYellow(r, g, b)) hit++
  }
  return tot ? hit / tot : 0
}

/** 模板左上角（基准坐标）是否落在界面遮挡区（右侧任务栏 / 左下自动战斗面板） */
function isExcluded(bx, by) {
  const rects = config.excludeRects
  let n, q
  for (n = 0; n < rects.length; n++) {
    q = rects[n]
    if (bx >= q[0] && bx <= q[0] + q[2] && by >= q[1] && by <= q[1] + q[3]) return true
  }
  return false
}

/** 本轮这附近是否已经点过（同位置视为同一只怪，本轮不再重复点） */
function isTriedThisWave(bx, by) {
  const r = config.wave.triedRadius
  let n, f, dx, dy
  for (n = 0; n < wave.tried.length; n++) {
    f = wave.tried[n]
    dx = bx - f.x
    dy = by - f.y
    if (dx * dx + dy * dy <= r * r) return true
  }
  return false
}

/** 记下本轮点过的怪位置（基准坐标） */
function markTried(bx, by) {
  wave.tried.push({ x: bx, y: by })
}

/** 清零本刷新轮次的尝试状态（检测到下一轮刷新 / 等待超时兜底时调用） */
function resetWave(reason) {
  wave.attempts = 0
  wave.tried = []
  wave.waiting = false
  wave.cleared = false
  wave.noNameSince = 0
  wave.waitSince = 0
  Log.i('本轮尝试状态已清零' + (reason ? '（' + reason + '）' : ''))
}

/**
 * 记一次「本刷新内的尝试」：点出开打选项框、或被抢弹出「正在战斗中」面板 都算 1 次。
 * 到 maxAttempts 次就把 waiting 置真：之后不再点击，原地等下一轮刷新。
 */
function countAttempt(why) {
  wave.attempts++
  Log.i(why + ' → 本次刷新已尝试 ' + wave.attempts + '/' + config.wave.maxAttempts + ' 次')
  if (wave.attempts >= config.wave.maxAttempts) {
    wave.waiting = true
    wave.cleared = false
    wave.noNameSince = 0
    wave.waitSince = Date.now()
    Log.i('本次刷新已尝试 ' + wave.attempts + ' 次达到上限：停止点击，原地等待下一轮刷新')
    Log.status('封妖 ' + done + ' 次 · 等待刷新')
  }
}

/**
 * 在一帧里找所有「远古」名牌：OpenCV 模板匹配（region=场景扫描区）→ 排除 UI 区 →
 * 笔画命中率校验 → 按相似度从高到低返回 [{x,y,bx,by,sim,hit}]（x,y 是实机原始像素）。
 * 同时更新 lastScanBestSim / lastScanBestHit 给心跳日志。
 */
function matchMonsters(img) {
  const sx = eye.sx()
  const sy = eye.sy()
  const reg = rawRegion(config.scanRegion, img)
  const res = images.matchTemplate(img, tplName, {
    threshold: config.match.threshold,
    weakThreshold: config.match.weakThreshold,
    max: config.match.max,
    region: reg
  })
  const out = []
  let i, m, mx, my, bx, by, sim, hit
  for (i = 0; i < res.matches.length; i++) {
    m = res.matches[i]
    mx = Math.round(m.point.x)
    my = Math.round(m.point.y)
    sim = Number(m.similarity)
    bx = mx / sx
    by = my / sy
    hit = strokeHit(img, mx, my)
    if (sim > lastScanBestSim || (sim === lastScanBestSim && hit > lastScanBestHit)) {
      lastScanBestSim = sim
      lastScanBestHit = hit
    }
    if (isExcluded(bx, by)) continue
    if (hit < config.match.minStrokeHit) {
      // 场景里的米黄石纹偶尔能到 0.70~0.78 分的 NCC（实机 live 帧见过 0.764），
      // 但笔画命中率是 0，一律挡掉。只有「差一点过线」的候选才记日志（且 15s 节流，别刷屏）
      if (hit >= 0.12 || sim >= 0.85) {
        let nowRej = Date.now()
        if (nowRej - rejectLogAt >= 15000) {
          rejectLogAt = nowRej
          Log.i('候选被笔画校验挡掉：基准(' + Math.round(bx) + ',' + Math.round(by) + ') sim=' +
            sim.toFixed(3) + ' 笔画命中=' + hit.toFixed(2))
        }
      }
      continue
    }
    out.push({ x: mx, y: my, bx: bx, by: by, sim: sim, hit: hit })
  }
  out.sort(function (a, b) { return b.sim - a.sim })
  // 去重：同一只怪的名牌在金字塔多尺度下会出多个重叠峰（实机见过 1 只怪返回 12 个候选），
  // 保留 sim 最高的一个；两只不同怪的「远古」名牌不可能相距 20 基准 px 以内
  const dedup = []
  let j, q, dup
  for (i = 0; i < out.length; i++) {
    dup = false
    for (j = 0; j < dedup.length; j++) {
      q = dedup[j]
      if (Math.abs(out[i].bx - q.bx) <= 20 && Math.abs(out[i].by - q.by) <= 20) { dup = true; break }
    }
    if (!dup) dedup.push(out[i])
  }
  return dedup
}

/**
 * 从「远古」模板右边缘按列往右扫，量出整个名字的右边界（实机原始像素 x）。
 * 每列在文字带内取 4 行；连续 nameGap 基准 px 没扫到黄字就停（字间距实测 1~4 基准 px）。
 * 基准图实测：709..831 的「远古大海龟」→ 右边界 831；2720 模拟帧 → 1174（基准 828.7），
 * 水平中心误差 <2 基准 px。
 */
function nameRightEdge(img, mx, my) {
  const sx = eye.sx()
  const sy = eye.sy()
  const tw = tplName.getWidth()
  const th = tplName.getHeight()
  const rows = [
    my + Math.round(4 * sy),
    my + Math.round(10 * sy),
    my + Math.round(16 * sy),
    my + Math.round(20 * sy)
  ]
  const step = 2
  const gapMax = Math.round(config.match.nameGap * sx)
  const endX = Math.min(img.getWidth() - 1, mx + tw + Math.round(config.match.maxNameExtend * sx))
  let x = mx + tw - Math.round(2 * sx)
  let last = mx + tw - 1
  let gap = 0
  let colHit, k, y, c, r, g, b
  while (x <= endX) {
    colHit = false
    for (k = 0; k < rows.length; k++) {
      y = rows[k]
      if (y < 0 || y >= img.getHeight()) continue
      c = images.pixel(img, x, y)
      r = (c >> 16) & 0xff
      g = (c >> 8) & 0xff
      b = c & 0xff
      if (isTextYellow(r, g, b)) {
        colHit = true
        break
      }
    }
    if (colHit) {
      last = x
      gap = 0
    } else {
      gap += step
      if (gap > gapMax) break
    }
    x += step
  }
  return last
}

/** 由名牌候选算出点击点（实机原始像素）：名字水平中心 × 名字顶边往上 tapAboveName 基准 px */
function monsterTapPoint(img, cand) {
  const sx = eye.sx()
  const sy = eye.sy()
  const right = nameRightEdge(img, cand.x, cand.y)
  const left = cand.x + Math.round(1 * sx)
  const cx = Math.round((left + right) / 2)
  const cy = Math.round(cand.y + Math.round(1 * sy) - config.tapAboveName * sy)
  return { cx: cx, cy: cy, right: right }
}

/** 点完妖怪后名字是否还在附近（区域限制在候选位置周边，避免全帧匹配） */
function nameStillThere(cand) {
  const img = eye.shot(false)
  const sx = eye.sx()
  const sy = eye.sy()
  const bx = cand.bx
  const by = cand.by
  const reg = rawRegion([bx - 60, by - 40, 320, 100], img)
  let res = null
  try {
    res = images.matchTemplate(img, tplName, {
      threshold: 0.72,
      weakThreshold: 0.55,
      max: 1,
      region: reg
    })
  } catch (e) {
    return true
  }
  return !!(res && res.matches.length > 0)
}

/* ---------------- 扫描主循环（内部高速轮询） ---------------- */

/**
 * 不断截图扫描，直到出现以下之一就返回：
 *   {type:'click', cand, tap, clickedAt}  点了一只妖怪
 *   {type:'option'}  发现「少说废话，开打」选项框（交给主循环处理）
 *   {type:'dialog'}  发现非选项框的底部对话框（交给主循环关掉）
 *   {type:'stop'}    脚本被停止
 *
 * 等待下一轮刷新（wave.waiting）时：画面里还有远古妖怪也不点，只观察；
 * 连续 clearedQuietMs 没有远古名牌 → 认为本轮清空（wave.cleared）；
 * 清空之后再次出现远古名牌 → 下一轮刷新，attempts/tried 清零，立刻恢复正常抢怪。
 */
function scanUntilAction() {
  let frames = 0
  let hbAt = Date.now()
  let img, cands, pick, i, tap, waitedMs
  lastScanBestSim = 0
  lastScanBestHit = 0
  while (running) {
    img = eye.shot(true)
    frames++
    // 右下角「摄妖香」过期弹窗会盖住扫描区右下角：检测到先点「使用」关掉再继续扫怪
    if (isIncensePopup(false)) {
      if (!handleIncensePopup('扫描中')) sleep(300)
      continue
    }
    // 居中的「法宝秘方」弹窗会盖住半个场景：点「我愿意」收下法宝任务
    if (isFabaoPopup(false)) {
      if (!handleFabaoPopup('扫描中')) sleep(300)
      continue
    }
    // 同一帧顺便查面板：选项框（含底部对话条）或别的遗留对话框
    if (isBottomDialog(false)) {
      if (isFengyaoOption(false)) return { type: 'option' }
      return { type: 'dialog' }
    }
    if (isFengyaoOption(false)) return { type: 'option' }
    cands = matchMonsters(img)

    // ---- 本轮清空 / 下一轮刷新判定（不管是否在等待都生效，用户口径：
    //      连续 6s 无远古名牌=本轮清空，之后再次出现=下一轮刷新，尝试次数清零） ----
    if (cands.length > 0) {
      wave.noNameSince = 0
      if (wave.cleared) {
        Log.i('本轮清空之后画面又出现远古妖怪（' + cands.length + ' 只）→ 下一轮刷新开始，尝试次数清零恢复抢怪')
        resetWave('下一轮刷新开始')
      }
    } else {
      if (!wave.noNameSince) wave.noNameSince = Date.now()
      if (!wave.cleared && Date.now() - wave.noNameSince >= config.wave.clearedQuietMs) {
        wave.cleared = true
        Log.i('画面上已连续 ' + Math.round(config.wave.clearedQuietMs / 1000) +
          's 没有远古妖怪：本轮清空' + (wave.waiting ? '，继续原地等待下一轮刷新' : '，之后再次出现即视为下一轮刷新'))
      }
    }

    // ---- 等待下一轮刷新：只观察不点击（原地蹲守，不移动也不回家，用户 2026-12-23） ----
    if (wave.waiting) {
      if (wave.waiting && wave.waitSince && Date.now() - wave.waitSince >= config.wave.waitMaxMs) {
        Log.w('等待下一轮刷新已 ' + Math.round(config.wave.waitMaxMs / 60000) + ' 分钟，兜底清零后恢复扫描')
        resetWave('等待超时兜底')
      }
      if (wave.waiting) {
        if (Date.now() - hbAt >= 20000) {
          hbAt = Date.now()
          waitedMs = Date.now() - wave.waitSince
          Log.i('等待下一轮刷新中：已等 ' + Math.round(waitedMs / 1000) + 's，画面远古妖怪 ' +
            cands.length + ' 只（不点），本轮已尝试 ' + wave.attempts + '/' + config.wave.maxAttempts +
            (wave.cleared ? '，本轮已清空' : ''))
        }
        sleep(config.wave.waitScanGap)
        continue
      }
    }

    // ---- 正常抢怪：按相似度挑一只本轮没点过的怪 ----
    pick = null
    for (i = 0; i < cands.length; i++) {
      if (!isTriedThisWave(cands[i].bx, cands[i].by)) {
        pick = cands[i]
        break
      }
    }
    if (pick) {
      tap = monsterTapPoint(img, pick)
      markTried(pick.bx, pick.by)
      Log.i('识别到远古妖怪：基准(' + Math.round(pick.bx) + ',' + Math.round(pick.by) + ') sim=' +
        pick.sim.toFixed(3) + ' 笔画=' + pick.hit.toFixed(2) +
        ' 名字右边界基准x=' + Math.round(tap.right / eye.sx()) +
        ' → 点模型 基准(' + Math.round(tap.cx / eye.sx()) + ',' + Math.round(tap.cy / eye.sy()) + ')')
      hand.tap(tap.cx, tap.cy, '远古妖怪模型中心')
      return { type: 'click', cand: pick, tap: tap, clickedAt: Date.now() }
    }
    // 原地蹲守（用户 2026-12-23）：没有可点的候选就继续站着扫，不移动、不回家。
    if (Date.now() - hbAt >= 20000) {
      hbAt = Date.now()
      let untried = 0
      for (i = 0; i < cands.length; i++) {
        if (!isTriedThisWave(cands[i].bx, cands[i].by)) untried++
      }
      Log.i('扫描中：暂未发现可尝试的远古妖怪（已扫 ' + frames + ' 帧，候选 ' + cands.length +
        '（未点过 ' + untried + '），最近候选 sim=' + lastScanBestSim.toFixed(3) +
        ' 笔画=' + lastScanBestHit.toFixed(2) +
        '，本轮已尝试 ' + wave.attempts + '/' + config.wave.maxAttempts + '）')
    }
    sleep(config.delays.scanGap)
  }
  return { type: 'stop' }
}

/* ---------------- 选项框 / 战斗 ---------------- */

/**
 * 点完妖怪模型后轮询等选项框：
 *   'option'  弹出了「少说废话，开打」选项框
 *   'dialog'  弹了别的底部对话框
 *   'gone'    妖怪名字消失了（被抢/已进别的流程），早点放弃别干等
 *   'timeout' 等满 dialogWait 没动静
 */
function waitOptionDialog(cand, timeout) {
  const end = Date.now() + timeout
  const start = Date.now()
  let goneStreak = 0
  while (Date.now() < end && running) {
    if (isIncensePopup(true)) {
      if (!handleIncensePopup('等选项框时')) sleep(250)
      continue
    }
    if (isFabaoPopup(false)) {
      if (!handleFabaoPopup('等选项框时')) sleep(250)
      continue
    }
    if (isFengyaoOption(true)) return 'option'
    if (isBottomDialog(false)) {
      sleep(120)
      if (isFengyaoOption(true)) return 'option'
      return 'dialog'
    }
    if (cand) {
      if (nameStillThere(cand)) goneStreak = 0
      else {
        goneStreak++
        // 实机 18:35:02 踩过坑：点怪后名字先消失/画面压暗，底部「正在战斗中」面板还要滑入几百 ms，
        // 原来 goneStreak>=2（约 300ms）就判 gone，面板没识别到还漏计被抢次数。
        // 改为：连续 3 次 + 点完至少 500ms，返回前再用新帧复核面板。
        if (goneStreak >= 3 && Date.now() - start >= 800) {
          if (isFengyaoOption(true)) return 'option'
          if (isBottomDialog(true)) {
            sleep(120)
            if (isFengyaoOption(true)) return 'option'
            return 'dialog'
          }
          return 'gone'
        }
      }
    }
    sleep(config.delays.dialogPoll)
  }
  return 'timeout'
}

/** 点选项框上面按钮「少说废话，开打」；最多 4 次，确认选项框消失返回 true */
function acceptOption(tag) {
  const p = config.points.optionFightBtn
  const px = Math.round(p[0] * eye.sx())
  const py = Math.round(p[1] * eye.sy())
  let i
  for (i = 1; i <= 4 && running; i++) {
    if (!isFengyaoOption(true)) {
      Log.w(tag + '：选项框已不在（第 ' + i + ' 次）')
      return i > 1
    }
    hand.tap(px, py, tag + ' 少说废话，开打(' + i + ')')
    sleep(config.delays.optionRetryGap)
    if (!isFengyaoOption(true)) {
      Log.i('选项框已消失（点了「少说废话，开打」）')
      return true
    }
    Log.w('点完「少说废话，开打」选项框还在（第 ' + i + ' 次），重试')
  }
  Log.e('选项框点不掉')
  saveShot('option-stuck')
  return false
}

/** 连续两次采样说对话框不在，才算真关掉（避开关闭淡出动画） */
function dialogGoneForSure() {
  if (isBottomDialog(true)) return false
  sleep(500)
  return !isBottomDialog(true)
}

/** 点底部对话框右上角 ✕ 直到它消失，最多 4 次 */
function closeDialogUntilGone(tag) {
  let i
  for (i = 1; i <= 4 && running; i++) {
    if (!isBottomDialog(true)) return true
    hand.tapPoint('dialogCloseX', '关闭' + tag + '(' + i + ')')
    sleep(config.delays.settleWait)
    if (dialogGoneForSure()) {
      Log.i(tag + '已关闭')
      return true
    }
    Log.w(tag + '还在（第 ' + i + ' 次）')
  }
  Log.e(tag + '关不掉')
  saveShot('dialog-stuck')
  return false
}

/**
 * 等这场战斗结束。
 *   already=true 表示调用时已经在战斗中；
 *   already=false 表示刚点完「少说废话，开打」，先等开战（回合牌双采样确认）。
 * 返回：true 战斗结束；'nobattle' 一直没进战斗（多半被抢/没打起来）；'timeout' 战斗超时。
 */
function waitBattle(already) {
  const cfgD = config.delays
  rewardDismissSeen = 0
  rewardDismissIdx = 0
  if (!already) {
    const waitEnd = Date.now() + cfgD.battleStartWait
    let entered = false
    let retried = 0
    while (Date.now() < waitEnd && running) {
      if (isIncensePopup(false)) {
        if (!handleIncensePopup('等开战时')) sleep(300)
        continue
      }
      if (isFabaoPopup(false)) {
        if (!handleFabaoPopup('等开战时')) sleep(300)
        continue
      }
      if (isInBattle(true)) {
        sleep(cfgD.battleConfirmGap)
        if (isInBattle(true)) {
          entered = true
          break
        }
        continue
      }
      // 选项框又冒出来（上次没点中/被弹回）→ 再点一次
      if (isFengyaoOption(true)) {
        retried++
        if (retried <= 5) {
          Log.w('点完「少说废话，开打」后选项框又出现了（第 ' + retried + ' 次），再点一次')
          acceptOption('开战重试')
          sleep(600)
          continue
        }
      }
      if (isBottomDialog(false)) {
        Log.w('等开战时出现底部对话框（非选项框），先关掉继续等')
        closeDialogUntilGone('开战前对话框')
        continue
      }
      sleep(350)
    }
    if (!entered) {
      Log.w('点完「少说废话，开打」后 ' + Math.round(cfgD.battleStartWait / 1000) + 's 内没检测到战斗回合牌')
      saveShot('no-battle-' + (done + 1))
      return 'nobattle'
    }
  }
  Log.i('已在战斗中，等战斗结束（上限 ' + Math.round(cfgD.battleWait / 1000) + 's）')
  Log.status('封妖 ' + done + ' 次 · 战斗中')
  const end = Date.now() + cfgD.battleWait
  while (Date.now() < end && running) {
    sleep(cfgD.battlePoll)
    if (isIncensePopup(false)) {
      if (!handleIncensePopup('战斗中')) sleep(300)
      continue
    }
    if (isFabaoPopup(false)) {
      if (!handleFabaoPopup('战斗中')) sleep(300)
      continue
    }
    if (isInBattle(true)) {
      if (isRewardPopup(false)) {
        dismissRewardPopup()
        continue
      }
      if (isPetAutoWin(false)) {
        Log.i('出现「选择召唤兽自动技能」窗口，点「攻击」恢复自动战斗')
        hand.tap(Math.round(config.points.petAutoAttack[0] * eye.sx()),
          Math.round(config.points.petAutoAttack[1] * eye.sy()), '召唤兽自动技能-攻击')
        sleep(1200)
      }
      continue
    }
    // 回合牌没了：连续复核几次再认定战斗结束。
    // 2026-12-23 实机踩坑：10:49:40 回合牌短暂消失超过 650ms，被误判成战斗结束并记了
    // 「完成第 2 次」；1s 后又检测到还在战斗，10:51:05 真正结束时又记「完成第 3 次」——
    // 同一场战斗被记了两次。改为隔 battleEndCheck 连查 battleEndChecks 次都没回合牌才算结束。
    let stableEnd = true
    let ec
    for (ec = 0; ec < cfgD.battleEndChecks; ec++) {
      sleep(cfgD.battleEndCheck)
      if (isInBattle(true)) {
        stableEnd = false
        break
      }
    }
    if (!stableEnd) continue
    if (isFengyaoOption(true)) {
      Log.w('战斗结束后画面里出现「少说废话，开打」选项框，交给主循环处理')
      return true
    }
    if (isBottomDialog(true)) {
      Log.i('战斗结束：回到场景，有结算/对话对话框，点 ✕ 关掉')
      if (!closeDialogUntilGone('战斗结算对话框')) return 'timeout'
      return true
    }
    Log.i('战斗结束：回到场景（无结算对话框）')
    return true
  }
  Log.e('等待战斗结束超时（' + Math.round(cfgD.battleWait / 1000) + 's）；当前' +
    (isInBattle(true) ? '仍在战斗中' : '不在战斗'))
  saveShot('battle-timeout-' + (done + 1))
  return 'timeout'
}

/* ---------------- 兜底 / 计数 ---------------- */

/** 失败后的兜底：只做不会把事情搞更糟的操作 */
function recover() {
  try {
    if (isInBattle(true)) {
      Log.w('兜底：当前仍在战斗中，不点任何地方')
      return
    }
    if (isIncensePopup(false)) {
      Log.w('兜底：右下角有「摄妖香」过期弹窗，点「使用」')
      handleIncensePopup('兜底')
      return
    }
    if (isFabaoPopup(false)) {
      Log.w('兜底：有「法宝秘方」弹窗，点「我愿意」')
      handleFabaoPopup('兜底')
      return
    }
    if (isFengyaoOption(true)) {
      Log.w('兜底：有「少说废话，开打」选项框，点上面按钮')
      hand.tap(Math.round(config.points.optionFightBtn[0] * eye.sx()),
        Math.round(config.points.optionFightBtn[1] * eye.sy()), '兜底-开打')
      sleep(1200)
    } else if (isBottomDialog(true)) {
      Log.w('兜底：关掉遗留底部对话框')
      closeDialogUntilGone('兜底对话框')
    }
    sleep(500)
  } catch (e) {
    Log.e('兜底失败：' + e.message)
  }
}

function recordDone() {
  done++
  lastDoneAt = Date.now()
  Log.i('完成第 ' + done + ' 次封妖（本次运行累计 ' + done + ' 次）')
  Log.status('已封妖 ' + done + ' 次')
  notify('封妖完成 ' + done + ' 次')
}

/* ---------------- 主循环 ---------------- */

function loop() {
  const cfgD = config.delays
  let fail = 0
  let rescue = 0
  let capFix = 0
  let missStreak = 0
  let lastGoneAt = 0
  let hit, res, br
  while (running) {
    Log.status('封妖 ' + done + ' 次 · 扫描中')
    try {
      if (!ensureGame()) {
        Log.w('游戏不在前台且没拉回来，跳过本轮判据（不在别的 App 上做探针/点击），稍后重试')
        sleep(1500)
        continue
      }
      // 0) 右下角「摄妖香」过期弹窗：先点「使用」关掉，再做其它判据
      if (isIncensePopup(true)) {
        if (!handleIncensePopup('主循环开头')) sleep(300)
        continue
      }
      // 0.5) 「法宝秘方」弹窗：点「我愿意」收下
      if (isFabaoPopup(false)) {
        if (!handleFabaoPopup('主循环开头')) sleep(300)
        continue
      }
      // 1) 已经在中战斗中（上次中途退出/手动开打）：安静等它打完
      if (isInBattle(true)) {
        sleep(cfgD.battleConfirmGap)
        if (isInBattle(true)) {
          Log.w('当前已在战斗中，只等这场打完再继续扫描')
          br = waitBattle(true)
          if (br !== true) throw new Error('进行中的战斗等待失败（' + br + '）')
          let sinceDone = lastDoneAt ? Math.round((Date.now() - lastDoneAt) / 1000) : 999
          if (sinceDone < 20) {
            Log.w('距上次计数只有 ' + sinceDone + 's（上一场结束的过渡帧/残影），不重复计数')
          } else {
            recordDone()
          }
          fail = 0
          rescue = 0
          continue
        }
      }
      // 2) 上有遗留选项框：点「少说废话，开打」
      if (isFengyaoOption(true)) {
        Log.w('屏幕上有「请选择要做的事」选项框，点「少说废话，开打」')
        if (!acceptOption('遗留')) throw new Error('遗留选项框点不掉')
        // 遗留选项框也是「点开少说废话，开打进入战斗」= 1 次尝试。
        // 实机 19:09:12 踩过：点怪后选项框延迟出现，waitOptionDialog 先判了 gone，
        // 这里补点开打后忘了计数，这轮应 2/5 只记成 1/5。
        countAttempt('点开「少说废话，开打」进入战斗')
        lastGoneAt = 0
        br = waitBattle(false)
        if (br === true) {
          recordDone()
          fail = 0
          rescue = 0
          continue
        }
        Log.w('遗留选项框点了开打但结果=' + br + '，回到扫描')
        fail = 0
        continue
      }
      // 3) 上有遗留底部对话框（非选项框）：先关掉
      if (isBottomDialog(true)) {
        if (lastGoneAt && (Date.now() - lastGoneAt) < 15000) {
          // 实机 18:35:02：点怪判了 gone，面板其实稍后才弹出来；这种也算一次被抢尝试
          Log.w('上次点怪判了「名字消失」，随后弹出底部对话框（多半是「正在战斗中」）→ 按被抢计 1 次')
          countAttempt('被抢（点怪后延迟弹出的面板）')
          lastGoneAt = 0
        }
        Log.w('屏幕上有遗留底部对话框（探针 ' + probeText(config.probes.dialogBg) + '），先关掉')
        closeDialogUntilGone('遗留对话框')
        continue
      }
      // 4) 高速扫描直到点到一只怪 / 发现选项框 / 发现对话框
      hit = scanUntilAction()
      if (hit.type === 'stop') return 'stop'
      if (hit.type === 'option') continue
      if (hit.type === 'dialog') {
        if (lastGoneAt && (Date.now() - lastGoneAt) < 15000) {
          Log.w('上次点怪判了「名字消失」，随后扫描到非开打底部对话框 → 按被抢计 1 次')
          countAttempt('被抢（点怪后延迟弹出的面板）')
          lastGoneAt = 0
        }
        Log.w('扫描时出现底部对话框（不是开打选项框），关掉后继续扫描')
        closeDialogUntilGone('扫描中对话框')
        continue
      }
      if (hit.type !== 'click') {
        sleep(cfgD.scanGap)
        continue
      }
      // 5) 点完妖怪等选项框
      lastGoneAt = 0
      res = waitOptionDialog(hit.cand, cfgD.dialogWait)
      if (res === 'option') {
        Log.i('点妖怪后 ' + Math.round((Date.now() - hit.clickedAt)) + 'ms 弹出选项框')
        if (!acceptOption('开打')) throw new Error('选项框点「少说废话，开打」点不掉')
        countAttempt('点开「少说废话，开打」进入战斗')
        br = waitBattle(false)
        if (br === true) {
          recordDone()
          fail = 0
          rescue = 0
          missStreak = 0
          continue
        }
        if (br === 'nobattle') {
          missStreak++
          Log.w('点完「少说废话，开打」没进战斗（miss ' + missStreak + '），继续扫描')
          continue
        }
        throw new Error('战斗等待失败（' + br + '）')
      }
      if (res === 'dialog') {
        // 用户口径：点妖怪弹出「正在战斗中」面板 = 被别人抢了 → 换地图里下一只远古妖怪
        Log.w('点妖怪后弹出了非开打面板（多半是「正在战斗中」被别人抢了），关掉后找下一只远古妖怪')
        countAttempt('被抢（非开打面板）')
        closeDialogUntilGone('被抢后的面板')
        continue
      }
      if (res === 'gone') {
        lastGoneAt = Date.now()
        missStreak++
        Log.w('点妖怪后名字消失了（没点到/已进别人战斗/弹了重叠名字列表，miss ' + missStreak + '），找下一只')
        // 用户口径：多只远古重叠时点开会弹「名字列表」，要选一只才触发开打/被抢面板。
        // 该列表现在还不认识，先在这里存一张图，下次出现就能按图标定列表特征与点选位置。
        saveShot('gone')
        continue
      }
      // timeout：没弹出任何面板（点偏/走位/被抢没提示/弹出重叠名字列表），这位置本轮已在 tried 里，不会重复点
      missStreak++
      Log.w('点妖怪后 ' + Math.round(cfgD.dialogWait / 1000) + 's 内没等到选项框（miss ' +
        missStreak + '），本轮不再点这只（tried=' + wave.tried.length + '），找下一只')
      saveShot('no-panel')
    } catch (e) {
      if (isStopSignal(e)) {
        Log.w('收到停止信号，脚本退出')
        return 'stop'
      }
      if (isCaptureError(e) && capFix < 2) {
        capFix++
        Log.w('截图通道失效（' + e.message + '），重建后重跑这一轮')
        try { eye.release() } catch (e0) {}
        sleep(1000)
        if (initCapture()) continue
      }
      fail++
      Log.e('失败(' + fail + '/3)：' + e.message)
      recover()
      if (fail >= 3) {
        if (isInBattle(true) && rescue < 3) {
          rescue++
          Log.w('连续失败 3 次但当前仍在战斗中（第 ' + rescue + ' 次救援），先等这场战斗结束再继续，不退出')
          fail = 0
          if (waitBattle(true) === true) recordDone()
          continue
        }
        Log.e('连续失败 3 次，停止脚本')
        notify('连续失败 3 次，封妖脚本已停止，请看日志')
        return 'fail'
      }
      sleep(800)
    }
  }
  return 'stop'
}

/* ---------------- 工具与启动 ---------------- */

/** 把当前画面存一张到 shots/，打偏或卡住时能事后校准 */
function saveShot(tag) {
  try {
    const img = captureScreen()
    const p = ROOT + '/shots/' + tag + '-' + todayKey() + '-' + Date.now() + '.png'
    files.ensureDir(p)
    images.save(img, p)
    // 不 recycle 这里的 img：它可能正是 ScreenCapturer 的缓存对象，留给 eye.shot 下次替换时回收
    Log.i('画面已存 ' + p)
  } catch (e) {
    Log.w('存画面失败：' + e.message)
  }
}

/** 把一组探针点的实时颜色写进日志（同帧取色） */
function probeText(pts) {
  const cs = eye.rgbSample(pts, false)
  let s = '（探针'
  let i
  for (i = 0; i < cs.length; i++) {
    s += ' ' + cs[i].r + ',' + cs[i].g + ',' + cs[i].b
  }
  return s + '）'
}

/** 收工：只有连续失败 3 次（'fail'）或用户手动停止（'stop'）会退出；日志全部保留 */
function finish(reason) {
  if (reason === 'fail') {
    Log.e('脚本因连续失败停止，本次运行累计封妖 ' + done + ' 次')
    notify('封妖脚本因连续失败停止，本次完成 ' + done + ' 次，请看日志')
  } else {
    Log.w('脚本被停止，本次运行累计封妖 ' + done + ' 次')
  }
  Log.status('结束：本次封妖 ' + done + ' 次')
  sleep(1200)
  Log.close()
  exit()
}

/** 找本项目里其它还在跑的脚本实例（返回 {src,id,engine}），没有返回 null */
function findOtherInstance() {
  try {
    const me = engines.myEngine()
    let mine = null
    try { mine = String(me.getId()) } catch (e0) { mine = null }
    if (mine === null) return null
    const all = engines.all()
    for (let i = 0; i < all.length; i++) {
      let e = all[i]
      let eid = null
      try { eid = String(e.getId()) } catch (e1) { eid = null }
      if (eid !== null && eid === mine) continue
      let src = ''
      try { src = String(e.getSource()) } catch (e1) { src = '' }
      if (src.indexOf('mhxy-fengyao') >= 0 && src.indexOf('diag') < 0) return { src: src, id: eid, engine: e }
    }
  } catch (e) {}
  return null
}

/**
 * 申请（或重建）横屏截图通道，成功返回 true。
 * 实机踩过：requestScreenCapture(true) 在 ALN-AL00 上拿到的是竖屏 1260x2720，
 * 必须 requestScreenCapture(false) 才是 2720x1260（钟馗日志 flag=false 一致）。
 * 用 store 记住上次成功的 flag，下次直接用。
 */
function initCapture() {
  let savedFlag = null
  if (store) {
    const v = store.get('capLandscape')
    if (v === true || v === false) savedFlag = v
  }
  const flags = []
  if (savedFlag === false) { flags.push(false); flags.push(true) }
  else { flags.push(true); flags.push(false) }

  let capOk = false
  let capFlag = null
  let i
  for (i = 0; i < flags.length && !capOk; i++) {
    if (i === 0) ensureGame()
    if (i > 0) {
      try { images.stopScreenCapturer() } catch (e0) {}
      try { eye.release() } catch (e0) {}
      sleep(800)
    }
    if (!requestScreenCapture(flags[i])) {
      Log.w('截图申请没通过（第 ' + (i + 1) + '/' + flags.length + ' 次，flag=' + flags[i] + '），重新申请')
      sleep(1200)
      continue
    }
    sleep(1500)
    try {
      eye.init()
      capOk = true
      capFlag = flags[i]
    } catch (e) {
      Log.w('截图方向不对（第 ' + (i + 1) + '/' + flags.length + ' 次，flag=' + flags[i] + '）：' + e.message)
    }
  }
  if (!capOk) return false
  if (store) store.put('capLandscape', capFlag)

  const s = eye.size()
  Log.i('屏幕 ' + s.w + 'x' + s.h + '，基准 ' + config.base.w + 'x' + config.base.h + '，flag=' + capFlag)
  return true
}

/** 这个异常是不是「截图通道挂了」，挂了可以重建后再试，不该记成业务失败 */
function isCaptureError(e) {
  const m = String((e && e.message) || e)
  return m.indexOf('recycled') >= 0 ||
    m.indexOf('ScreenCapturer') >= 0 ||
    m.indexOf('截图返回空') >= 0
}

function safeCond(fn) {
  try { return String(!!fn()) } catch (e) { return '?' }
}

function main() {
  Log.init()
  Log.i('封妖脚本启动 build=' + BUILD + '，dryRun=' + config.dryRun)
  Log.i('关键参数：扫描区=' + config.scanRegion.join(',') +
    '，NCC 门槛=' + config.match.threshold + '(weak ' + config.match.weakThreshold + ')' +
    '，笔画命中门槛=' + config.match.minStrokeHit +
    '，开打文字门槛=' + config.option.fightTextThresh +
    '，点模型=名字顶边往上 ' + config.tapAboveName + ' 基准px' +
    '，每轮刷新最多尝试=' + config.wave.maxAttempts + ' 次' +
    '，摄妖香弹窗判据=红' + config.incense.redMin + '/5+淡紫' + config.incense.bgMin +
    '/5+✕' + config.incense.xMin + '/3' +
    '，法宝秘方判据=面板' + config.fabao.panelMin + '/6+红' + config.fabao.redMin +
    '/6+蓝' + config.fabao.blueMin + '/6+✕' + config.fabao.xMin + '/3')
  notify('封妖 build ' + BUILD + ' 启动中…')

  const other = findOtherInstance()
  if (other) {
    Log.w('发现同项目旧实例 id=' + other.id + '（' + other.src + '），先停掉它再继续')
    let stopped = false
    try {
      other.engine.forceStop()
      stopped = true
    } catch (e0) {
      Log.w('停掉旧实例失败：' + e0.message)
    }
    sleep(1500)
    if (!stopped) {
      Log.e('旧实例停不掉（' + other.src + '），本实例退出，避免互相抢点击')
      Log.status('重复启动，已退出')
      notify('旧实例停不掉，本实例退出')
      sleep(2000)
      Log.close()
      exit()
    }
  }

  let accOk = false
  try { accOk = !!auto.service } catch (e1) { accOk = false }
  if (!accOk) {
    Log.e('无障碍服务未启动，点击会全部失败。请在 AutoX 里重新打开无障碍后再跑')
    Log.status('无障碍未开，已退出')
    notify('无障碍未开，点击会全部失败，请重开无障碍再跑')
    sleep(2500)
    Log.close()
    exit()
  }

  if (!initCapture()) {
    Log.e('拿不到横屏截图。请回桌面、把手机竖着拿、重新打开 AutoX 后再跑一次')
    Log.status('截图竖屏，已退出')
    notify('拿不到横屏截图，已退出')
    sleep(2000)
    Log.close()
    exit()
  }

  try {
    initTemplates()
  } catch (e2) {
    Log.e('加载模板失败：' + e2.message)
    notify('模板加载失败：' + e2.message)
    sleep(2000)
    Log.close()
    exit()
  }

  Log.i('当前状态：选项框=' + safeCond(isFengyaoOption) +
    ' 底部对话=' + safeCond(isBottomDialog) +
    ' 战斗中=' + safeCond(isInBattle))
  notify('封妖就绪：' + (config.dryRun ? '（dryRun）' : '开始扫怪'))

  let reason = loop()
  finish(reason)
}

try {
  main()
} catch (e) {
  if (isStopSignal(e)) throw e
  recordCrash('崩溃', e)
  notify('脚本崩了：' + e.message)
}
