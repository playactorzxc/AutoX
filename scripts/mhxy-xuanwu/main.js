/**
 * 梦幻西游 · 畅玩服「再续前缘」—— 帮派玄武堂任务自动循环
 *
 * 实测流程（2026-12-14 在 2720x1260 真机上完整跑通，逐帧截图确认）：
 *   1. 点顶部「活动」→ 每日活动弹窗（标题栏变浅蓝＝已打开）
 *   2. 左列点「其他任务」→ 面板内子页签「帮派任务」（默认选中）→ 点「玄武堂任务」卡片右侧红色「参加」
 *   3. 「给我些任务」对话：站在厢房总管旁边时立刻弹出（若在野外会先自动寻路约 15s）
 *   4. 点「给我些任务」，对话消失＝任务接上了
 *   5. 【关键】点弹窗右上角 X 关掉「每日活动」——它不会自己关，不关掉后面所有点击都被它吃掉
 *   6. 点任务栏第一条红字 → 客户端自动寻路
 *   7. 约 45s 自动战斗结束，回到世界，任务栏变回「打开活动看看吧」，没有需要点的结算弹窗
 *   8. 累计到 dailyLimit 收工
 *
 * 为什么不用 OCR：实机验证 paddle 在 execScriptFile 起的引擎里读不出任何文字，
 * 而按钮位置固定，所以改成「固定点 + 颜色探针」，状态判断靠像素颜色，快且稳。
 *
 * 摄妖香过期弹窗（用户 2026-12-25 要求：遇到摄妖香弹窗点「使用」）：
 *   右下角淡紫面版（标题「摄妖香」+ 香炉 + 红色「使用」按钮 + 右上角 ✕）会盖住任务栏下方/场景；
 *   判据 = config.incense 三组探针同帧投票（红「使用」5 点 ≥4 + 淡紫底 5 点 ≥4 + ✕ 深蓝 3 点 ≥1），
 *   命中就点红「使用」按钮基准 (1744,712)，等 0.9s 复核消失；连点 4 次还在改点 ✕ 兜底。
 *   因为玄武堂经常在自动寻路保护期内（lockout），点之前临时解除、点完按原截止时间还回去。
 *   插入点：waitOutBattle 循环、acceptTask 等对话循环、waitBattle 循环、tapStele 等寻路分片循环、
 *   主循环开头、兜底 recover。
 */

const ROOT = '/sdcard/脚本/mhxy-xuanwu'
const CRASH = ROOT + '/shots/crash.log'

/**
 * 版本号：每次改完推送就把它 +1。
 * 启动日志第一行会打出来，用来确认设备上跑的到底是哪一版 ——
 * adb push 只换文件，正在跑的实例用的是内存里的旧代码，必须重新点运行才会加载新的。
 */
const BUILD = 2026122213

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

/**
 * 给手机上一个看得见的反馈。
 *
 * 脚本是后台跑的，日志落在 /sdcard 里，跑的时候用户看不到 ——
 * 不 toast 的话根本分不清「点了运行没反应」「跑起来但立刻退出了」「正在跑」这三种情况。
 * 只在关键节点用：启动、就绪、每轮完成、退出原因。不要滥用，会挡画面。
 */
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
// 最早的一句提示：只要脚本被引擎真的跑起来了，就该看到这个 toast（带版本号）。
// 连这个都看不到，说明根本没启动；看到了但版本号是旧的，说明看的是旧实例。
try { toast('玄武堂 build ' + BUILD + ' 启动中…') } catch (e0) {}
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

// 存储换成 v2：旧版脚本用同一份计数，且它的 10 次并不都真的完成，不能继承
let store = null
try {
  store = storages.create('mhxy_xuanwu_v2')
} catch (e) {
  recordCrash('打开进度存储失败', e)
}

let done = 0
let running = true
/**
 * 终止标记：第 10 环把丰碑点中了（「帮派丰碑」面板弹出来）。
 * 置上之后循环不再领新任务，直接收工 —— 这是用户定的口径，
 * 也让脚本不必依赖「计满 10 次」那个和游戏环数并不同步的计数。
 */
let steleDone = false

function pad(n) { return n < 10 ? '0' + n : '' + n }

function todayKey() {
  const d = new Date()
  return '' + d.getFullYear() + pad(d.getMonth() + 1) + pad(d.getDate())
}

function loadProgress() {
  if (!store) return
  const k = todayKey()
  if (store.get('date') !== k) {
    store.put('date', k)
    store.put('done', 0)
  }
  done = store.get('done') || 0
}

function saveProgress() {
  if (!store) return
  store.put('done', done)
}

/**
 * 调试用校正：根目录放一个 done.txt，写几就用几覆盖今天的次数（读一次就删）。
 *
 * 为什么需要：脚本的计数只在「走到 saveProgress」时才 +1，一旦某轮因为误判
 * 提前 throw，就出现「游戏面板 5/10、脚本记着 6/10」这种偏差。次数要以游戏面板为准，
 * 所以留一个 adb 就能改的口子，不用为了改个数字反复进编辑器。
 */
function applyDoneOverride() {
  const f = ROOT + '/done.txt'
  try {
    if (!files.exists(f)) return
    const raw = String(files.read(f)).replace(/\s+/g, '')
    files.remove(f)
    const v = parseInt(raw, 10)
    if (!isNaN(v) && v >= 0) {
      done = v
      saveProgress()
      Log.w('按 done.txt 把今日已完成次数校正为 ' + done)
    }
  } catch (e) {
    Log.w('读 done.txt 失败：' + e.message)
  }
}

function ensureGame() {
  let pkg = null
  try { pkg = currentPackage() } catch (e) { pkg = null }
  if (pkg === config.gamePkg) return
  // 取不到前台包名时也要拉一次：宁可多拉，也不能让 AutoX/微信（竖屏）留在前台
  Log.w('前台是 ' + (pkg || '未知') + '，拉回游戏')
  try {
    app.launchPackage(config.gamePkg)
    sleep(6000)
  } catch (e) {
    Log.e('拉起游戏失败：' + e.message)
  }
}

/* ---------------- 状态探针（纯颜色，不依赖 OCR） ---------------- */

