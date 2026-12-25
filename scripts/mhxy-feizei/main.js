/**
 * 梦幻西游 · 畅玩服「再续前缘」—— 皇宫飞贼任务自动循环
 *
 * 一轮流程（按用户 2026-12-15 描述 + 6 张参考截图）：
 *   1. 点顶部「活动」→ 每日活动弹窗（页签条淡紫底＝已打开）
 *   2. 左列点「日常活动」（选中后整块变蓝）→ 第一张卡片「皇宫飞贼」点红色「参加」
 *   3. 客户端自动寻路约 10s 到御林军左统领，弹出「请选择要做的事」选项框
 *   4. 点第 2 项「真是无法无天！我这就去帮你把他们抓回来。」
 *   5. 弹出任务确认对话框（「我们得到消息，在傲来国(49,7)的毛贼…」）→ 点右下角 ✕ 关闭
 *   6. 任务栏出现「皇宫飞贼 [战斗]」→ 点描述行，客户端自动寻路
 *      （接任务入口有两个：日常活动「全部」页第一张卡 = 单人版，每日做满 20 次后该卡从
 *        「全部」页消失、换成钟馗捉鬼；满 20 次后改走「日常活动 → 子页签「组队」→ 皇宫飞贼」）
 *   7. 到达后自动进入战斗（战斗画面会藏掉任务栏，开场对话「盗贼：什么人？看招！」要关掉继续打，
 *      只有回到场景后弹出的「大侠饶命…」才是胜利结算，详见 waitBattleEnd）
 *   8. 点右下角 ✕ 关闭结算对话框，任务栏变回「打开活动看看吧」→ 开始下一轮
 *   皇宫飞贼周一至周五 12:00–14:00 开放、**每日 20 次上限**（2026-12-22 实测）：
 *   做到 20 次（或组队入口也接不上）就正常收工；到 14:00 活动结束也收工、清痕迹。
 *
 * 为什么不用 OCR：实机验证 paddle 在 execScriptFile 起的引擎里读不出任何文字，
 * 而按钮位置固定、对话框位置固定，所以改成「固定点 + 同帧多点颜色探针」。
 */

const ROOT = '/sdcard/脚本/mhxy-feizei'
const CRASH = ROOT + '/shots/crash.log'

/**
 * 版本号：每次改完推送就把它 +1。
 * 启动日志第一行会打出来，用来确认设备上跑的到底是哪一版 ——
 * adb push 只换文件，正在跑的实例用的是内存里的旧代码，必须重新点运行才会加载新的。
 */
const BUILD = 2026122502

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

/** 给手机上一个看得见的反馈；只在关键节点用，不要滥用挡画面 */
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
// 最早的一句提示：只要脚本被引擎真的跑起来了，就该看到这个 toast（带版本号）
try { toast('皇宫飞贼 build ' + BUILD + ' 启动中…') } catch (e0) {}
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
try {
  store = storages.create('mhxy_feizei_v1')
} catch (e) {
  recordCrash('打开进度存储失败', e)
}

let done = 0
let running = true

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
 * 活动不限次数，这个 done 只是「今日累计完成」的显示计数；想从某个数接着算时用这个口子改。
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
    // 2026-12-24 踩坑：新实例启动时会对旧实例 forceStop()，旧实例此刻若正好卡在这里的 sleep()，
    // 抛进来的是 ScriptInterruptedException（停止信号）。以前被这里吞成「拉起游戏失败」后照常返回，
    // 旧实例继续跑 → 两个实例互抢子页签点击 / 抢 ScreenCapturer。停止信号必须原样抛出。
    if (isStopSignal(e)) throw e
    Log.e('拉起游戏失败：' + e.message)
  }
}

/* ---------------- 状态探针（纯颜色，不依赖 OCR） ---------------- */

/** 每日活动面板页签条底色：正常态淡紫 / 被压暗的蓝紫；世界画面同位置不满足 */
function isPanelTint(c) {
  // 面板底色 g-r 只有 8~12，而天空/场景 g-r 常有 40 左右
  if ((c.g - c.r) > 22) return false
  if (c.r >= 165 && c.g >= 180 && c.b >= 205 && (c.b - c.r) >= 25) return true
  if (c.r >= 70 && c.r <= 148 && c.g >= 80 && c.g <= 158 &&
      c.b >= 110 && c.b <= 185 && (c.b - c.r) >= 14) return true
  return false
}

/** 每日活动面板底部「活跃度」进度条绿色：真面板实测恒为 (92,183,8) */
function isFooterGreen(c) {
  return Math.abs(c.r - 92) <= 30 &&
    Math.abs(c.g - 183) <= 30 &&
    Math.abs(c.b - 8) <= 35 &&
    (c.g - c.r) >= 60
}

/** 每日活动弹窗开着？两个点同帧都满足且颜色接近；再用底部活跃度绿条复核（挡好友/行囊窗） */
function isActivityOpen(force) {
  const cs = eye.rgbSample(config.probes.activityOpen, force)
  const a = cs[0]
  const b = cs[1]
  if (!isPanelTint(a) || !isPanelTint(b)) return false
  if (Math.abs(a.r - b.r) > 14 || Math.abs(a.g - b.g) > 14 || Math.abs(a.b - b.b) > 14) return false
  // 2026-12-22 踩坑：好友窗口 / 道具行囊窗口也是浅紫底，上面两点完全照过 →
  // 把「不在战斗」当成真（isInBattle 开头会因面板开着短路）进而把战斗中误判成胜利结算。
  // 底部活跃度绿条只有真面板才有，3 个点至少中 2 个才算面板开着。
  const fs = eye.rgbSample(config.probes.activityFooter, false)
  let hit = 0
  for (let i = 0; i < fs.length; i++) {
    if (isFooterGreen(fs[i])) hit++
  }
  return hit >= 2
}

/**
 * 左列「日常活动」页签选中色：整块蓝色底 (104,149,206)/(104,143,208)。
 * 未选中时是浅色 (187,205,243)/(190,208,246)。
 * 必须靠它确认已经切到日常活动页，否则 (1029,249) 在节日活动页也是一个红色「参加」。
 */
function isDailyTint(c) {
  return c.r >= 70 && c.r <= 150 &&
    c.g >= 120 && c.g <= 185 &&
    c.b >= 185 && c.b <= 235 &&
    (c.b - c.r) >= 80 && (c.g - c.r) >= 25
}

function isDailyPage(force) {
  const cs = eye.rgbSample(config.probes.dailyTab, force)
  return isDailyTint(cs[0]) && isDailyTint(cs[1])
}

/**
 * 日常活动页顶部子页签（全部 | 单人 | 组队）选中色：整块蓝底 (64~70, 94~111, 176~193)。
 * 未选中是浅色底 (185~200, 200~213, 246~247)；被对话框压暗时是灰蓝（b-r<70）。
 * 面板会记住上次选中的子页签，所以每次点「参加」前都要确认自己在哪个子页。
 */
function isSubTabBlue(c) {
  if (c.r < 45 || c.r > 125) return false
  if (c.g < 80 || c.g > 150) return false
  if (c.b < 150 || c.b > 230) return false
  return (c.b - c.r) >= 70
}

function isAllSubTab(force) {
  const cs = eye.rgbSample(config.probes.dailySubAll, force)
  return isSubTabBlue(cs[0]) && isSubTabBlue(cs[1])
}

function isTeamSubTab(force) {
  const cs = eye.rgbSample(config.probes.dailySubTeam, force)
  return isSubTabBlue(cs[0]) && isSubTabBlue(cs[1])
}

/** 选项按钮的青色底 (50,98,112) 左右；场景贴图和对话框都有 g-r/b-g 方向不同 */
function isOptionTeal(c) {
  return Math.abs(c.r - 50) <= 22 &&
    Math.abs(c.g - 99) <= 22 &&
    Math.abs(c.b - 113) <= 22 &&
    (c.b - c.g) >= 5 && (c.g - c.r) >= 25
}

/**
 * 「请选择要做的事」选项框开着？四条选项按钮的底色点同帧全中才算。
 * 2026-12-24：探针从 3 点扩到 4 点（每条选项一个点，第 4 点是「我来取消任务！」），
 * 既覆盖了选项框左右两版位置，也能挡掉选项更少的别的活动对话框。
 */
function isOptionDialog(force) {
  const cs = eye.rgbSample(config.probes.optionTeal, force)
  if (cs.length < 3) return false
  for (let i = 0; i < cs.length; i++) {
    if (!isOptionTeal(cs[i])) return false
  }
  return true
}

/** 底部 NPC 对话框深藏青底：(37~40, 49~58, 63~72) */
function isDialogBg(c) {
  if (c.r < 26 || c.r > 60) return false
  if (c.g < 40 || c.g > 75) return false
  if (c.b < 50 || c.b > 90) return false
  if ((c.g - c.r) < 6 || (c.g - c.r) > 28) return false
  if ((c.b - c.g) < 5 || (c.b - c.g) > 30) return false
  return (c.b - c.r) >= 12
}

/** 底部 NPC 对话框（任务确认框 / 毛贼对话框 / 选项框下面的对话）开着？ */
function isBottomDialog(force) {
  const cs = eye.rgbSample(config.probes.dialogBg, force)
  return isDialogBg(cs[0]) && isDialogBg(cs[1]) && isDialogBg(cs[2])
}

/**
 * 战斗回合牌（顶部中间「第 N 回合」纯色暗底）的像素。
 * 为什么需要它：战斗中任务栏会被战斗界面遮住，旧判据「底部对话框 && 没任务」会把
 * 战斗开场对话（「盗贼：什么人？看招！」）误当成胜利结算框。
 * 阈值收紧到三通道和 <= 95：实测 7 张战斗帧该点组为 5~60，
 * 非战斗帧（含被对话框压暗的场景、活动面板上的选项框）最低 103，留足余量。
 */
function isBattleTint(c) {
  if (c.r > 70 || c.g > 90 || c.b > 95) return false
  return (c.r + c.g + c.b) <= 95
}

/** 正在战斗中？ */
function isInBattle(force) {
  // force=true 时先刷新帧缓存，下面所有探针复用这一帧，避免「一个点读到开、一个点读到关」。
  if (force) eye.shot(true)
  // 每日活动弹窗开着时顶部也有暗色区域，实测会凑够回合牌命中数（13:47 误点钟馗后
  // 因此在面板上被当成「战斗中」空等 300s），面板开着直接判不在战斗。
  if (isActivityOpen(false)) return false
  // 2026-12-23 12:59 踩坑：「选择召唤兽自动技能」窗口弹出时整屏被压暗（含回合牌），
  // 回合牌白字变灰（b16_vic 帧白色占比 0.000），下面的白字复核会把真战斗判成不在战斗 →
  // 开场对话关掉后被误判成「其实是胜利结算框」，第 16 次提前记了完成、实际战斗还在打。
  // 该窗口本身就是战斗标志（无弹窗帧 petAuto 三点全不中），先判它直接算战斗中。
  if (isPetAutoWin(false)) return true
  // 2026-12-23 踩坑：6 点暗底探针在「大唐境外」暗色树影场景上命中 4~6 点，世界场景被当成
  // 「战斗中」→ 胜利/毛贼 NPC 对话框被当「战斗中对话」关掉，随后空等 300s 超时，丢了一轮。
  // 先用回合牌区域「白字 + 暗底」占比复核：世界暗场景只有暗没有白字，直接判不在战斗。
  const bp = config.probes.battleBadge
  const w = eye.whiteInk(bp.region)
  if (w < bp.whiteMin) return false
  const d = eye.darkInk(bp.region, bp.darkMaxSum)
  if (d < bp.darkMin) return false
  const cs = eye.rgbSample(config.probes.battleRound, false)
  let hit = 0
  for (let i = 0; i < cs.length; i++) {
    if (isBattleTint(cs[i])) hit++
  }
  return hit >= config.probes.battleHitMin
}

/** 战斗中误触「自动」弹出的「选择召唤兽自动技能」窗口（浅蓝底 + 防御/攻击）开着？ */
function isPetAutoWin(force) {
  const cs = eye.rgbSample(config.probes.petAuto, force)
  const m = cs[0]
  for (let i = 0; i < cs.length; i++) {
    let c = cs[i]
    if (c.r < 140 || c.r > 190 || c.g < 160 || c.b < 200) return false
    if ((c.g - c.r) < 8 || (c.b - c.g) < 30) return false
    if (Math.abs(c.r - m.r) > 16 || Math.abs(c.g - m.g) > 16 || Math.abs(c.b - m.b) > 16) return false
  }
  return true
}

/**
 * 任务栏里挂着「皇宫飞贼」吗？命中时返回命中的布局对象（A/B），否则 null。
 *
 * 成对判据：红底「战斗」角标 + 绿色标题「皇宫飞贼」在同一套纵向布局里都成立。
 * 实机 2026-12-15 发现任务栏会多一行「剩余X分钟」，把任务整体下顶 74 个基准像素，
 * 所以准备了两套布局探针（见 config.questProbe.layouts），任一套成立即可。
 * 多套探针必须在同一帧里判定：第一次调用按 force 取帧，后面复用 250ms 帧缓存。
 */
function detectQuest(force) {
  const layouts = config.questProbe.layouts
  for (let i = 0; i < layouts.length; i++) {
    // 循环体内必须用 let/var，不能用 const：
    // Rhino 1.7.14 的 const 只认第一次赋值，第 2 次迭代 L 仍是布局 A，
    // 会导致布局 B（有「剩余X分钟」行）永远测不到。
    let L = layouts[i]
    let red = eye.redRatio(L.badge, config.questProbe.step, (i === 0) ? force : false)
    if (red < config.questProbe.redMin) continue
    let green = eye.greenRatio(L.title, config.questProbe.step, false)
    if (green >= config.questProbe.greenMin) return L
  }
  return null
}