/** 面板页签条的底色特征；正常态和被整体压暗时都算，世界画面同位置是暗的 */
function isPanelTint(c) {
  // 这条是关键：面板底色 g-r 只有 8~12，而天空的 g-r 有 40 左右，靠它把天空挡在外面
  if ((c.g - c.r) > 22) return false
  // 正常态：淡紫 (196,211,252)。下限放宽到 r>=150/g>=165/b>=200：
  // 2026-12-15 15:35 实测被「推送设置」子窗口盖住时，探针会暗一档 (162,179,227)（r=162），
  // 旧阈值 r>=165 把子窗口读成「已关闭」。62 张全屏帧复算：放宽后只有面板/子窗口帧命中，
  // 世界/战斗/任务画面全部仍是 closed（最接近的反例 (163,153,176) 差在 g<165、b<200）。
  if (c.r >= 150 && c.g >= 165 && c.b >= 200 && (c.b - c.r) >= 25) return true
  // 面板开着但被对话/提示整体压暗：实测 (105,113,134)，再暗一点也有 (84,107,180)
  if (c.r >= 70 && c.r <= 148 && c.g >= 80 && c.g <= 158 &&
      c.b >= 110 && c.b <= 185 && (c.b - c.r) >= 14) return true
  return false
}

/**
 * 每日活动界面当前状态（三态）：'closed' / 'open' / 'sub'。
 *
 * 踩过的坑：
 *   1) 只探标题栏一个点，接完任务的提示条正好盖住 → 读成「已关闭」→ 关弹窗被整步跳过；
 *   2) 改成两个点之后，又遇到「面板开着但整体被压暗」(105,113,134) 被当成关着；
 *   3) 标题栏兜底判定 (b>=175 && b-r>=12) 在面板【关着】时也会成立：
 *      世界画面上方那块 UI 实测 (178,244,222)，b=222、b-r=44，照样过判据。
 *      于是一启动就报「弹窗开着」，后面点页签、点参加全打在世界画面上，白耗一轮；
 *   4) 2026-12-15 15:26：「推送设置」子窗口叠在面板上时，两点变成两种淡紫
 *      (195,211,252)/(169,187,237)，旧判据「必须同色」读成「已关闭」→ 后面点击全打偏。
 * 现在只认页签条两个点：开着实测 (171,182,227)/(84,107,180)，关着是 (51,29,24)/(74,63,46)，
 * 分得很开，不需要兜底。两点都 tint 但颜色不一致 = 'sub'（面板上叠着子窗口）。
 */
function activityUiState(force) {
  const pts = config.probes.activityOpen
  // 两个点必须取同一帧：各截一张会一个读到开、一个读到关，判据自相矛盾
  const cs = eye.rgbSample(pts, force)
  const a = cs[0]
  const b = cs[1]
  if (!isPanelTint(a) || !isPanelTint(b)) return 'closed'
  if (Math.abs(a.r - b.r) <= 14 && Math.abs(a.g - b.g) <= 14 && Math.abs(a.b - b.b) <= 14) return 'open'
  // 2026-12-15 15:26 实测：「推送设置」子窗口叠在每日活动面板上时，两个探针点变成
  // (195,211,252)/(169,187,237) —— 都还是淡紫底、但差 >14。旧判据只认「两点同色」
  // 会把它误判成「已关闭」，于是后面点任务栏红字全打在子窗口上，人一直卡着。
  return 'sub'
}

/**
 * 每日活动界面开着没？三态见 activityUiState：
 *   'open' / 'sub' 都算「没关干净」，'closed' 才算关着。
 * 宁可把 sub 当开着去关一次，也不能误判成关着（后面所有点击都会打偏）。
 */
function isActivityOpen(force) {
  return activityUiState(force) !== 'closed'
}

/** NPC 对话弹着？能扫到「给我些任务」那条青色按钮带（且位置在预期带内）就算弹着 */
function isTaskDialogUp(force) {
  const b = eye.findTealBlock(16, config.points.acceptBtn[1], force)
  if (!b) return false
  // 只认玄武堂总管对话的「给我些任务」：2026-12-22 早 10 轮实测它恒在实机 y=655（基准 462）。
  // 2026-12-15 14:34 的旧窗口是 acceptBtn(478) ±130 基准 px，范围太大 —— 2026-12-22 查实
  // 它把寻路途中「帮派接引人」的过路弹窗（实机 y=595，白字 0.037）也算成了对话弹着，
  // 点击后对话一关就误报「任务接上了」，任务其实没接上。现在收成 acceptFixed ± acceptStrictY
  // （±30 基准 px ≈ ±42 实机 px → 613~697），过大偏差当没扫到。
  const expectY = Math.round(config.points.acceptFixed[1] * eye.sy())
  const yTol = Math.round(config.acceptStrictY * eye.sy())
  return Math.abs(b.cy - expectY) <= yTol
}

/**
 * 正在战斗中？看顶部中间的「第 N 回合」回合牌（判据见 config.battleProbe）。
 * 战斗时右侧任务栏会被整个藏起来，旧判据读到 0 就把「任务栏被藏」当成
 * 「任务栏已空，打完了」，然后下一轮在寻路/战斗途中乱点「活动」。
 */