function hasQuest(force) {
  return !!detectQuest(force)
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
    // waitCond 内部把异常吞成 false，这里强采一次让截图错误的异常冒出去重建
    isActivityOpen(true)
    // 打不开通常是屏幕上有浮层（侧边格子菜单之类）把点击吃掉了，点空处收浮层
    Log.w('活动弹窗没打开（第 ' + i + ' 次），点空处收浮层后重试')
    hand.tapPoint('safeTap', '点空处收浮层')
    sleep(1000)
  }
  return false
}

/* ---------------- 第 2 步：日常活动 → 皇宫飞贼 参加 ---------------- */

/**
 * 切到左列「日常活动」页并确认选中（只有确认在「日常活动」页才点「参加」，
 * 否则会点到节日活动页同位置的红色按钮）。
 */
function ensureDailyTab() {
  if (!isActivityOpen(true)) {
    Log.w('进日常活动页之前弹窗已经关了，重新打开')
    if (!openActivity()) return false
  }
  let okDaily = false
  for (let i = 1; i <= 3 && running; i++) {
    hand.tapPoint('dailyTab', '日常活动页签')
    sleep(config.delays.uiSettle)
    if (isDailyPage(true)) {
      okDaily = true
      break
    }
    if (!isActivityOpen(true)) {
      Log.w('点完左侧页签弹窗不见了，重开后再点一次')
      if (!openActivity()) return false
    }
    Log.w('还没切到日常活动页（第 ' + i + ' 次），再点一次页签')
  }
  if (!okDaily) {
    Log.e('没能切到「日常活动」页（探针 ' + probeText(config.probes.dailyTab) + '）')
    saveShot('daily-tab-fail-' + (done + 1))
    return false
  }
  return true
}

/**
 * 切日常活动页顶部的子页签：'all' = 全部（单人版皇宫飞贼在第一张卡），
 * 'team' = 组队（组队版皇宫飞贼的卡片位置不固定，见 config.points.teamFeizeiJoinBtns 候选表）。
 * 面板会记住上次选中的子页签，所以每轮都要先确认/切换，不能假设默认在「全部」。
 */
function switchSubTab(kind) {
  let isFn = (kind === 'team') ? isTeamSubTab : isAllSubTab
  let pt = (kind === 'team') ? 'dailySubTeam' : 'dailySubAll'
  let name = (kind === 'team') ? '组队' : '全部'
  let probes = (kind === 'team') ? config.probes.dailySubTeam : config.probes.dailySubAll
  if (isFn(true)) return true
  for (let i = 1; i <= 3 && running; i++) {
    hand.tapPoint(pt, '子页签「' + name + '」')
    sleep(config.delays.uiSettle)
    if (isFn(true)) {
      Log.i('已切到日常活动-「' + name + '」子页签')
      return true
    }
    if (!isActivityOpen(true)) {
      Log.w('点子页签把活动弹窗点没了，重开后重试')
      if (!openActivity()) return false
      if (!ensureDailyTab()) return false
    }
    Log.w('还没切到「' + name + '」子页签（第 ' + i + ' 次），再点一次')
  }
  Log.e('切不到「' + name + '」子页签' + probeText(probes))
  return false
}

/**
 * 点某张皇宫飞贼卡片的「参加」后，等出现以下结果之一：
 *   'option'  —— 弹出「请选择要做的事」选项框（单人版：先自动寻路约 10s 到御林军左统领）
 *   'quest'   —— 任务栏直接挂上了皇宫飞贼（若组队版免选项直接给任务）
 *   'dialog'  —— 先弹了底部对话框/提示（多半点到了别的活动卡片）
 *   'timeout' —— 超时没反应（卡片不在这个位置/没有参加按钮）
 */
function waitJoinResult(maxMs) {
  let end = Date.now() + maxMs
  let k
  while (Date.now() < end && running) {
    if (isOptionDialog(true)) return 'option'
    if (hasQuest(false)) return 'quest'
    if (isBottomDialog(false)) {
      // 2026-12-22 12:01:25 实测踩坑：点击「参加」后自动寻路到 NPC，底部对话先出现、
      // 「请选择要做的事」选项框晚一点才画出来（或刚好差一帧），旧逻辑只隔 600ms 复采一次，
      // 没等到就判成「dialog（误点了别的活动）」→ 把真正的接任务对话 ✕ 关掉 → 白绕一圈组队入口还失败。
      // 现在给足最多 5s（10×500ms）反复确认：选项框/任务栏任意一个出现都按正常结果返回；
      // 底部对话本身消失（普通提示自动消失等）也提前收手，最后仍是 dialog 才按误点处理。
      for (k = 0; k < 10 && running; k++) {
        sleep(500)
        if (isOptionDialog(true)) return 'option'
        if (hasQuest(false)) return 'quest'
        if (!isBottomDialog(false)) break
      }
      if (isOptionDialog(true)) return 'option'
      if (hasQuest(false)) return 'quest'
      return 'dialog'
    }
    sleep(500)
  }
  return 'timeout'
}

/**
 * 从指定入口点「参加」，并完成「选项框 → 选第 2 项 → 关任务确认框 → 关每日活动弹窗 →
 * 确认任务栏挂着皇宫飞贼」。
 * entry: 'all' = 全部页第一张卡（单人版皇宫飞贼）；'team' = 组队页（组队版皇宫飞贼）。
 * candIdx: 组队页卡片位置不固定（12-15 标定在右下角，12-24 周四实测在左上第一张），
 *          按 config.points.teamFeizeiJoinBtns 的候选下标依次点；主循环负责换候选前重开面板、切回组队页。
 * 返回 true = 任务已挂上、活动弹窗已关好，可以直接 runQuest()。
 */
/** 最近一次 joinFromEntry 里 waitJoinResult 的原始结果（'option'/'quest'/'dialog'/'timeout'），
 *  调用方用来判断「组队入口是不是也不给接了（今日做满）」 */
let lastJoinRes = ''

/* ---------------- 皇宫飞贼卡片定位：6 格图标 16×16 模板匹配（2026-12-25 加） ---------------- */

/**
 * 每个卡片格子的 256 个采样点（基准坐标）预先算好，口径与 config.iconTemplate 生成时一致：
 * 以格子中心为心、half 为半宽，16×16 网格每格心取一个像素。
 */
const CELL_PTS = (function () {
  const im = config.cardGrid.iconMatch
  const cells = config.cardGrid.cells
  const step = (im.half * 2) / im.grid
  const out = []
  for (let c = 0; c < cells.length; c++) {
    let pts = []
    for (let j = 0; j < im.grid; j++) {
      for (let i = 0; i < im.grid; i++) {
        pts.push([
          cells[c].cx - im.half + (i + 0.5) * step,
          cells[c].cy - im.half + (j + 0.5) * step
        ])
      }
    }
    out.push(pts)
  }
  return out
})()