function isInBattle(force) {
  const bp = config.battleProbe
  if (force) eye.shot(true)
  const w = eye.whiteInk(bp.region)
  const d = eye.darkInk(bp.region, bp.darkMaxSum)
  return w >= bp.whiteMin && d >= bp.darkMin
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
 * 离线复算工作区约 400 张 2720x1260 历史帧（含战斗/对话/地图/面板/各种弹窗）：0 误报。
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
 * 玄武堂常处于自动寻路保护期（lockout）：这里临时解除 → 点 → 按原截止时间还回去，
 * 因为点的是弹窗自己的 UI 按钮，不算点到地面打断寻路。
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

/**
 * 在战斗里就等它打完（不点任何东西），返回是否已经脱离战斗。
 * 上限 180s：战斗通常 30~60s，留够余量；超时返回 false 由调用方按失败处理。
 */
function waitOutBattle() {
  if (!isInBattle()) return true
  Log.i('当前在战斗中，等战斗结束再继续（期间不点任何东西）')
  const end = Date.now() + 180000
  while (running && Date.now() < end) {
    sleep(3000)
    if (isIncensePopup(true)) {
      // 战斗期间唯一允许碰的：摄妖香过期弹窗点「使用」（弹窗是 UI 层，不影响自动战斗）
      handleIncensePopup('战斗中')
      continue
    }
    if (!isInBattle()) {
      Log.i('战斗结束，回到世界')
      return true
    }
  }
  return !isInBattle()
}

/* ---------------- 丰碑（第 10 环） ---------------- */

/** 「帮派丰碑」排行榜面板的淡紫底特征；世界画面、每日活动面板都不满足 */
function steleTint(c) {
  return c.b >= 190 && (c.b - c.r) >= 50 && c.r >= 120 && c.r <= 200
}

/**
 * 「帮派丰碑」排行榜开着？
 *
 * 这是第 10 环【点中了碑】的确证 —— 点了碑才会弹这个面板。用户定的口径是：
 * 点丰碑成功就是整个脚本的终止标记，所以这个判断是收工的唯一依据。
 * 拿它当依据比「计到第几环」可靠得多：游戏的「当前第N环」和脚本的
 * 「今日已完成次数」实测并不同步（出现过面板 8/10、手上已经在做第 10 环）。
 *
 * 两个点必须同帧取色，且彼此颜色接近，避免一个读到一个读到不开自相矛盾。
 */
function isStelePanel(force) {
  const cs = eye.rgbSample(config.probes.stele, force)
  const a = cs[0]
  const b = cs[1]
  if (!steleTint(a) || !steleTint(b)) return false
  return Math.abs(a.r - b.r) <= 30 && Math.abs(a.g - b.g) <= 30 && Math.abs(a.b - b.b) <= 30
}

/* ---------------- 第 1 步：打开活动弹窗 ---------------- */

function openActivity() {
  for (let i = 1; i <= 3 && running; i++) {
    if (isActivityOpen(true)) return true
    hand.tapPoint('activityBtn', '活动按钮')
    if (eye.waitCond(isActivityOpen, 6000, 400)) {
      Log.i('活动弹窗已打开')
      return true
    }
    // waitCond 内部把异常吞成 false，截图通道挂了会被伪装成「弹窗打不开」，
    // 白白连点三次还把错误信息丢掉。这里强采一次，让真正的异常冒到 loop 去重建截图。
    isActivityOpen(true)
    // 打不开通常是屏幕上有浮层（侧边格子菜单之类）把点击吃掉了。
    // 点一下世界里的空处把浮层收起（侧边菜单点外面会关），再重试。
    // 不用 back()：梦幻里返回键会弹「系统」面板，反而多一层。
    Log.w('活动弹窗没打开（第 ' + i + ' 次），点空处收浮层后重试')
    hand.tapPoint('safeTap', '点空处收浮层')
    sleep(1000)
  }
  return false
}

/* ---------------- 第 2 步：帮派任务 → 玄武堂 参加 ---------------- */

function pickXuanwu() {
  // 子窗口（实测是「推送设置」）叠在每日活动面板上时，它盖住页签条、探针还会变 'sub'，
  // 不先收掉的话后面点页签/参加全打在子窗口上。先关（顺带把面板一起关掉），
  // 下面那段 isActivityOpen 检查自然会重新打开面板。
  if (activityUiState(true) === 'sub') {
    Log.w('每日活动面板上还叠着子窗口（推送设置），先关掉')
    if (!closeActivity()) return false
  }
  // 点页签/参加之前必须确认弹窗真的还开着：否则这两个点会落到世界画面里，
  // 轻则白点，重则点开别的面板把后面的点击全挡住（17:48~17:50 那三轮就是这么废的）。
  if (!isActivityOpen(true)) {
    Log.w('进帮派任务页之前弹窗已经关了，重新打开')
    if (!openActivity()) return false
  }
  // 第一步：左列切到「其他任务」。
  // 面板每次打开都停在第一页「节日活动」，而玄武堂卡片只在「其他任务 → 帮派任务」下；
  // 少了这一步，后面点「帮派任务」子页签的那个点会落在节日活动页的内容区，等于白点。
  hand.tapPoint('otherTaskTab', '其他任务页签')
  sleep(config.delays.uiSettle)
  if (!isActivityOpen(true)) {
    Log.w('点完左侧页签弹窗不见了，重开后再点一次')
    if (!openActivity()) return false
    hand.tapPoint('otherTaskTab', '其他任务页签(重试)')
    sleep(config.delays.uiSettle)
  }
  // 第二步：面板里的子页签「帮派任务」（切到其他任务时它默认就选中，点一次只会更保险）
  hand.tapPoint('guildTaskTab', '帮派任务子页签')
  sleep(config.delays.stepGap)
  // 第三步：玄武堂卡片右侧的红色「参加」
  hand.tapPoint('joinBtn', '玄武堂参加')
  // 点参加同样会触发客户端自动寻路（跑向玄武堂总管），同样不能被打断。
  // 用户口径（2026-12-15）：参加触发自动寻路后，至少 10s 内不做任何不必要的点击。
  // 这里用 walkQuiet(15s) 打底，再兜一个 10s 下限，保证任何配置下都不会少于 10s。
  hand.lockout(Math.max(config.delays.walkQuiet, 10000))
  sleep(config.delays.uiSettle)
  return true
}

/* ---------------- 第 3-4 步：等对话 → 给我些任务 ---------------- */

function acceptTask() {
  // 站在总管旁边时对话立刻弹出；在野外则是先寻路再弹，约 15s。
  //
  // 等待窗口 = dialogWait(40s)，在这个窗口里【边等边找】：
  //   - 上一版用 waitCond 等到了就进 6 次循环，但 6 次循环只花 6~7 秒，而且
  //     2026-12-15 14:34 实测：长安城场景里扫出过一次一闪而过的假「成对青色块」，
  //     waitCond 立刻返回 true；等 15s 寻路保护过去，真对话还没弹（人还在路上），
  //     6 次全 null，最后居然还「先当接上了继续」—— 所以在窗口内持续轮询，不再限次数。
  //   - 循环里不能用 const（Rhino 函数作用域只赋值一次），全部提前声明。
  //   - 用户口径（2026-12-15）：点「参加」触发了自动寻路，至少 10s 内不做任何点击。
  //     由 pickXuanwu 的 hand.lockout(walkQuiet=15s) 保证；这里只等 quietLeft。
  const deadline = Date.now() + config.delays.dialogWait
  // expectY = 真·玄武堂总管「给我些任务」按钮中心（实测恒 655）；yTol 是旧的宽松窗口（只用来挡
  // 离得离谱的假青色块，如 345），strictY 才是「算不算总管对话」的严格窗口（2026-12-22 加）。
  const expectY = Math.round(config.points.acceptFixed[1] * eye.sy())
  const yTol = Math.round(130 * eye.sy())
  const strictY = Math.round(config.acceptStrictY * eye.sy())
  // 连续两帧复确认的位置稳定容差（基准 px → 实机 px），旧值写死 60 实机 px 太松
  const stabX = Math.max(1, Math.round(config.tealStableTol * eye.sx()))
  const stabY = Math.max(1, Math.round(config.tealStableTol * eye.sy()))
  var left, btn, bx, by, con, clicked, offSaved, passSaved
  clicked = 0
  offSaved = 0
  passSaved = 0
  while (running && Date.now() < deadline) {
    left = hand.quietLeft()
    if (left > 0) {
      Log.i('寻路保护中，等 ' + Math.ceil(left / 1000) + 's 再点「给我些任务」')
      sleep(left + 200)
      continue
    }
    if (isIncensePopup(true)) {
      if (!handleIncensePopup('等任务对话时')) sleep(400)
      continue
    }
    btn = eye.findTealBlock(14, config.points.acceptBtn[1], true)
    if (btn && Math.abs(btn.cy - expectY) > yTol) {
      // 2026-12-15 14:00 实测：扫到一条 cy=345 的「成对青色按钮」（正常在 655 附近），
      // 点下去什么也没发生，却误报「任务接上了」并把后面的状态全带乱。
      // 离预期太远就当没扫到：不点，只存一次图。
      if (!offSaved) {
        offSaved = 1
        Log.w('扫到青色按钮 @' + btn.cx + ',' + btn.cy + '（宽 ' + (btn.x1 - btn.x0) + '，白字 ' + btn.w + '），离预期 y=' + expectY + ' 太远，不当对话按钮，不点')
        saveShot('teal-offpos')
      }
      sleep(600)
      continue
    }
    if (!btn) {
      // 扫不到就【什么都不点】，等下一轮再看。
      sleep(600)
      continue
    }
    // 复确认：隔 220ms 再扫一次，位置基本不变才当真（挡住场景里一晃而过的假色块 /
    // 正在滑动动画里的按钮带）。2026-12-22：容差从写死的 60 实机 px 收紧到
    // config.tealStableTol（12 基准 px ≈ 17 实机 px）。
    bx = btn.cx
    by = btn.cy
    sleep(220)
    con = eye.findTealBlock(14, config.points.acceptBtn[1], true)
    if (!con || Math.abs(con.cx - bx) > stabX || Math.abs(con.cy - by) > stabY) {
      Log.w('青色按钮位置不稳定（@' + bx + ',' + by + ' → ' + (con ? '@' + con.cx + ',' + con.cy : '没扫到') + '），先不点')
      sleep(500)
      continue
    }
    // 过路弹窗判据（2026-12-22）：不在总管对话严格窗口里的青色带 = 自动寻路途中
    // 「帮派接引人」之类路人的弹窗（实测实机 y=595、白字 0.037；真按钮恒 y=655、白字 0.06）。
    // 绝不能当「给我些任务」点：点下去弹窗被关，会被误判成「任务接上了」，其实任务没接上。
    // 用户口径：要么不点（默认），要么点它正中（按口径＝点「我要回帮派」，config.passbyTap 打开才点）。
    if (Math.abs(con.cy - expectY) > strictY) {
      if (!passSaved) {
        passSaved = 1
        Log.w('扫到青色按钮 @' + con.cx + ',' + con.cy + '（宽 ' + (con.x1 - con.x0) + '，白字 ' + con.w + '），不在总管对话窗口 y=' + expectY + '±' + strictY + ' 内：判为寻路途中「帮派接引人」的过路弹窗，' + (config.passbyTap ? '点它正中（＝我要回帮派）' : '不点，继续等「给我些任务」'))
        saveShot('passby-dialog')
      }
      if (config.passbyTap) {
        hand.tap(con.cx, con.cy, '过路弹窗(我要回帮派)')
        sleep(1500)
      } else {
        sleep(600)
      }
      continue
    }
    Log.i('青色按钮 @' + con.cx + ',' + con.cy + '（宽 ' + (con.x1 - con.x0) + '，采样 ' + con.n + '，白字 ' + con.w + '）')
    hand.tap(con.cx, con.cy, '给我些任务')
    clicked++
    sleep(1300)
    // 按钮带消失 = 点中了（剩下的是任务确认页）
    if (!isTaskDialogUp(true)) {
      Log.i('任务接上了')
      return true
    }
    Log.w('点完对话还在（第 ' + clicked + ' 次）')
    sleep(400)
  }
  if (!running) return false
  saveShot('accept-timeout')
  Log.w('等了 ' + Math.round(config.delays.dialogWait / 1000) + 's 没接上（点过 ' + clicked + ' 次；活动弹窗=' + safeActivityText() + '）')
  if (clicked === 0) {
    if (passSaved) {
      // 2026-12-22：这 40s 里只扫到过「帮派接引人」过路弹窗（没点它），真正的总管对话一直没出现。
      // 这时固定点盲点一下可能落在过路弹窗未知的选项上，不冒险；直接记失败，交给 loop 重试。
      Log.w('窗口内只见过过路弹窗（passby-dialog 那张图），没等到真正的总管对话；不做固定点盲点，按没接上处理')
      return false
    }
    // 窗口里一次都没点到：要么对话没弹，要么扫描始终没认出它。
    // 按 2026-12-15 14:22 截图量出的固定点补点一次，点完扫不到成对按钮就交给
    // loop 的「任务栏里有没有任务」复核。
    Log.w('按固定点补点一次「给我些任务」')
    hand.tapPoint('acceptFixed', '给我些任务(固定点兜底)')
    sleep(1500)
    if (!isTaskDialogUp(true)) {
      Log.i('固定点补点后扫不到成对按钮了，先按接上继续（由任务栏复核）')
      return true
    }
    Log.w('固定点补点后仍扫到成对按钮；若是身上已有未完成的玄武堂任务，点参加不会弹对话，')
    Log.w('需要先手动把手上那环做完或取消；若屏幕上有浮层（侧边菜单等）也会点不出对话')
    saveShot('accept-fixed-fail')
    return false
  }
  // 点过几次对话仍在：不再判失败——误判成失败会重跑整轮、白扣一次每日次数。
  // 先继续，靠后面的日志与任务栏复核。
  Log.e('点了 ' + clicked + ' 次「给我些任务」对话仍在，先当接上了继续，请核对日志')
  saveShot('accept-stuck')
  return true
}

/* ---------------- 第 5 步：关掉每日活动弹窗 ---------------- */

/**
 * 连着两次采样都说「关着」才算真关掉。
 *
 * 这台机器点击生效常常要 1.5s 以上，只采样一次读到的还是点击前的旧帧；
 * 而面板关闭时有一段淡出动画，帧整体变暗也会让探针判成「关着」。
 * 所以两次采样间隔给到 1200ms，避开动画那一瞬。
 */
function closedForSure() {
  if (isActivityOpen(true)) return false
  sleep(1200)
  return !isActivityOpen(true)
}

function closeActivity() {
  // 这一步最容易漏：弹窗不关，后面点红字全被它吃掉。
  // 接完任务的提示条会盖住面板顶部，先等它收起再判断，否则会误判成「已关闭」直接跳过。
  sleep(config.delays.uiSettle)
  var st = activityUiState(true)
  if (st === 'closed' && closedForSure()) {
    Log.i('每日活动弹窗已关闭' + probeText())
    return true
  }
  const p = config.points.activityCloseX
  const bx = Math.round(p[0] * eye.sx())
  const by = Math.round(p[1] * eye.sy())
  const ps = config.points.pushSettingsClose
  const px = Math.round(ps[0] * eye.sx())
  const py = Math.round(ps[1] * eye.sy())
  // 【历史踩坑】旧版在 px(2014,140) 有个「上层弹窗 ✕」的备用落点（bx-111~、by+25~），
  // 那个点正好落在每日活动面板标题栏的齿轮图标上 → 2026-12-15 14:38 / 15:26 两次
  // 每点一次就把「推送设置」子窗口点开盖在面板上。所以这里只剩两个落点：
  //   1) 每日活动面板自己的 ✕ 字形中心 px(2207,112)（旧 (1532,74) 压在盾牌左缘常点不中）；
  //   2) 检测到 'sub'（面板上叠着子窗口）时，点子窗口自己的 ✕ px(2140,137)。
  // 宁可按坐标表多点几次，也不再盲点一个「看起来像上层 ✕」的坐标。
  for (let i = 1; i <= 6; i++) {
    st = activityUiState(true)
    if (st === 'closed') {
      if (closedForSure()) {
        Log.i('每日活动弹窗已关闭' + probeText())
        return true
      }
      // 两次采样之间又翻回开着（淡出动画等），按最新状态继续处理
      st = activityUiState(true)
    }
    if (st === 'sub' && (i % 2) === 1) {
      hand.tap(px, py, '关推送设置子窗口(' + i + ')')
    } else {
      hand.tap(bx, by, '关每日活动弹窗(' + i + ')')
    }
    sleep(config.delays.uiSettle)
  }
  st = activityUiState(true)
  if (st === 'closed' && closedForSure()) {
    Log.i('每日活动弹窗已关闭' + probeText())
    return true
  }
  Log.e('每日活动弹窗关不掉' + probeText())
  saveShot('close-fail')
  return false
}

/** 活动弹窗开着没？只给日志用，不抛异常 */
function safeActivityText() {
  try { return isActivityOpen(false) ? '开' : '关' } catch (e) { return '未知' }
}

/** 把两个探针点的实时颜色写进日志，出问题时能直接看出判据错在哪（同帧取色） */
function probeText() {
  const pts = config.probes.activityOpen
  const cs = eye.rgbSample(pts, false)
  let s = '（探针'
  for (let i = 0; i < cs.length; i++) {
    s += ' ' + cs[i].r + ',' + cs[i].g + ',' + cs[i].b
  }
  return s + '）'
}

/* ---------------- 第 6 步：点任务栏红字自动寻路 ---------------- */

function pathToTarget() {
  // 点之前先确认任务栏上挂着的是任务、不是「打开活动看看吧」提示行：
  // 任务栏位置 (2343,469) 打完了正落在提示行上，点下去会把每日活动面板点开
  // （2026-12-15 15:05:49 那轮就是这么把面板重新点开、还顺带把「打完」判早了的）。
  // 提示行在时不点，抛出去让 loop 记一次失败并 recover 收面板。
  if (questDone()) throw new Error('任务栏只有「打开活动看看吧」提示行，没有可点的任务红字')
  hand.tapPoint('questLine', '任务栏红字(自动寻路)')
  // 这一下之后客户端就开始自动寻路了，接下来 walkQuietQuest 毫秒内点任何地方
  // （包括看起来空白的场景地面）都会让角色停下、寻路作废。
  // 用户口径（2026-12-15）：任务栏红字触发的寻路不干涉时间 = 30s（点「参加」那档仍是 15s）。
  hand.lockout(Math.max(config.delays.walkQuietQuest, 30000))
  sleep(2500)
}

/** 把当前画面存一张到 shots/，用来事后校准坐标（例如第 10 环的碑） */
function saveShot(tag) {
  try {
    const img = captureScreen()
    const p = ROOT + '/shots/' + tag + '-' + todayKey() + '-' + Date.now() + '.png'
    files.ensureDir(p)
    images.save(img, p)
    // 不要 img.recycle()：captureScreen() 可能返回 ScreenCapturer 缓存里的同一个
    // ImageWrapper，recycle 掉之后所有探针都会抛 image has been recycled。
    Log.i('画面已存 ' + p)
  } catch (e) {
    Log.w('存画面失败：' + e.message)
  }
}

/**
 * 第 10 环（每天最后一环）多一步：这一环是「点击丰碑」。
 *
 * 点任务栏红字后客户端会寻路到碑前，但**到站不会自动往下走**，
 * 必须再点一下面前的碑状建筑才会触发。
 * 这里先等够寻路时间，存一张到站画面（便于校准碑的坐标），再点碑。
 */
function tapStele(tag, waitMs) {
  Log.i('第 ' + config.dailyLimit + ' 环：等寻路到碑前（' + Math.round(waitMs / 1000) + 's）')
  // 以前是 sleep(waitMs) 一觉睡到底；2026-12-25 改成 1s 一片的等待，
  // 中途好处理「摄妖香」过期弹窗（点它的「使用」按钮，不算点到地面，不会打断寻路）
  const waitEnd = Date.now() + waitMs
  while (running && Date.now() < waitEnd) {
    sleep(Math.min(1000, Math.max(0, waitEnd - Date.now())))
    if (isIncensePopup(false)) handleIncensePopup('等寻路到碑前')
  }
  saveShot(tag)
  hand.tapPoint('stele', '点面前的丰碑')
  sleep(2500)
}

/** 这一轮是不是每天最后一环（第 dailyLimit 环，丰碑那一环） */
function isLastRound() {
  return (done + 1) >= config.dailyLimit
}

/**
 * 走一次碑前点碑，最多两次，命中返回 true。
 *
 * 「命中」不看任务栏、不看计环数，只看「帮派丰碑」面板有没有弹出来 ——
 * 那是唯一点中的确证。第二次不是原地再点一下：如果上一步是点在地面上把寻路打断了，
 * 人根本还不在碑前，原地补点只会又落在空地，所以先重新寻路。
 */
function tapSteleUntil() {
  for (let i = 1; i <= 2 && running; i++) {
    pathToTarget()
    tapStele('stele-' + i, config.delays.walkArrive)
    if (eye.waitCond(isStelePanel, 8000, 500)) {
      Log.i('丰碑已点亮（「帮派丰碑」面板弹出），这就是今天的终止标记')
      steleDone = true
      return true
    }
    // waitCond 会把异常吞成 false，真采一次让截图通道的错误冒到 loop 去重建
    isStelePanel(true)
    Log.w('第 ' + i + ' 次点碑后面板没弹出，重新寻路再点一次')
  }
  Log.e('两次都没点中丰碑，本轮按失败处理')
  return false
}

/**
 * 跑完一轮，返回是否完成。
 *
 * 两条路：
 *   1) 最后一环（点丰碑）：点中＝结束，直接返回，并置上 steleDone 终止标记；
 *   2) 其它环：点任务栏 → 等任务栏文字跨度降到阈值以下。
 * 另外还有一层兜底：游戏的「当前第N环」和脚本的「已完成次数」不同步时，
 * isLastRound() 会算错（实测出现过面板 8/10、手上已经在做第 10 环），
 * 这时只能等一轮超时后再按最后一环补点碑。兜底只允许在最后两环触发，
 * 前面几环的点位附近可能有怪/掉落，乱点会把对话弹出来。
 */
function runRound() {
  if (isLastRound()) return tapSteleUntil()
  pathToTarget()
  const ok = waitBattle()
  if (ok) return true
  const nearEnd = (done + 1) >= (config.dailyLimit - 1)
  if (nearEnd && running && hasQuest() && !isStelePanel(true)) {
    Log.w('这一轮没自己结束，按「最后一环」处理：重新走到碑前点一次')
    return tapSteleUntil()
  }
  return false
}

/* ---------------- 第 7 步：等这一轮真打完 ---------------- */

/**
 * 这一轮真的打完了？
 *
 * 唯一确证 = 任务栏出现「打开活动看看吧」提示行（lib/eye.js: hintRow 的黄字「活动」判据）。
 * 旧判据「文字纵向跨度」(textSpanRel) 2026-12-15 两个方向都翻车，已停用：
 *   - 有任务（采药探险 nq3/nq4）文字行稀疏，只量到 78px < 100 → 误判「没任务」，
 *     每轮接完任务都报「任务栏里没有任务，这次没接上」，循环空转三连败；
 *   - 只剩提示行的打完帧（m1/cur10/after_finish）半透明面板透出场景亮点 → 量到 144px
 *     > 100 → 误判「还有任务」。
 * 判据细节与 16 帧复算数据见 config.hintArea 注释。
 * 被活动面板/战斗遮住、读不到任何字时 hintRow 返回 hit=false（不瞎判打完，宁可等）。
 */
function questDone() {
  return eye.hintRow().hit
}

/**
 * 任务栏里还挂着任务吗（= 这一轮还没打完）？
 * 直接取 questDone 的反面，避免再维护一套判据、再错一次。
 * 这里不吞异常：截图通道挂了要冒到 loop 去重建，不能一直当成「还有任务」干等到超时。
 */
function hasQuest() {
  return !questDone()
}

/**
 * 等自动战斗结束，返回「是否真的打完了」。
 *
 * 不再死等固定时长：打完的可靠信号是任务栏出现「打开活动看看吧」提示行
 * （questDone → eye.hintRow 的黄字判据）。只有连续两次都判成「打完了」才收工，
 * 防止任务栏刷新瞬间误判。
 * 返回值很重要：超时说明这轮没做完，调用方不能拿它当成功。
 */
function waitBattle() {
  const end = Date.now() + config.delays.battleWait
  let quiet = 0
  let finished = false
  let battleLogged = false
  var hr, inB
  while (Date.now() < end && running) {
    sleep(3000)
    // 等本轮结束期间（自动寻路/自动战斗中）只碰「摄妖香」过期弹窗的「使用」按钮
    if (isIncensePopup(true)) {
      handleIncensePopup('等本轮结束时')
      continue
    }
    // 战斗画面会把任务栏整个藏起来（读不到提示行），必须先挡掉，
    // 否则旧判据在战斗第 1 回合就判过「任务栏已空」→ 寻路途中就点活动开下一轮。
    // 新判据（提示行）在藏起来时本来就返回 false，这里再挡一层更稳。
    inB = isInBattle()
    if (inB) {
      quiet = 0
      if (!battleLogged) {
        Log.i('检测到战斗中（顶部回合牌），等战斗结束再判本轮是否完成')
        battleLogged = true
      }
      continue
    }
    if (!questDone()) {
      quiet = 0
      continue
    }
    quiet++
    if (quiet >= 2) {
      // 把当时的判据数一起写进日志 + 留一张图：
      // 2026-12-15 14:00 出现过点完红字才 15s 就判「任务栏已空」，事后无从核对，
      // 以后靠 round-done 截图和这里的数字就能看出是真打完还是任务栏被遮/被压。
      hr = eye.hintRow()
      Log.i('任务栏已空（提示行 y=' + hr.y + '，左白 ' + hr.wl + ' / 右白 ' + hr.wr + (hr.dim ? '，压暗帧' : '') + '），本轮打完了')
      saveShot('round-done')
      finished = true
      break
    }
  }
  if (!finished) saveShot('battle-timeout')
  sleep(config.delays.settleWait)
  return finished
}

/* ---------------- 兜底 ---------------- */

function recover() {
  try {
    if (isIncensePopup(true)) {
      Log.w('兜底：右下角有「摄妖香」过期弹窗，点「使用」')
      handleIncensePopup('兜底')
    }
    if (isTaskDialogUp()) hand.tapPoint('dialogCloseX', '关对话')
    // 不再只盲点一下 activityCloseX：活动弹窗可能还叠着「推送设置」子窗口（'sub'），
    // 统一交给 closeActivity 按三态处理（该点哪个 ✕ 点哪个，关不掉会留 close-fail 图）。
    if (activityUiState(false) !== 'closed') {
      if (!closeActivity()) Log.w('兜底：每日活动弹窗关不掉')
    }
    sleep(800)
  } catch (e) {
    Log.e('兜底失败：' + e.message)
  }
}

/* ---------------- 主循环 ---------------- */

function loop() {
  let fail = 0
  let capFix = 0
  // 循环内不能 const（Rhino 函数作用域只赋值一次），quietLeft 放这里声明
  let quietLeft
  while (running && done < config.dailyLimit) {
    Log.status('第 ' + (done + 1) + '/' + config.dailyLimit + ' 次进行中')
    Log.i('———— 第 ' + (done + 1) + ' 次开始 ————')
    try {
      ensureGame()
      // 寻路保护期内不做任何操作：点一下就会让正在跑的自动寻路作废。
      // 正常流程不会撞上（上一轮至少 40s），这里是给异常返回兜底。
      quietLeft = hand.quietLeft()
      if (quietLeft > 0) {
        Log.i('寻路保护中，等 ' + Math.ceil(quietLeft / 1000) + 's 再开新一轮')
        sleep(quietLeft + 200)
      }
      // 右下角「摄妖香」过期弹窗（用户 2026-12-25）：先点「使用」关掉，免得挡住后面的判据
      if (isIncensePopup(true)) handleIncensePopup('主循环开头')
      // 战斗里不点任何东西：以前战斗时任务栏被藏住被误判成打完，下一轮直接在
      // 战斗/寻路途中点「活动」，把角色自动寻路打断。现在先等战斗结束再继续。
      if (!waitOutBattle()) throw new Error('战斗超过 180s 还没结束')
      // 上一轮异常残留的每日活动弹窗（可能还叠着「推送设置」子窗口）会盖住任务栏，
      // 先收掉再看任务栏真实状态；关不掉就是硬阻塞，直接抛出去记失败，不带着面板继续跑。
      if (activityUiState(true) !== 'closed') {
        Log.w('每日活动弹窗还开着（上一轮残留），先关掉再判断任务栏')
        if (!closeActivity()) throw new Error('每日活动弹窗关不掉（残留）')
      }
      // 身上已经挂着任务：这时再点「参加」不会给新任务，只会白跑一遍，
      // 表现出来就是「任务已经领了还在反复领」。正确处理是直接去把它做完。
      if (hasQuest()) {
        Log.w('任务栏已挂着任务，直接去完成，不再重复领')
        if (!runRound()) throw new Error('身上那环任务没做完')
        done++
        saveProgress()
        fail = 0
        capFix = 0
        Log.i('完成第 ' + done + ' 次，累计 ' + done + '/' + config.dailyLimit)
        Log.status('已完成 ' + done + '/' + config.dailyLimit)
        notify('玄武堂完成 ' + done + '/' + config.dailyLimit)
        if (steleDone) break
        continue
      }
      if (!openActivity()) throw new Error('打不开每日活动弹窗')
      if (!pickXuanwu()) throw new Error('进不了帮派任务页')
      if (!acceptTask()) throw new Error('没接到任务')
      // 接完任务必须马上关掉每日活动弹窗，否则后面点红字会被弹窗吃掉
      if (!closeActivity()) throw new Error('每日活动弹窗关不掉')
      // 关掉弹窗后先确认任务栏真挂着任务：没有的话点红字是白点，
      // 后面 waitBattle 会立刻判成「已打完」，等于白记一次完成。
      // 注意要给它几秒：接完任务后任务栏不是立刻刷新，实测延迟 1~3 秒，
      // 立刻检查会读到上一环残留的「打开活动看看吧」，误判成「没接上」（18:23 那轮）。
      if (!eye.waitCond(hasQuest, 10000, 800)) {
        saveShot('no-quest-after-accept')
        throw new Error('任务栏里没有任务，这次没接上')
      }
      if (!runRound()) throw new Error('本轮没等到任务结束')

      done++
      saveProgress()
      fail = 0
      capFix = 0
      Log.i('完成第 ' + done + ' 次，累计 ' + done + '/' + config.dailyLimit)
      Log.status('已完成 ' + done + '/' + config.dailyLimit)
      notify('玄武堂完成 ' + done + '/' + config.dailyLimit)
      if (steleDone) break
    } catch (e) {
      // 截图通道挂了不是业务失败：重建后重跑这一轮，不记 fail。
      // AutoX 一回到前台 capturer 就失效，不重建的话三次全废（18:19 那轮）。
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
        Log.e('连续失败 3 次，停止脚本')
        notify('连续失败 3 次，脚本已停止，请看日志')
        break
      }
    }
  }
}