/** 拿一格的 256 个采样色和一套模板算 MAD（0~255 通道平均绝对差） */
function madWith(cs, tpl) {
  let s = 0
  for (let k = 0; k < cs.length; k++) {
    let c = cs[k]
    s += Math.abs(c.r - tpl[k * 3]) + Math.abs(c.g - tpl[k * 3 + 1]) + Math.abs(c.b - tpl[k * 3 + 2])
  }
  return s / (cs.length * 3)
}

/**
 * 6 格里找最像皇宫飞贼的格子：每格只采一次色（同一帧），同时对两套模板算 MAD：
 *   - 常规模板 iconTemplate     ：MAD ≤ maxMad 才认；
 *   - 完成角标模板 iconTemplateDone：MAD ≤ maxMadDone 才认（5/5 做满后卡片左下多绿色「完成」角标）。
 * 实测真卡 0.0、其余格最低 37.6；两套都过线取 MAD 更小的那格；都不过线返回 null。
 */
function findFeizeiCard(force) {
  const cells = config.cardGrid.cells
  const im = config.cardGrid.iconMatch
  let bestIdx = -1
  let bestMad = 999
  let bestKind = ''
  let i, m0, m1
  for (i = 0; i < cells.length; i++) {
    // 循环体内必须用 let/var，不能用 const（Rhino 1.7.14 的 const 只认第一次赋值）
    let cs = eye.rgbSample(CELL_PTS[i], (i === 0) ? !!force : false)
    m0 = madWith(cs, config.iconTemplate)
    m1 = madWith(cs, config.iconTemplateDone)
    Log.i('图标匹配 ' + cells[i].name + ' MAD=' + m0.toFixed(1) + '（完成角标 ' + m1.toFixed(1) + '）')
    if (m0 <= im.maxMad && m0 < bestMad) {
      bestMad = m0
      bestIdx = i
      bestKind = '常规'
    }
    if (m1 <= im.maxMadDone && m1 < bestMad) {
      bestMad = m1
      bestIdx = i
      bestKind = '完成角标'
    }
  }
  if (bestIdx >= 0) {
    return { index: bestIdx, cell: cells[bestIdx], mad: bestMad, kind: bestKind }
  }
  return null
}

/** 由卡片格子算它的「参加」按钮中心（基准坐标） */
function cardJoinPoint(cell) {
  const g = config.cardGrid
  return [g.joinCols[cell.col], g.joinRows[cell.row]]
}

function joinFromEntry(entry, candIdx, card) {
  let cands = (entry === 'team')
    ? (config.points.teamFeizeiJoinBtns || [config.points.teamFeizeiJoinBtn])
    : [config.points.feizeiJoinBtn]
  let ci = candIdx || 0
  let p = null
  let tag = (entry === 'team') ? '组队-皇宫飞贼' : '皇宫飞贼'
  if (card) {
    p = cardJoinPoint(card.cell)
    tag += '(模板' + card.cell.name + ')'
  } else {
    p = cands[ci] || cands[0]
    if (cands.length > 1) tag += '(候选' + (ci + 1) + ')'
  }
  // 点参加后（单人版）会自动寻路，期间点任何地方都会打断寻路
  hand.tap(Math.round(p[0] * eye.sx()), Math.round(p[1] * eye.sy()), tag + '「参加」')
  hand.lockout(config.delays.walkQuiet)
  sleep(config.delays.uiSettle)
  Log.i('等「' + tag + '」参加的结果（选项框 / 直接接取 / 误点别的活动）')
  let res = waitJoinResult(config.delays.dialogWait)
  Log.i(tag + '参加结果=' + res)
  lastJoinRes = res
  if (res === 'option') {
    if (!acceptOption()) return false
    if (!closeConfirm()) return false
  } else if (res === 'quest') {
    Log.i('点参加后任务栏直接挂上了任务，不需要选选项')
  } else {
    // 点到的不是皇宫飞贼（单人版做满 5/5 后该卡片会从「全部」页消失，
    // 同位置的「参加」变成了钟馗捉鬼等别的活动）→ 关掉误弹出的对话框再换入口
    saveShot('join-dialog-' + (done + 1))
    if (isBottomDialog(true)) closeDialogUntilGone('误点活动的对话')
    return false
  }
  // 正常情况下点参加后活动面板已经自己关了；万一还开着必须先关掉
  if (!ensureActivityClosed()) return false
  if (!eye.waitCond(hasQuest, 10000, 600)) {
    saveShot('no-quest-' + (done + 1))
    Log.w(tag + '：活动弹窗关掉后任务栏没有皇宫飞贼')
    return false
  }
  return true
}

/* ---------------- 第 3-4 步：等选项框 → 点第 2 项 ---------------- */

/**
 * 等「请选择要做的事」选项框出现，并点第 2 项：
 *   「真是无法无天！我这就去帮你把他们抓回来。」
 * 选项框固定四行，但横向位置会漂（见 config.probes.optionTeal 注释），用四条选项的青色底
 * （4 点探针，含第 4 条「我来取消任务！」）确认它真的开着再点。
 */
function acceptOption() {
  Log.i('等 NPC 选项框（参加后自动寻路约 10s）')
  if (!eye.waitCond(isOptionDialog, config.delays.dialogWait, 600)) {
    Log.w('没等到「请选择要做的事」选项框（如果是身上已有任务，参加不会弹对话）')
    return false
  }
  for (let i = 1; i <= 4 && running; i++) {
    let left = hand.quietLeft()
    if (left > 0) {
      // 寻路保护期内不能点；对话是 NPC 弹的，不会自己消失，等得起
      Log.i('寻路保护中，等 ' + Math.ceil(left / 1000) + 's 再点领取任务选项')
      sleep(left + 200)
    }
    if (!isOptionDialog(true)) {
      Log.w('选项框在等待期间不见了（第 ' + i + ' 次）')
      return false
    }
    hand.tapPoint('optionReply2', '真是无法无天！我这就去帮你把他们抓回来。')
    sleep(1200)
    if (!isOptionDialog(true)) {
      Log.i('已选「真是无法无天…」，选项框消失，等待任务确认对话')
      return true
    }
    Log.w('点完选项框还在（第 ' + i + ' 次），重试')
  }
  Log.e('选项框点了仍在，领取任务失败')
  return false
}

/* ---------------- 通用：关对话框 ---------------- */

/** 连续两次采样都说没有底部对话框，才算真关掉（避开关闭淡出动画） */
function dialogGoneForSure() {
  if (isBottomDialog(true)) return false
  sleep(1200)
  return !isBottomDialog(true)
}

/** 连续两次采样都说活动弹窗关着 */
function closedForSure(fn) {
  if (fn(true)) return false
  sleep(1200)
  return !fn(true)
}

/**
 * 点底部对话框右下角 ✕ 直到它消失，最多 4 次。
 * 连点多次也能应付「关掉一个又弹一个」的串行对话框。
 */
function closeDialogUntilGone(tag) {
  for (let i = 1; i <= 4 && running; i++) {
    let left = hand.quietLeft()
    if (left > 0) {
      Log.i('寻路保护中，等 ' + Math.ceil(left / 1000) + 's 再关' + tag)
      sleep(left + 200)
    }
    // 等待期间对话框可能已经自己消失；这时绝不能盲点 ✕ —— 那个坐标在没对话框时
    // 正好落在右下角「好友」图标上（2026-12-22 13:11 实测），会把好友窗口点出来。
    if (!isBottomDialog(true)) {
      Log.i(tag + '等的时候已经自己消失，不用点 ✕')
      return true
    }
    hand.tapPoint('dialogCloseX', '关闭' + tag + '(' + i + ')')
    sleep(config.delays.uiSettle)
    if (dialogGoneForSure()) {
      Log.i(tag + '已关闭')
      return true
    }
    Log.w(tag + '还在（第 ' + i + ' 次）')
  }
  Log.e(tag + '关不掉')
  return false
}

/* ---------------- 第 5 步：关闭任务确认对话框 ---------------- */

function closeConfirm() {
  sleep(config.delays.settleWait)
  if (!isBottomDialog(true)) {
    Log.w('选项框消失后没看到任务确认对话框')
    return false
  }
  return closeDialogUntilGone('任务确认对话框')
}

/* ---------------- 第 6 步：确保活动面板没挡路 ---------------- */

function closeActivity() {
  sleep(config.delays.uiSettle)
  if (closedForSure(isActivityOpen)) {
    Log.i('每日活动弹窗已关闭')
    return true
  }
  for (let i = 1; i <= 4 && running; i++) {
    hand.tapPoint('activityCloseX', '关每日活动弹窗(' + i + ')')
    sleep(config.delays.uiSettle)
    if (closedForSure(isActivityOpen)) {
      Log.i('每日活动弹窗已关闭' + probeText(config.probes.activityOpen))
      return true
    }
  }
  Log.e('每日活动弹窗关不掉' + probeText(config.probes.activityOpen))
  return false
}

function ensureActivityClosed() {
  if (!isActivityOpen(true)) return true
  Log.w('每日活动弹窗还开着，先关掉，免得吃掉后面的点击')
  return closeActivity()
}

/* ---------------- 第 7 步：点任务栏寻路 → 等战斗结束 → 关毛贼对话框 ---------------- */

/** 把当前画面存一张到 shots/，打偏或卡住时能事后校准 */
function saveShot(tag) {
  try {
    const img = captureScreen()
    const p = ROOT + '/shots/' + tag + '-' + todayKey() + '-' + Date.now() + '.png'
    files.ensureDir(p)
    images.save(img, p)
    // 不 recycle：captureScreen() 给的是 ScreenCapturer 内部缓存的 ImageWrapper，
    // recycle 掉之后紧接着的探针会抛 "image has been recycled"，丢引用即可。
    Log.i('画面已存 ' + p)
  } catch (e) {
    Log.w('存画面失败：' + e.message)
  }
}

/** 把一组探针点的实时颜色写进日志，判据错了一眼能看出来（同帧取色） */
function probeText(pts) {
  const cs = eye.rgbSample(pts, false)
  let s = '（探针'
  for (let i = 0; i < cs.length; i++) {
    s += ' ' + cs[i].r + ',' + cs[i].g + ',' + cs[i].b
  }
  return s + '）'
}

/**
 * 等这场战斗真正结束并完成结算（点完红字寻路后、启动时已经在战斗里都走这里）。
 *
 * 判据分两层（2026-12-15 实机踩坑后定的）：
 *   1) 战斗中用顶部「第 N 回合」回合牌（isInBattle）识别：战斗画面会整块藏掉任务栏，
 *      此时「底部对话框 && 任务栏没任务」会被战斗开场对话「盗贼：什么人？看招！」骗到，
 *      所以战斗中出现的底部对话框只是过场对话，点 ✕ 关掉继续打，不算胜利；
 *      战斗中出现「选择召唤兽自动技能」窗口（误触「自动」）就点「攻击」恢复自动战斗。
 *   2) 回到场景（回合牌消失）后，「底部结算对话框（大侠饶命） && 任务栏已清空」才是胜利；
 *      点 ✕ 关掉后还要确认任务栏保持清空。
 */
function waitBattleEnd() {
  const end = Date.now() + config.delays.battleWait
  while (Date.now() < end && running) {
    sleep(2500)
    if (isInBattle(true)) {
      if (isPetAutoWin(false)) {
        Log.i('出现「选择召唤兽自动技能」窗口，点「攻击」恢复自动战斗')
        hand.tap(Math.round(config.points.petAutoAttack[0] * eye.sx()),
          Math.round(config.points.petAutoAttack[1] * eye.sy()), '召唤兽自动技能-攻击')
        sleep(1500)
        continue
      }
      if (isBottomDialog(false)) {
        // 回合牌还在，先按战斗中的开场/过场对话处理；但 2026-12-15 13:01 踩过坑：
        // 胜利结算框弹出时整屏被压暗，旧探针把暗场景误判成还在战斗，结算框被当对话点 ✕ 关掉。
        // 所以关掉后必须复核一次：画面恢复亮度后若已不在战斗、任务栏仍空，那就是结算框。
        Log.i('战斗中对话（开场/过场），点 ✕ 关掉继续打；关完会复核是不是其实已经胜利结算')
        saveShot('battle-dlg-' + (done + 1))
        let closed = closeDialogUntilGone('战斗中对话')
        if (closed) {
          sleep(1500)
          if (!isInBattle(true) && !hasQuest(false)) {
            // 再确认一次，避开战斗出场/入场的过渡帧
            sleep(1500)
            if (!isInBattle(true) && !hasQuest(false)) {
              Log.i('关掉对话框后已不在战斗、任务栏仍空 → 刚才那个其实是胜利结算框，按本轮完成处理')
              saveShot('victory-' + (done + 1))
              return true
            }
          }
        }
        sleep(1000)
        continue
      }
      continue
    }
    // 不在战斗中：先强制取帧看底部对话框，hasQuest 复用同一帧（250ms 缓存）
    if (isBottomDialog(true)) {
      if (!hasQuest(false)) {
        // 2026-12-22 12:02:29 实测踩坑：战斗切入有 1~2s 过渡帧 —— 世界 HUD/任务栏还在且面板
        // 滑到画面中间、回合牌探针落空（6 点 0 命中）、底部是战斗开场对话「什么人？看招！」；
        // 三个判据同时翻车，被当成「回到场景 + 任务栏清空 + 结算框」→ 误判胜利、把开场对话关掉、
        // 一场战斗被计成 2 次（第 1 次误判 + 第 2 次走「当前正在战斗中」等到真结算）。
        // 真结算框（大侠饶命）会一直停在那里等玩家点 ✕；过渡帧最多 1~2s 就切到正常战斗帧。
        // 所以这里隔 2s 再复核一次：复核时「又在战斗中」或「任务栏又挂着皇宫飞贼」就不算胜利。
        sleep(2000)
        let reBattle = isInBattle(true)
        let reQuest = hasQuest(false)
        if (reBattle || reQuest) {
          Log.w('刚才那帧像战斗切入过渡帧（复核：' + (reBattle ? '已在战斗中' : '任务栏又挂着皇宫飞贼') + '），不是结算，继续等战斗')
          continue
        }
        Log.i('战斗结束：已回到场景、任务栏已清空、结算对话框弹出')
        saveShot('victory-' + (done + 1))
        if (!closeDialogUntilGone('毛贼对话框')) return false
        // 关掉对话框后任务栏应保持「打开活动看看吧」；若还挂着任务，说明这轮其实没完
        if (!eye.waitCond(function () { return !hasQuest() }, 6000, 500)) {
          Log.w('对话框关了但任务栏还挂着皇宫飞贼，本轮按未完成处理')
          return false
        }
        return true
      }
      // 任务栏还挂着任务时弹出的底部对话框不是结算框（如 04-confirm 确认框），关掉继续等
      Log.w('底部对话框出现但任务栏还挂着任务，关掉它继续等战斗')
      closeDialogUntilGone('非结算对话')
      continue
    }
  }
  Log.e('等待战斗结束超时（' + Math.round(config.delays.battleWait / 1000) + 's）；当前：' +
    (isInBattle(true) ? '仍在战斗中' : '不在战斗') + '，' +
    (hasQuest(false) ? '任务栏仍有皇宫飞贼' : '任务栏无任务'))
  saveShot('battle-timeout-' + (done + 1))
  return false
}