/**
 * 收工清痕迹：删掉这一趟跑出来的截图和日志。
 *
 * 只在「点碑成功」这条路上清。连续失败退出时一律保留 —— 出事那一次的证据不能删。
 * crash.log 单独留一份（先读进内存，删完目录再写回去），崩溃是最难复现的一类问题。
 *
 * 注意：这个函数之后【不能再写日志】。Log 每写一行都会 files.ensureDir 把目录建回来，
 * 刚删干净的痕迹立刻又出现一个单行文件。
 */
function cleanTraces() {
  const cfg = config.traces || {}
  if (!cfg.cleanShotsOnFinish && !cfg.cleanLogsOnFinish) return
  const crash = ROOT + '/shots/crash.log'
  let bak = null
  if (cfg.keepCrashLog) {
    try { if (files.exists(crash)) bak = String(files.read(crash)) } catch (e) { bak = null }
  }
  if (cfg.cleanShotsOnFinish) {
    try { files.removeDir(ROOT + '/shots') } catch (e) {}
  }
  if (cfg.cleanLogsOnFinish) {
    try { files.removeDir(ROOT + '/logs') } catch (e) {}
  }
  if (bak !== null) {
    try { files.ensureDir(crash); files.write(crash, bak) } catch (e) {}
  }
}