/**
 * 做当前这一轮：
 *   1) 确认任务栏挂着皇宫飞贼
 *   2) 点任务栏红色目标字 → 自动寻路 → 进入战斗
 *   3) 等 waitBattleEnd() 真正打完并关掉结算框
 */
function runQuest() {
  // 2026-12-25 13:16 踩坑：脚本启动时每日活动面板还开着、任务栏又挂着皇宫飞贼（之前手动接的），
  // hasQuest 分支直接进 runQuest 点任务栏红字 → 点击被活动面板吃掉，寻路没触发，白等 5 分钟撞超时。
  // 所以点任务栏红字之前，先把还开着的活动面板关掉。
  if (!ensureActivityClosed()) {
    Log.e('每日活动弹窗关不掉，它挡着任务栏红字，没法点自动寻路')
    return false
  }
  let layout = null
  if (!eye.waitCond(function () { layout = detectQuest(true); return !!layout }, 8000, 500)) {
    // waitCond 会把异常吞成 false，这里再强采一次让截图错误能冒到 loop 去重建
    layout = detectQuest(true)
  }
  if (!layout) {
    Log.e('任务栏里没有皇宫飞贼任务，点不了自动寻路')
    saveShot('no-quest-' + (done + 1))
    return false
  }
  saveShot('quest-' + (done + 1))
  // 点任务栏里的红色目标文字（毛贼/盗宝贼…）触发客户端自动寻路。
  // 不同任务的描述行数一样、位置固定，红色目标字在 redArea 那一行里；
  // 用红色像素包围盒中心点击，名字长短变化也不会点偏。
  let box = null
  try {
    box = eye.redBox(layout.redArea, true)
  } catch (e) {
    Log.w('定位任务栏红字失败：' + e.message)
  }
  if (box) {
    Log.i('任务栏布局=' + layout.name + '，红字包围盒基准 (' +
      (Math.round(box.x0 / eye.sx())) + ',' + (Math.round(box.y0 / eye.sy())) + ')~(' +
      (Math.round(box.x1 / eye.sx())) + ',' + (Math.round(box.y1 / eye.sy())) + ')，点中心 @' + box.cx + ',' + box.cy)
    hand.tap(box.cx, box.cy, '任务栏红字(自动寻路)')
  } else {
    Log.w('任务栏没扫到红字，按布局 ' + layout.name + ' 的兜底点点击')
    hand.tap(Math.round(layout.click[0] * eye.sx()), Math.round(layout.click[1] * eye.sy()), '任务栏红字(兜底)')
  }
  hand.lockout(config.delays.walkQuiet)
  sleep(2500)
  return waitBattleEnd()
}

/* ---------------- 兜底 ---------------- */

/** 循环开头：把屏幕上遗留的对话框关掉（上次中断、脚本停止时留下的） */
function dismissLeftover() {
  try {
    if (isOptionDialog(true) || isBottomDialog(true)) {
      Log.w('发现屏幕上有遗留对话框，先关掉')
      closeDialogUntilGone('遗留对话框')
    }
  } catch (e) {
    Log.w('清理遗留对话框失败：' + e.message)
  }
}

function recover() {
  try {
    // 战斗中不要乱点：交给下一轮的 isInBattle 分支安静等战斗结束
    if (isInBattle(true)) {
      Log.w('当前仍在战斗中，兜底不做任何点击')
      return
    }
    if (isOptionDialog(true) || isBottomDialog(true)) {
      closeDialogUntilGone('兜底对话框')
    }
    if (isActivityOpen(true)) {
      hand.tapPoint('activityCloseX', '关活动弹窗')
      sleep(1000)
    }
    sleep(800)
  } catch (e) {
    Log.e('兜底失败：' + e.message)
  }
}

/* ---------------- 主循环 ---------------- */

function completeRound() {
  done++
  saveProgress()
  Log.i('完成第 ' + done + ' 次（今日累计 ' + done + ' 次）')
  Log.status('已完成 ' + done + ' 次')
  notify('皇宫飞贼完成 ' + done + ' 次')
}

/**
 * 现在的本地时间在不在皇宫飞贼开放时段（周一至周五 12:00–14:00）：
 *   'open'   时段内，可以刷
 *   'before' 今天是工作日但还没到 12:00，等一会就到
 *   'closed' 已过 14:00 或是周末，今天/现在不会开了
 */
function windowState(now) {
  let d = now || new Date()
  let wd = d.getDay()
  let mins = d.getHours() * 60 + d.getMinutes()
  let s = config.schedule.startHour * 60
  let e = config.schedule.endHour * 60
  if (wd >= 1 && wd <= 5) {
    if (mins < s) return 'before'
    if (mins < e) return 'open'
  }
  return 'closed'
}

/** 距 14:00 活动结束还剩多少分钟（日志/状态栏显示用） */
function minutesToEnd() {
  let d = new Date()
  let e = config.schedule.endHour * 60
  let left = e - (d.getHours() * 60 + d.getMinutes())
  return left > 0 ? left : 0
}

/** 工作日 12:00 前启动：一边打状态一边等到点，到点自动开始 */
function waitUntilOpen() {
  Log.i('还没到皇宫飞贼开放时间（周一至周五 ' + config.schedule.startHour + ':00-' +
    config.schedule.endHour + ':00），等到 ' + config.schedule.startHour + ':00 自动开始')
  while (running && windowState() === 'before') {
    let d = new Date()
    let t = new Date(d.getTime())
    t.setHours(config.schedule.startHour, 0, 0, 0)
    let left = t.getTime() - d.getTime()
    Log.status('等待活动开放，还剩 ' + Math.ceil(left / 60000) + ' 分钟')
    sleep(Math.min(left, 30000) + 300)
  }
}