function finish() {
  if (steleDone) {
    Log.i('丰碑已点亮（终止标记），今天到此收工')
    notify('丰碑已点亮，收工（痕迹稍后清掉）')
  } else if (done >= config.dailyLimit) {
    Log.i('今日玄武堂已做满 ' + config.dailyLimit + ' 次，脚本退出')
    notify('玄武堂今日已做满 ' + config.dailyLimit + ' 次，收工')
  } else {
    Log.w('脚本提前结束，今日完成 ' + done + '/' + config.dailyLimit)
    notify('玄武堂提前结束：' + done + '/' + config.dailyLimit)
  }
  Log.status('结束 ' + done + '/' + config.dailyLimit)
  sleep(1500)
  // 先关悬浮窗，再清痕迹，最后退出；顺序反了会留下一个单行的日志文件
  Log.close()
  if (steleDone) cleanTraces()
  exit()
}

/**
 * 找本项目里其它还在跑的脚本实例。
 * 两个实例同时跑会互相抢点击：一个刚关掉每日活动弹窗，另一个又点「参加」把它打开，
 * 表现为「弹窗总是关不掉」「计数忽前忽后」「前台一会儿是游戏一会儿是微信」。
 *
 * 注意：AutoX 的 engines.all() 每次都会把引擎重新包一层 NativeJavaObject，
 * 所以 `e === engines.myEngine()` 永远不成立，必须用 String(getId()) 比字符串来排除自己。
 * 另外旧实例可能残留成僵尸（例如上一次截图授权框一直没人点，引擎卡在申请里没销毁），
 * 所以不能只报告不处理：调用方要用 forceStop() 把旧实例停掉再继续，而不是自己退出。
 */
function findOtherInstance() {
  try {
    const me = engines.myEngine()
    let mine = null
    try { mine = String(me.getId()) } catch (e0) { mine = null }
    // 拿不到自己的 id 就不做判断，宁可多跑一个实例也不能误杀自己
    if (mine === null) return null
    const all = engines.all()
    // 循环里不能 const（Rhino 只赋值一次）
    for (let i = 0; i < all.length; i++) {
      let e = all[i]
      let eid = null
      try { eid = String(e.getId()) } catch (e1) { eid = null }
      if (eid !== null && eid === mine) continue
      let src = ''
      try { src = String(e.getSource()) } catch (e1) { src = '' }
      // tools/run.js 只是把 main.js require 进来的诊断启动器，它的路径里同样含
      // mhxy-xuanwu，直接按路径匹配会把自己人当成「另一个实例」误杀掉（18:29 实测）。
      if (src.indexOf('/tools/run.js') >= 0) continue
      if (src.indexOf('mhxy-xuanwu') >= 0) return { src: src, id: eid, engine: e }
    }
  } catch (e) {}
  return null
}

/**
 * 申请（或重建）横屏截图通道，成功返回 true。
 *
 * 为什么做成可重入：AutoX 被切到前台时 ScreenCapturer 会失效，之后每次截图都抛
 * "image has been recycled" 或 "ScreenCapturer is not available"。
 * 18:19 那轮就是这么废的 —— 第 6 次做完、AutoX 回到前台，第 7 次连续 3 次全挂在截图上，
 * 而脚本只在启动时申请过一次，自己好不了。现在 loop 里检测到这类错误会再调一次这里。
 */