function loop() {
  let fail = 0
  let capFix = 0
  while (running) {
    let st = windowState()
    if (st === 'before') {
      waitUntilOpen()
      st = windowState()
    }
    if (st !== 'open') return 'closed'
    Log.status('累计完成 ' + done + ' 次，距 14:00 结束约 ' + minutesToEnd() + ' 分钟')
    Log.i('———— 第 ' + (done + 1) + ' 次开始（距 14:00 结束约 ' + minutesToEnd() + ' 分钟）————')
    try {
      ensureGame()
      // 寻路保护期内不做任何操作：点一下就会让正在跑的自动寻路作废
      let quietLeft = hand.quietLeft()
      if (quietLeft > 0) {
        Log.i('寻路保护中，等 ' + Math.ceil(quietLeft / 1000) + 's 再开始新一轮')
        sleep(quietLeft + 200)
      }
      // 已经在战斗中（上次运行中途退出/手动开打）：不点活动、不重复领任务，
      // 安静等这场打完并把结算框处理掉，再记一次完成
      if (isInBattle(true)) {
        Log.w('当前正在战斗中，只等这场战斗结束并结算，不点活动、不重复领任务')
        if (!waitBattleEnd()) throw new Error('进行中的战斗没有正常结算')
        completeRound()
        fail = 0
        capFix = 0
        continue
      }
      dismissLeftover()
      // 身上已经挂着皇宫飞贼：直接去做，别再点「参加」重复领
      if (hasQuest(true)) {
        Log.w('任务栏已挂着皇宫飞贼，直接去完成，不再重复领')
        if (!runQuest()) throw new Error('身上那轮皇宫飞贼没做完')
        completeRound()
        fail = 0
        capFix = 0
        continue
      }
      if (!openActivity()) throw new Error('打不开每日活动弹窗')
      if (!ensureDailyTab()) throw new Error('进不了日常活动页')
      // 入口 1：日常活动「全部」页第一张卡 = 单人版皇宫飞贼（每日做满 20 次后该卡消失、换成钟馗捉鬼）
      // 2026-12-22 教训：满 20 次后还照旧点固定点，点到的是钟馗捉鬼的「参加」→ 角色直接进了钟馗捉鬼流程。
      // 所以计数到上限后跳过「全部」页，直接走「日常活动 → 组队 → 皇宫飞贼」。
      let joined = false
      let soloSkipped = false
      if (done >= config.soloDailyLimit) {
        soloSkipped = true
        Log.w('今日已完成 ' + done + ' 次（单人版每日上限 ' + config.soloDailyLimit + ' 次），跳过「全部」页，直接走「组队」页的皇宫飞贼')
      } else if (switchSubTab('all')) {
        joined = joinFromEntry('all')
      }
      if (!joined) {
        // 入口 2：「全部」页同一位置会点到别的活动（实测是钟馗捉鬼）时，
        // 按用户 2026-12-15 确认的规则改走「日常活动 → 组队 → 皇宫飞贼」接任务
        if (!soloSkipped) {
          Log.w('「全部」页的单人皇宫飞贼没接上（做满 5/5 或 20 次后卡片会消失），改走「组队」页的皇宫飞贼')
        }
        if (!isActivityOpen(true)) {
          if (!openActivity()) throw new Error('打不开每日活动弹窗（组队入口前）')
        }
        if (!ensureDailyTab()) throw new Error('进不了日常活动页（组队入口前）')
        if (!switchSubTab('team')) throw new Error('切不到日常活动-组队子页签')
        // 2026-12-24 踩坑：组队页卡片排布不固定（12-15 在右下角、12-24 周四在左上第一张，
        // 右下角换成了「天降辰星 20:00开启」），旧固定点 (1500,549) 点过去毫无反应。
        // 2026-12-25 又踩坑：组队页皇宫飞贼跑到左下 r3c1（(1029,538)），候选表两点全点空 →
        // 被误判「今日已做满」提前收工（其实 20 次后照样能接）。
        // 现在先用 6 格图标模板找卡（位置随排布漂也能认出来），认不出才退回候选点表。
        let teamCands = config.points.teamFeizeiJoinBtns || [config.points.teamFeizeiJoinBtn]
        let teamCard = findFeizeiCard(true)
        if (!teamCard) {
          // 可能切页后列表还在淡入，稍等再扫一次
          sleep(800)
          teamCard = findFeizeiCard(true)
        }
        if (teamCard) {
          let tj = cardJoinPoint(teamCard.cell)
          Log.i('组队页：模板找到皇宫飞贼卡片在 ' + teamCard.cell.name +
            '（MAD=' + teamCard.mad.toFixed(1) + '，匹配=' + teamCard.kind + '），参加按钮基准 @' + tj[0] + ',' + tj[1])
          joined = joinFromEntry('team', 0, teamCard)
        } else {
          Log.w('组队页：6 格图标模板都没认出皇宫飞贼卡片（常规模板 > ' + config.cardGrid.iconMatch.maxMad +
            '，完成角标模板 > ' + config.cardGrid.iconMatch.maxMadDone + '），退回候选点依次试')
          for (let ti = 0; ti < teamCands.length && !joined && running; ti++) {
            if (ti > 0) {
              Log.w('组队入口候选 ' + ti + ' 没接上（' + lastJoinRes + '），换候选点 ' + teamCands[ti][0] + ',' + teamCands[ti][1] + ' 再试')
              if (!isActivityOpen(true)) {
                if (!openActivity()) throw new Error('打不开每日活动弹窗（组队换候选前）')
              }
              if (!ensureDailyTab()) throw new Error('进不了日常活动页（组队换候选前）')
              if (!switchSubTab('team')) throw new Error('切不到日常活动-组队子页签（换候选前）')
            }
            joined = joinFromEntry('team', ti)
          }
        }
        if (!joined && soloSkipped && (lastJoinRes === 'timeout' || lastJoinRes === 'dialog')) {
          // 单人已满 20 次，组队页皇宫飞贼点「参加」也没任何反应（2026-12-22 13:23 实测 45s 无选项框无任务）
          // → 今天确实做满了，正常收工，别当失败重试 3 次
          Log.i('今日已完成 ' + done + ' 次，组队入口点「参加」也没反应（' + lastJoinRes + '），判定今日皇宫飞贼已做满，收工')
          return 'full'
        }
      }
      if (!joined) throw new Error('单人/组队两个入口都没接下皇宫飞贼任务')
      if (!runQuest()) throw new Error('本轮没等到战斗结束')
      completeRound()
      fail = 0
      capFix = 0
    } catch (e) {
      // 2026-12-23 13:04 踩坑：新实例启动时会 stop() 旧实例，旧实例收到的是
      // ScriptInterruptedException；以前被下面的 catch 当成普通失败吞掉（失败 1/3）继续跑，
      // 于是新旧两个实例同时抢 ScreenCapturer / 抢点击，日志互相穿插、同一场战斗被记两次
      // （13:05 两个实例各记了 16/17 次），最后一起「打不开每日活动弹窗」停掉。
      // 这是「被接管」信号，不是业务失败：本实例直接退出，交给新实例。
      if (isStopSignal(e)) {
        Log.w('收到停止信号（被新实例接管），本实例退出')
        return 'stop'
      }
      // 活动到点自动结束导致的本轮失败不算业务失败：正常收工、清痕迹
      if (windowState() !== 'open') {
        Log.w('本轮失败（' + e.message + '），同时活动时段已结束，按正常收工处理')
        return 'time'
      }
      // 截图通道挂了不是业务失败：重建后重跑这一轮，不记 fail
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
        return 'fail'
      }
    }
    // 每轮打完再看一眼时间：到 14:00 就收工，不再领下一轮
    if (windowState() !== 'open') {
      Log.i('活动时间到（' + config.schedule.endHour + ':00 结束），停止循环')
      return 'time'
    }
  }
  return 'stop'
}

/**
 * 收工清痕迹：删掉这一趟跑出来的截图和日志。
 * 只在「正常跑到 14:00 活动结束」这条成功路上清；连续失败/不在时段退出时一律保留证据。
 * crash.log 先读进内存，删完目录再写回去。
 * 注意：这个函数之后【不能再写日志】，否则 Log 会把目录重新建回来。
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

/**
 * 收工。reason：
 *   'time'   正常跑到活动结束（14:00）→ 算成功收工，清痕迹
 *   'full'   今日皇宫飞贼已做满（单人 20 次上限、连组队入口也接不上）→ 算成功收工，清痕迹
 *   'closed' 启动时就不在开放时段（14:00 后或周末）→ 保留日志
 *   'fail'   连续失败 3 次 → 保留证据
 *   'stop'   其他原因退出
 */
function finish(reason) {
  if (reason === 'time') {
    Log.i('皇宫飞贼活动时段结束（' + config.schedule.endHour + ':00），今日累计完成 ' + done + ' 次，正常收工')
    notify('皇宫飞贼活动结束，今日共完成 ' + done + ' 次，收工')
  } else if (reason === 'full') {
    Log.i('今日皇宫飞贼已做满（每日 ' + config.soloDailyLimit + ' 次上限），今日累计完成 ' + done + ' 次，正常收工')
    notify('皇宫飞贼今日已做满 ' + done + ' 次，收工')
  } else if (reason === 'closed') {
    Log.w('当前不在皇宫飞贼开放时段（周一至周五 ' + config.schedule.startHour + ':00-' +
      config.schedule.endHour + ':00 不限次数，到点自动结束），脚本退出')
    notify('现在不是皇宫飞贼开放时间（周一至周五 ' + config.schedule.startHour + ':00-' +
      config.schedule.endHour + ':00）')
  } else if (reason === 'stop') {
    Log.w('脚本被停止，今日累计完成 ' + done + ' 次')
  } else {
    Log.e('脚本因连续失败停止，今日累计完成 ' + done + ' 次')
    notify('皇宫飞贼因连续失败停止，今日完成 ' + done + ' 次，请看日志')
  }
  Log.status('结束：今日完成 ' + done + ' 次')
  sleep(1500)
  // 先关悬浮窗，再清痕迹，最后退出；顺序反了会留下一个单行的日志文件
  Log.close()
  if (reason === 'time' || reason === 'full') cleanTraces()
  exit()
}

/**
 * 找本项目里其它还在跑的脚本实例（返回 {src, id, engine}），没有返回 null。
 * 两个实例同时跑会互相抢点击，表现为「按钮总是关不掉」「计数忽前忽后」。
 *
 * 注意：AutoX 的 engines.all() 每次都会把引擎重新包一层 NativeJavaObject，
 * 所以 `e === engines.myEngine()` 永远不成立，必须用 getId() 比数值来排除自己。
 * 另外引擎可能残留成僵尸（例如上一次截图授权框一直没人点，引擎卡在申请里没销毁），
 * 所以不能只报告不处理：调用方要用 forceStop() 把旧实例停掉再继续。
 */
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
      // tools/run.js 只是把 main.js require 进来的诊断启动器，不能当「另一个实例」误杀
      if (src.indexOf('/tools/run.js') >= 0) continue
      if (src.indexOf('mhxy-feizei') >= 0) return { src: src, id: eid, engine: e }
    }
  } catch (e) {}
  return null
}

/**
 * 申请（或重建）横屏截图通道，成功返回 true。
 * 为什么做成可重入：AutoX 被切到前台时 ScreenCapturer 会失效，
 * 之后每次截图都抛 "image has been recycled" 或 "ScreenCapturer is not available"。
 */
function initCapture() {
  let savedFlag = null
  if (store) {
    const v = store.get('capLandscape')
    if (v === true || v === false) savedFlag = v
  }
  // 只留两个真正不同的候选，避免一次启动弹多遍系统授权框
  const flags = []
  if (savedFlag === false) { flags.push(false); flags.push(true) }
  else { flags.push(true); flags.push(false) }

  let capOk = false
  let capFlag = null
  for (let i = 0; i < flags.length && !capOk; i++) {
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
  // 2026-12-24：双实例抢截图时会抛 "Image is already closed"，以前不认它，被记成业务失败（失败 2/3）
  return m.indexOf('recycled') >= 0 ||
    m.indexOf('already closed') >= 0 ||
    m.indexOf('ScreenCapturer') >= 0 ||
    m.indexOf('截图返回空') >= 0
}

function safeCond(fn) {
  try { return String(!!fn()) } catch (e) { return '?' }
}

function main() {
  Log.init()
  Log.i('皇宫飞贼脚本启动 build=' + BUILD + '，dryRun=' + config.dryRun)
  Log.i('关键参数：寻路保护=' + (config.delays.walkQuiet / 1000) + 's，红绿门槛=' + config.questProbe.redMin + '/' + config.questProbe.greenMin)
  notify('皇宫飞贼 build ' + BUILD + ' 启动中…')

  const other = findOtherInstance()
  if (other) {
    // 只停同项目的旧实例（可能是卡在截图授权框里的僵尸引擎），不直接退出自己，
    // 否则僵尸不清掉，用户点多少次运行都会被自己挡回去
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
  try { accOk = !!auto.service } catch (e0) { accOk = false }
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
    notify('拿不到横屏截图，已退出。请竖拿手机重开 AutoX 再跑')
    sleep(2000)
    Log.close()
    exit()
  }

  loadProgress()
  applyDoneOverride()
  Log.i('今日已完成 ' + done + ' 次；开放时段=周一至周五 ' +
    config.schedule.startHour + ':00-' + config.schedule.endHour + ':00，每日上限 ' + config.soloDailyLimit + ' 次（做满或到点收工）')
  Log.i('当前状态：活动弹窗=' + safeCond(isActivityOpen) +
    ' 日常页=' + safeCond(isDailyPage) +
    ' 选项框=' + safeCond(isOptionDialog) +
    ' 底部对话=' + safeCond(isBottomDialog) +
    ' 皇宫飞贼任务=' + safeCond(hasQuest))
  notify('皇宫飞贼就绪：今日已 ' + done + ' 次')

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