function initCapture() {
  let savedFlag = null
  if (store) {
    const v = store.get('capLandscape')
    if (v === true || v === false) savedFlag = v
  }
  // 每多试一个 flag 就多弹一次「允许录制」系统授权框（Android 每次 requestScreenCapture 都要用户点），
  // 所以只留【两个真正不同】的候选：记住的那个 + 另一个。
  // 之前是 [savedFlag, true, false, !savedFlag]，savedFlag=false 时等于 [false,true,false,true]，
  // 一次不成要弹四遍授权 —— 用户看到的就是「启动一次弹了两次允许录制」。
  const flags = []
  if (savedFlag === false) { flags.push(false); flags.push(true) }
  else { flags.push(true); flags.push(false) }

  let capOk = false
  let capFlag = null
  for (let i = 0; i < flags.length && !capOk; i++) {
    // 只拉一次游戏：每轮都 ensureGame 会把前台在 AutoX / 游戏之间来回切，
    // 截图通道刚建好就失效，于是又重建又弹授权，死循环。
    if (i === 0) ensureGame()
    if (i > 0) {
      try { images.stopScreenCapturer() } catch (e0) {}
      // 投影被回收后，缓存里那张图已经作废，必须清掉，否则后面 images.pixel 会报
      // "image has been recycled"
      try { eye.release() } catch (e0) {}
      sleep(800)
    }
    if (!requestScreenCapture(flags[i])) {
      // 授权框被打断（切走、误按取消）时这里就是 false，不能当成「拒绝权限」直接退出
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

function main() {
  Log.init()
  Log.i('玄武堂脚本启动 build=' + BUILD + '，dryRun=' + config.dryRun)
  Log.i('关键参数：寻路保护=参加' + (config.delays.walkQuiet / 1000) + 's/任务栏' + (config.delays.walkQuietQuest / 1000) + 's，按钮白字下限=' + config.tealWhiteMin + '，总管对话窗口 y=' + config.points.acceptFixed[1] + '±' + config.acceptStrictY + ' 基准px，稳定性容差=' + config.tealStableTol + ' 基准px，过路弹窗=' + (config.passbyTap ? '点(我要回帮派)' : '不点'))
  notify('玄武堂 build ' + BUILD + ' 启动中…')

  const other = findOtherInstance()
  if (other) {
    // 只停同项目的旧实例（可能是卡在截图授权框里的僵尸引擎），不直接退出自己，
    // 否则僵尸不清掉，用户点多少次运行都会被自己挡回去
    Log.w('发现同项目旧实例 id=' + other.id + '（' + other.src + '），先停掉它再继续')
    notify('发现旧实例，先停掉再继续')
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

  // 无障碍没连上时 click() 会抛「无障碍服务未启动」，整轮全废（17:46 那次就是），
  // 不如在申请截图之前就说清楚，省得用户看半天点击没反应。
  let accOk = false
  try { accOk = !!auto.service } catch (e0) { accOk = false }
  if (!accOk) {
    Log.e('无障碍服务未启动，点击会全部失败。请在 AutoX 里重新打开无障碍后再跑')
    Log.status('无障碍未开，已退出')
    notify('无障碍未开，点击会全部失败，请重开无障碍再跑')
    sleep(2500)
    Log.close()
    exit()
  }

  // 截图必须是横屏 2720x1260。
  //
  // 坑（源码级）：ScreenCapturer 建投影时用的是
  //   width  = ScreenMetrics.getOrientationAwareScreenWidth(orientation)  // LANDSCAPE 时 = deviceScreenHeight
  //   height = ScreenMetrics.getOrientationAwareScreenHeight(orientation) // LANDSCAPE 时 = deviceScreenWidth
  // 而 ScreenMetrics 每个进程只初始化一次。所以如果 AutoX 是在「横屏状态下」被启动的
  // （比如游戏在前台时点开 AutoX），这两个值本身就反了，此时 requestScreenCapture(true)
  // 反而会建出 1260x2720 的竖屏投影，抓到的画面被压扁、全废。
  //
  // 由于这个交换是对称的，此时改传 false 正好能拿到 2720x1260。所以两种 flag 都试，
  // 每次失败先停掉旧投影再重新申请。同时在申请前把游戏顶到前台（游戏横屏锁定）。
  // 因为 ScreenMetrics 每个进程只初始化一次，同一进程里哪一面能拿到横屏是固定的，
  // 所以把上次成功的 flag 记下来，下次先试它，省掉一次授权弹框。
  // 截图通道：启动时申请一次，之后失效了 loop 里会再调 initCapture() 重建
  if (!initCapture()) {
    Log.e('拿不到横屏截图。请回桌面、把手机竖着拿、重新打开 AutoX 后再跑一次')
    Log.status('截图竖屏，已退出')
    notify('拿不到横屏截图，已退出。请竖拿手机重开 AutoX 再跑')
    sleep(2000)
    Log.close()
    exit()
  }

  loadProgress()
  applyDoneOverride()
  if (done >= config.dailyLimit) {
    Log.i('今天已经做过 ' + done + ' 次，直接退出')
    finish()
  }
  Log.i('今日已完成 ' + done + ' 次')
  Log.i('当前状态：活动弹窗=' + isActivityOpen() + ' 对话=' + isTaskDialogUp())
  notify('玄武堂就绪：今日 ' + done + '/' + config.dailyLimit)

  loop()
  finish()
}

try {
  main()
} catch (e) {
  // exit()/手动停止 会抛 ScriptInterruptedException，原样抛出去 = 正常结束
  if (isStopSignal(e)) throw e
  recordCrash('崩溃', e)
  notify('脚本崩了：' + e.message)
}
