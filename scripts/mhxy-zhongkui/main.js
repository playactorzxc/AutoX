/**
 * 梦幻西游 · 畅玩服「再续前缘」—— 钟馗抓鬼（钟馗捉鬼）自动循环
 *
 * 一轮流程（用户 2026-12-21 描述 + 8 张参考截图 + 真机帧校准）：
 *   1. 点顶部「活动」→ 每日活动弹窗（页签条淡紫底＝已打开）→ 左列点「日常活动」
 *   2. 日常活动页顶部子页签：默认先走「全部」；20 次做满后「全部」页没有可参加的钟馗卡片，
 *      改写「组队」子页签（面板会记住上次选中的子页签，每轮都必须确认/切换）
 *   3. 用 16×16 图标模板匹配在 6 个卡片格子里找到「钟馗捉鬼」卡片
 *      （卡片不固定在哪个格子：0/20 实测在 r2c2，有进度在 r1c1，组队页 r1c1/r3c1 都见过；
 *       20 次做满后组队页的钟馗卡图标左下角会多一个绿色「完成」角标，用第二套模板
 *       iconTemplateDone 认），确认该格「参加」按钮的红色存在后点它 → 自动寻路约 42s
 *   4. 到钟馗面前弹出「请选择要做的事」：点唯一青色按钮「好的，我帮你。」
 *   5. 弹出任务确认对话框（「戌时二刻涎脸鬼出逃在西梁女国117,103附近，帮我捉回来。」）
 *      → 点右下角 ✕ 关闭 → 若每日活动弹窗还在（被压暗）就关掉它
 *   6. 任务栏出现「捉鬼 / 钟馗抓鬼（第N个）…」→ 点底部快捷栏「天眼通符」图标（获取精确坐标）
 *   7. 点任务栏描述里的红字（地名+坐标 / 鬼名）→ 自动寻路 30–60s
 *      （鬼在别的图时客户端会带路到传送 NPC 并弹出双按钮确认框「是的，我要去 / 我还要逛逛」：
 *        这种框下面是「我还要逛逛」且与单按钮位置重合，必须只点上面那个，见 acceptTeleportOption）
 *   8. 到鬼面前弹出「请选择要做的事」单按钮框：点「废话少说，收你来了！（战斗）」→ 自动战斗
 *   9. 战斗结束回到场景、任务栏清空（「打开活动看看吧」）→ 开始下一轮
 *
 * 为什么不用 OCR：实机验证 paddle 在 execScriptFile 起的引擎里读不出任何文字，
 * 而按钮位置固定、对话框位置固定，所以改成「固定点 + 同帧多点颜色探针 + 图标模板匹配」。
 * 判据一律正向确认（有任务 = 绿标题 + 红描述都在），不用「提示行没出现就是有任务」这类反向猜。
 */

const ROOT = '/sdcard/脚本/mhxy-zhongkui'
const CRASH = ROOT + '/shots/crash.log'

/**
 * 版本号：每次改完推送就把它 +1。
 * 启动日志第一行会打出来，用来确认设备上跑的到底是哪一版 ——
 * adb push 只换文件，正在跑的实例用的是内存里的旧代码，必须重新点运行才会加载新的。
 */
const BUILD = 2026122402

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
try { toast('钟馗抓鬼 build ' + BUILD + ' 启动中…') } catch (e0) {}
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
  store = storages.create('mhxy_zhongkui_v1')
} catch (e) {
  recordCrash('打开进度存储失败', e)
}

let done = 0
let running = true
// 「全部」页今天已经没有可参加的钟馗卡片（多半做满 20 次）→ 之后直接走「组队」页
let allEntryDead = false
// 上一次 completeRound() 的时间戳：用来挡「刚记过一次、几秒后又检测到战斗」的过渡帧重复计数
// （2026-12-22 14:24:38 第 3 次、14:43:01 第 12 次都这样多记了 1 次）
let lastDoneAt = 0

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
    store.put('allEntryDead', false)
  }
  done = store.get('done') || 0
  allEntryDead = store.get('allEntryDead') === true
}

function saveProgress() {
  if (!store) return
  store.put('done', done)
}

/**
 * 调试用校正：根目录放一个 done.txt，写几就用几覆盖今天的次数（读一次就删）。
 * 次数以游戏面板为准，这个 done 只是「今日累计完成」的显示计数；
 * 想从某个数接着算（比如游戏里已经 6/20）时用这个口子改。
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
    // 只等到游戏真的回到前台：每 1.5s 查一次，最多 4 次（上限 6s）。
    // 旧版固定 sleep(6000)：实测每轮开局都报一次 systemui 拉回，白耗 4~5s。
    for (let i = 0; i < 4; i++) {
      sleep(1500)
      let p2 = null
      try { p2 = currentPackage() } catch (e2) { p2 = null }
      if (p2 === config.gamePkg) return
    }
  } catch (e) {
    Log.e('拉起游戏失败：' + e.message)
  }
}

/* ---------------- 状态探针（纯颜色，不依赖 OCR） ---------------- */

/** 每日活动面板页签条底色特征：正常淡紫 / 被压暗的蓝紫 / 叠子窗口时的暗一档淡紫 */
function isPanelTint(c) {
  // 面板底色 g-r 只有 8~12，而天空/场景 g-r 常有 40 左右
  if ((c.g - c.r) > 22) return false
  if (c.r >= 150 && c.g >= 165 && c.b >= 200 && (c.b - c.r) >= 25) return true
  if (c.r >= 70 && c.r <= 148 && c.g >= 80 && c.g <= 158 &&
      c.b >= 110 && c.b <= 185 && (c.b - c.r) >= 14) return true
  return false
}

/**
 * 每日活动界面状态（三态，沿用玄武堂 2026-12-15 校准）：
 *   'closed' 关着；'open' 正常开着；'sub' 开着但上面叠了子窗口（两点都 tint 但颜色不一致）。
 * 14 张真机帧复算：live4/live5/live6 活动页=open、a419（确认框压暗面板）=open、
 * 世界/战斗/选项框/关闭后全部 closed。
 */
function activityUiState(force) {
  const cs = eye.rgbSample(config.probes.activityOpen, force)
  const a = cs[0]
  const b = cs[1]
  if (!isPanelTint(a) || !isPanelTint(b)) return 'closed'
  if (Math.abs(a.r - b.r) <= 14 && Math.abs(a.g - b.g) <= 14 && Math.abs(a.b - b.b) <= 14) return 'open'
  return 'sub'
}

/** 每日活动界面开着没？'open' / 'sub' 都算没关干净 */
function isActivityOpen(force) {
  return activityUiState(force) !== 'closed'
}

/** 左列「日常活动」页签选中色：整块蓝色底 (104,149,206)/(104,143,208) */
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

/**
 * 选项按钮青色底：钟馗「好的，我帮你。」与鬼「废话少说，收你来了！（战斗）」的
 * 唯一选项按钮都是 (62,98,112) 左右的青色（a404 / a464 实测见 config 注释）。
 * 场景里的青色贴图 g-r / b-g 方向对不上，被后两条方向判据挡掉。
 */
function isOptionTeal(c) {
  const tol = config.probes.optionTol
  return Math.abs(c.r - 62) <= tol &&
    Math.abs(c.g - 98) <= tol &&
    Math.abs(c.b - 112) <= tol &&
    (c.b - c.g) >= 5 && (c.g - c.r) >= 22
}

/**
 * 单按钮选项框（钟馗「好的，我帮你。」/ 鬼「废话少说，收你来了！（战斗）」）开着？
 * 两套探针任一整套命中即可：短文字框用 optionTeal，长文字（鬼）框用 optionTealWide
 * ——2026-12-24 实测选项框宽度跟文字长短变，横向位置跟着变。
 */
function isSingleOptionDialog(force) {
  const cs = eye.rgbSample(config.probes.optionTeal, force)
  const wide = eye.rgbSample(config.probes.optionTealWide, false)
  let a = true
  let b = true
  for (let i = 0; i < cs.length; i++) {
    if (!isOptionTeal(cs[i])) a = false
    if (!isOptionTeal(wide[i])) b = false
  }
  return a || b
}

/**
 * 双按钮选项框（传送确认「是的，我要去 / 我还要逛逛」）上面那个青色按钮的横向扫描点（基准坐标），
 * 启动前一次算好。2026-12-24 踩坑：按钮宽/横向位置随文字变，旧 4 点探针 x1764 落在按钮外判不出，
 * 反被宽版单按钮探针误认成单按钮框去点了「我还要逛逛」→ 改成整行扫顶部无字青条（见 config 注释）。
 */
const UPPER_SCAN_PTS = (function () {
  const u = config.probes.optionUpperScan
  const out = []
  for (let x = u.x0; x <= u.x1; x += u.step) out.push([x, u.y])
  return out
})()

/**
 * 双按钮选项框上面那个青色按钮是否开着：
 * 沿基准 y428 横条（上面按钮顶部无字青条）采样，同帧纯青点数 ≥ minHit 即算开着。
 * 单按钮框的按钮在基准 y515 以下，这一行是暗色标题底，不会误中。
 */
function isUpperOptionDialog(force) {
  const cs = eye.rgbSample(UPPER_SCAN_PTS, force)
  let n = 0
  for (let i = 0; i < cs.length; i++) {
    if (isOptionTeal(cs[i])) n++
  }
  return n >= config.probes.optionUpperScan.minHit
}

/**
 * 选项框分类（同一帧判定）：
 *   'single' 单按钮框（钟馗 / 鬼）
 *   'multi'  双按钮传送确认框（上面「是的，我要去」、下面「我还要逛逛」）。
 *            它的下面按钮与单按钮框的位置完全重合（基准 y518..597），只能靠上面按钮
 *            的青色带（y423..503）区分 —— 2026-12-21 实机踩过：拿单按钮坐标去点
 *            双按钮框，正好点到「我还要逛逛」把传送取消了。
 *   ''       没有选项框
 */
function optionKind(force) {
  if (isUpperOptionDialog(force)) return 'multi'
  if (isSingleOptionDialog(false)) return 'single'
  return ''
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

/** 底部 NPC 对话框（任务确认框 / 选项框下面的对话条 / 结算框）开着？ */
function isBottomDialog(force) {
  const cs = eye.rgbSample(config.probes.dialogBg, force)
  return isDialogBg(cs[0]) && isDialogBg(cs[1]) && isDialogBg(cs[2])
}

/**
 * 战斗中「意外奖励」窗口（盖住回合牌的那个）开着？
 * 判据见 config.rewardPopup：红圈图标区红墨水 + 白字占比双达标。
 */
function isRewardPopup(force) {
  const rp = config.rewardPopup
  if (force) eye.shot(true)
  const rd = eye.redRatio(rp.region, 2, false)
  const wt = eye.whiteInk(rp.region)
  return rd >= rp.redMin && wt >= rp.whiteMin
}

/**
 * 正在战斗中？看顶部中间的「第 N 回合」回合牌（判据见 config.battleProbe）。
 * 战斗时右侧任务栏会被整个藏起来；用回合计时牌做正向确证，比「任务栏看不见」可靠。
 * 每日活动弹窗开着时顶部也有暗色区域，先排除面板开着的情况。
 * 另外：战斗中会随机弹「意外奖励」窗口把回合牌整个盖住（2026-12-21 16:33 实机踩过），
 * 那种窗口只在战斗里出现，看到它也算「在战斗中」（此时回合牌测不到，不能当战斗结束）。
 */
function isInBattle(force) {
  const bp = config.battleProbe
  if (force) eye.shot(true)
  if (isActivityOpen(false)) return false
  const w = eye.whiteInk(bp.region)
  const d = eye.darkInk(bp.region, bp.darkMaxSum)
  if (w >= bp.whiteMin && d >= bp.darkMin) return true
  return isRewardPopup(false)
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

// 「意外奖励」窗口关窗尝试的两项计数（每场战斗在 waitBattle 开头清 0）
let rewardDismissSeen = 0
let rewardDismissIdx = 0

/**
 * 关战斗中的「意外奖励」窗口（「请点面对着你的角色关闭窗口」）。
 * 按 config.points.rewardDismiss 轮到哪个点哪个——窗口提示点的是「队伍里的角色」，
 * 具体哪一个会「面对着你」每次站位可能不同，所以轮着点；点在队友身上不影响自动战斗。
 * 最多试 24 下（约 30s），之后只等窗口自己关（实测它会自己消失，战斗在后台自动打）。
 * 为什么不直接靠等：不同场次窗口停留时长不一样，能点掉最好，点不掉也别把本轮判失败。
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

/* ---------------- 钟馗卡片定位：6 格图标 16×16 模板匹配 ---------------- */

/**
 * 每个卡片格子的 256 个采样点（基准坐标）预先算好。
 * 采样口径与生成模板的离线脚本完全一致：以格子中心为心、half 为半宽，
 * 16×16 网格每格心取一个像素。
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
 * 6 格里找最像钟馗的格子。每格只采一次色（同一帧），同时对两套模板算 MAD：
 *   - 常规模板 iconTemplate     ：MAD ≤ maxMad 才认；
 *   - 完成角标模板 iconTemplateDone：MAD ≤ maxMadDone 才认
 *     （每日 20 次做满后组队页的钟馗卡带绿色「完成」角标，常规模板算出来 43.9 认不出）。
 * 两套模板各自过线后取 MAD 更小的那格；都不过线返回 null。
 */
function findZhongkuiCard(force) {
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
    Log.i('图标匹配 ' + cells[i].name + ' MAD=' + m0.toFixed(1) +
      '（完成角标 ' + m1.toFixed(1) + '）')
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

/** 区域里的红色像素计数（步长按基准像素给），判断红色「参加」按钮是否存在 */
function redCountIn(region, stepBase) {
  const r = eye.toScreen(region)
  const img = eye.shot(false)
  const st = Math.max(2, Math.round((stepBase || 2) * eye.sx()))
  let n = 0
  for (let y = r[1]; y < r[1] + r[3]; y += st) {
    for (let x = r[0]; x < r[0] + r[2]; x += st) {
      let c = images.pixel(img, x, y)
      let rr = (c >> 16) & 0xff
      let gg = (c >> 8) & 0xff
      let bb = c & 0xff
      if (rr >= 150 && (rr - gg) >= 60 && (rr - bb) >= 60) n++
    }
  }
  return n
}

/** 扫描到的卡片格子上有没有可点的红色「参加」按钮 */
function hasJoinButton(jp) {
  const im = config.cardGrid.iconMatch
  const cnt = redCountIn(
    [jp[0] - im.joinDx, jp[1] - im.joinDy, im.joinDx * 2, im.joinDy * 2],
    im.joinStep
  )
  Log.i('参加按钮红点 n=' + cnt + '（门槛 ' + im.joinMinRed + '）')
  return cnt >= im.joinMinRed
}

/* ---------------- 任务栏判据 ---------------- */

/**
 * 任务栏里挂着「钟馗抓鬼」任务吗？
 * 成对判据：绿色标题「捉鬼」区 + 红色描述区（地名/坐标/鬼名）同时成立。
 * 两处必须同一帧取色（frame 缓存 250ms）；force 时第一项强采一帧。
 */
function detectQuest(force) {
  const qp = config.questProbe
  const green = eye.greenRatio(qp.title, qp.step, !!force)
  if (green < qp.greenMin) return false
  const red = eye.redRatio(qp.redArea, qp.step, false)
  return red >= qp.redMin
}

function hasQuest(force) {
  return detectQuest(force)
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

/* ---------------- 第 2 步：日常活动页 / 子页签 ---------------- */

/** 切到左列「日常活动」页并确认选中；已在日常活动页就直接返回 */
function ensureDailyTab() {
  if (!isActivityOpen(true)) {
    Log.w('进日常活动页之前弹窗已经关了，重新打开')
    if (!openActivity()) return false
  }
  if (isDailyPage(true)) return true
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
    return false
  }
  return true
}

/**
 * 切日常活动页顶部的子页签：'all' = 全部，'team' = 组队。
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

/* ---------------- 第 3 步：找钟馗卡片 → 点参加 → 选项框 → 确认框 ---------------- */

/**
 * 处理传送确认框（双按钮：上面「是的，我要去」、下面「我还要逛逛」）。
 * 出现这种框说明已经走到传送 NPC 面前（这一段寻路结束了），立刻点上面那个继续；
 * 不点的话游戏 3 秒后也会自动选「是的，我要去」并继续自动寻路（实测 2026-12-21 15:12）。
 * 返回 true = 框已消失（点了或自动过了）。
 */
function acceptTeleportOption(tag) {
  for (let i = 1; i <= 3 && running; i++) {
    if (!isUpperOptionDialog(true)) {
      Log.w('传送确认框已不在（第 ' + i + ' 次）')
      return true
    }
    hand.clearLockout()
    hand.tapPoint('optionUpperBtn', (tag || '') + ' 是的，我要去')
    sleep(900)
    if (!isUpperOptionDialog(true)) {
      Log.i('传送确认框已消失')
      return true
    }
    Log.w('点完传送确认框还在（第 ' + i + ' 次），重试')
  }
  Log.e('传送确认框点不掉')
  return false
}

/**
 * 点「参加」后在寻路途中轮询，等出现以下结果之一：
 *   'option'  —— 弹出单按钮选项框（钟馗「好的，我帮你。」）
 *   'dialog'  —— 先弹了别的底部对话框（多半点到了别的活动卡片）
 *   'timeout' —— 超时没到（寻路没触发 / 没到面前）
 * 途中若弹出传送确认框（双按钮），点「是的，我要去」继续赶路（跨地图回来找钟馗时会有）。
 */
function waitJoinResult(maxMs) {
  let end = Date.now() + maxMs
  let tele = 0
  while (Date.now() < end && running) {
    let kind = optionKind(true)
    if (kind === 'single') return 'option'
    if (kind === 'multi') {
      tele++
      if (tele <= 6) {
        Log.i('去钟馗途中遇到传送确认框（第 ' + tele + ' 次），点「是的，我要去」继续赶路')
        acceptTeleportOption('赶路传送')
      }
      sleep(600)
      continue
    }
    if (isBottomDialog(false)) {
      // 2026-12-24 踩坑：选项框可能比对话条晚 1~3s 才画出来。旧逻辑只隔 600ms 复核一次，
      // 15:24:51 / 15:26:03 两次「全部页 钟馗参加」都被误判成 'dialog'（其实选项框马上就到）→
      // 白等 42s 保护期再点 ✕（框可能已消失，点到好友图标）→ 切页签失败 失败(1/3)。
      // 现在给足最多 5s（10×500ms）反复确认，期间单按钮/双按钮任一个出现都按正常结果处理。
      for (let k = 0; k < 10 && running; k++) {
        sleep(500)
        kind = optionKind(true)
        if (kind === 'single') return 'option'
        if (kind === 'multi') break
      }
      if (kind === 'multi') continue
      if (kind === 'single') return 'option'
      return 'dialog'
    }
    sleep(500)
  }
  return 'timeout'
}

/**
 * 在当前子页签里找钟馗卡片并完成「参加 → 选项框 → 确认框 → 关活动弹窗 → 任务挂上」。
 * 返回：'ok' 成功；'nocard' 6 格里没找到钟馗卡；'nobtn' 找到卡但没红色参加按钮；
 *       其它失败码（timeout / dialog / option-fail / confirm-fail / panel-fail / noquest）。
 */
function joinZhongkui(entry) {
  let card = findZhongkuiCard(true)
  if (!card) {
    // 可能切页之后列表还在淡入，稍等再扫一次
    sleep(800)
    card = findZhongkuiCard(true)
  }
  if (!card) {
    Log.w(entry + '：6 个卡片格里没找到钟馗卡片（常规模板 MAD 都 > ' + config.cardGrid.iconMatch.maxMad +
      '，完成角标模板 MAD 都 > ' + config.cardGrid.iconMatch.maxMadDone + '）')
    saveShot('no-card-' + entry)
    return 'nocard'
  }
  let jp = cardJoinPoint(card.cell)
  Log.i(entry + '：钟馗卡片在 ' + card.cell.name + '（MAD=' + card.mad.toFixed(1) +
    '，匹配=' + card.kind + '），参加按钮基准 @' + jp[0] + ',' + jp[1])
  if (!hasJoinButton(jp)) {
    Log.w(entry + '：钟馗卡片上没扫到红色「参加」按钮（可能今日次数已满）')
    return 'nobtn'
  }
  hand.tap(Math.round(jp[0] * eye.sx()), Math.round(jp[1] * eye.sy()), entry + '-钟馗「参加」')
  // 点参加后客户端立刻开始自动寻路（约 42s），这段时间内不能点任何地方
  hand.lockout(config.delays.walkQuietJoin)
  sleep(1000)
  Log.i('等钟馗选项框（自动寻路约 42s）')
  let res = waitJoinResult(config.delays.joinWalkWait)
  Log.i(entry + ' 参加结果=' + res)
  if (res !== 'option') {
    // 点到的不是钟馗卡（或寻路没到）→ 把误弹的对话关掉，交给调用方换入口
    if (isBottomDialog(true)) closeDialogUntilGone('误点活动的对话')
    saveShot('join-' + res + '-' + (done + 1))
    return res
  }
  if (!acceptOption()) return 'option-fail'
  if (!closeConfirm()) return 'confirm-fail'
  // 正常情况下点参加后活动面板已经自己关了；确认框关掉后若面板还在（被压暗的那个）必须先关掉
  if (!ensureActivityClosed()) return 'panel-fail'
  if (!eye.waitCond(hasQuest, 10000, 600)) {
    saveShot('no-quest-' + (done + 1))
    Log.w(entry + '：活动弹窗关掉后任务栏没有钟馗抓鬼任务')
    return 'noquest'
  }
  return 'ok'
}

/**
 * 等「请选择要做的事」单按钮选项框出现，并点「好的，我帮你。」。
 * 选项框只有一个青色按钮（中心基准 (1607,556)），用三个点确认真的开着再点。
 * 注意：选项框出现 = 已经走到钟馗面前、寻路结束 → 立刻清掉寻路保护点下去；
 * 2026-12-21 实测钟馗框会自己消失（角色本来就在钟馗旁时 2s 就弹框，等 42s 保护期会白等丢框）。
 */
function acceptOption() {
  if (!eye.waitCond(isSingleOptionDialog, 5000, 500)) {
    Log.w('没等到「请选择要做的事」单按钮选项框')
    return false
  }
  Log.i('点钟馗选项「好的，我帮你。」')
  for (let i = 1; i <= 4 && running; i++) {
    if (!isSingleOptionDialog(true)) {
      Log.w('钟馗选项框在等待期间不见了（第 ' + i + ' 次）')
      return false
    }
    hand.clearLockout()
    hand.tapPoint('optionBtn', '好的，我帮你。')
    sleep(1100)
    if (!isSingleOptionDialog(true)) {
      Log.i('选项框已消失，等待任务确认对话框')
      return true
    }
    Log.w('点完选项框还在（第 ' + i + ' 次），重试')
  }
  Log.e('选项框点了仍在，选不了选项')
  saveShot('option-stuck')
  return false
}

/** 连续两次采样都说没有底部对话框，才算真关掉（避开关闭淡出动画） */
function dialogGoneForSure() {
  if (isBottomDialog(true)) return false
  sleep(800)
  return !isBottomDialog(true)
}

/** 连续两次采样都说活动弹窗关着 */
function closedForSure() {
  if (isActivityOpen(true)) return false
  sleep(800)
  return !isActivityOpen(true)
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
    // 中间层冒出「法宝秘方」模态框时，点对话框 ✕ 会被吃掉 → 先点「算了」关它
    if (isFabaoModal(true)) {
      if (!dismissFabaoModal('关' + tag + '时')) return false
      if (!isBottomDialog(true)) {
        Log.i(tag + '已不在（法宝秘方弹窗关掉后它也没了）')
        return true
      }
    }
    // 对话条宽度随文字长短变、✕ 跟着横向漂：钟馗/驿站老板对话在基准 (1707,678)，
    // 长对话在 (1794,680)（见 config.points 注释，2026-12-24 踩坑）→ 两次交替点，谁中都行
    let which = (i % 2 === 1) ? 'dialogCloseX' : 'dialogCloseXAlt'
    hand.tapPoint(which, '关闭' + tag + '(' + i + ')')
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

/** 关闭任务确认对话框（钟馗确认框：「…出逃在西梁女国117,103附近，帮我捉回来。」） */
function closeConfirm() {
  const end = Date.now() + config.delays.confirmWait
  let got = false
  while (Date.now() < end && running) {
    // 2026-12-21 16:57 实机：点完钟馗选项后可能先弹「法宝秘方」模态框把确认框/面板全挡住，
    // 按用户口径一律点「算了」（不想要），关掉后再接着等任务确认对话框
    if (isFabaoModal(true)) {
      if (!dismissFabaoModal('任务确认前')) return false
      continue
    }
    if (isBottomDialog(false)) {
      got = true
      break
    }
    sleep(500)
  }
  if (!got) {
    Log.w('选项框消失后没等到任务确认对话框（可能直接接了任务）')
    return true
  }
  Log.i('关闭钟馗任务确认对话框')
  return closeDialogUntilGone('任务确认对话框')
}

/* ---------------- 「法宝秘方」模态弹窗：一律点「算了」（不想要） ---------------- */

/**
 * 屏幕上有「法宝秘方」模态弹窗吗？（钟馗接任务后偶发：左蓝「算了」/ 右红「我愿意」）
 * 同帧取 8 个点：左蓝按钮 4 点里 ≥2 个蓝色 且 右红按钮 4 点里 ≥2 个红色 → 成立。
 * 327 张实机截图复算：两张法宝秘方帧蓝 4/4 + 红 4/4；其余反例里蓝最多 2 且红 0、
 * 红最多 1 且蓝 0，没有一张同时达标。
 */
function isFabaoModal(force) {
  const fp = config.fabaoPopup
  const cs = eye.rgbSample(fp.bluePts.concat(fp.redPts), !!force)
  let nb = 0
  let nr = 0
  let i, c
  for (i = 0; i < fp.bluePts.length; i++) {
    c = cs[i]
    if (c.b >= 150 && (c.b - c.r) >= 85 && (c.b - c.g) >= 55 && c.r <= 110) nb++
  }
  for (i = 0; i < fp.redPts.length; i++) {
    c = cs[fp.bluePts.length + i]
    if (c.r >= 175 && (c.r - c.g) >= 85 && (c.r - c.b) >= 75 && c.g <= 160) nr++
  }
  return nb >= fp.minHit && nr >= fp.minHit
}

/** 点「算了」（不想要）关掉法宝秘方弹窗；最多 4 次，关掉（或本来就不在）返回 true */
function dismissFabaoModal(tag) {
  const fp = config.fabaoPopup
  for (let i = 1; i <= 4 && running; i++) {
    if (!isFabaoModal(true)) return true
    let left = hand.quietLeft()
    if (left > 0) {
      Log.i('寻路保护中，等 ' + Math.ceil(left / 1000) + 's 再点「算了」')
      sleep(left + 200)
    }
    hand.tap(Math.round(fp.noBtn[0] * eye.sx()), Math.round(fp.noBtn[1] * eye.sy()),
      '法宝秘方「算了」不想要(' + i + ')')
    sleep(900)
    if (!isFabaoModal(true)) {
      Log.i('法宝秘方弹窗已关（点了「算了」不学）' + (tag ? '：' + tag : ''))
      return true
    }
    Log.w('点完「算了」法宝秘方弹窗还在（第 ' + i + ' 次），再点一次')
  }
  Log.e('法宝秘方弹窗点不掉')
  saveShot('fabao-stuck')
  return false
}

/* ---------------- 第 4 步：确保活动面板没挡路 ---------------- */

function closeActivity() {
  // 接完任务的提示条会盖住面板顶部，先等它收起再判断
  sleep(config.delays.settleWait)
  let st = activityUiState(true)
  if (st === 'closed' && closedForSure()) {
    Log.i('每日活动弹窗已关闭' + probeText(config.probes.activityOpen))
    return true
  }
  const p = config.points.activityCloseX
  const bx = Math.round(p[0] * eye.sx())
  const by = Math.round(p[1] * eye.sy())
  const ps = config.points.pushSettingsClose
  const px = Math.round(ps[0] * eye.sx())
  const py = Math.round(ps[1] * eye.sy())
  // 历史踩坑（玄武堂）：旧版有个备用落点落在标题栏齿轮上，会把「推送设置」子窗口点开。
  // 这里只剩两个落点：面板自己的 ✕ / 叠子窗口时子窗口自己的 ✕。
  for (let i = 1; i <= 6 && running; i++) {
    // 面板上叠着「法宝秘方」模态框时点面板 ✕ 会被吃掉，先点「算了」关它
    if (isFabaoModal(true)) {
      if (!dismissFabaoModal('关每日活动弹窗前')) return false
    }
    st = activityUiState(true)
    if (st === 'closed') {
      if (closedForSure()) {
        Log.i('每日活动弹窗已关闭' + probeText(config.probes.activityOpen))
        return true
      }
      st = activityUiState(true)
    }
    if (st === 'sub' && (i % 2) === 1) {
      hand.tap(px, py, '关推送设置子窗口(' + i + ')')
    } else {
      hand.tap(bx, by, '关每日活动弹窗(' + i + ')')
    }
    sleep(config.delays.settleWait)
  }
  st = activityUiState(true)
  if (st === 'closed' && closedForSure()) {
    Log.i('每日活动弹窗已关闭' + probeText(config.probes.activityOpen))
    return true
  }
  Log.e('每日活动弹窗关不掉' + probeText(config.probes.activityOpen))
  saveShot('close-fail')
  return false
}

function ensureActivityClosed() {
  if (!isActivityOpen(true)) return true
  Log.w('每日活动弹窗还开着，先关掉，免得吃掉后面的点击')
  return closeActivity()
}

/* ---------------- 第 5 步：天眼通符 → 任务栏红字 → 鬼选项 → 战斗 ---------------- */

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
 * 点鬼的选项「废话少说，收你来了！（战斗）」。
 * 与钟馗选项同一个位置/同一个青色按钮；选项框出现 = 已走到鬼面前 → 立刻清保护点它。
 */
function acceptGhostOption() {
  for (let i = 1; i <= 4 && running; i++) {
    let kind = optionKind(true)
    if (kind === 'multi') {
      // 位置上是传送确认框而不是鬼选项框：先按传送处理，别把下面「我还要逛逛」点了
      Log.w('鬼选项位置出现了传送确认框，先按传送处理')
      acceptTeleportOption('鬼选项前传送')
      continue
    }
    if (kind !== 'single') {
      Log.w('鬼选项框在等待期间不见了（第 ' + i + ' 次）')
      return false
    }
    hand.clearLockout()
    hand.tapPoint('optionBtn', '废话少说，收你来了！（战斗）')
    sleep(1100)
    kind = optionKind(true)
    if (kind !== 'single') {
      Log.i('鬼选项框已消失，等待进入战斗')
      return true
    }
    Log.w('点完鬼选项框还在（第 ' + i + ' 次），重试')
  }
  Log.e('鬼选项框点了仍在，进不了战斗')
  saveShot('ghost-option-stuck')
  return false
}

/**
 * 等这场战斗真正结束（点完鬼选项后、或启动时已经在战斗里都走这里）。
 *
 * 判据：
 *   1) 战斗中用顶部回合牌 isInBattle 识别；战斗中出现「选择召唤兽自动技能」窗口就点「攻击」。
 *   2) 回到场景（回合牌消失）后：
 *      - 有底部对话框且任务栏已清空 → 结算/对话框，点 ✕ 关掉，并确认任务栏保持清空；
 *      - 没对话框但任务栏已清空 → 直接算打完（实机 live3 战斗结束后就是这样：
 *        回到世界、任务栏变「打开活动看看吧」、没有结算框）；
 *      - 任务栏还挂着钟馗抓鬼 → 说明这轮还没完，继续等。
 * already=true 表示调用时已经确认在战斗中（不重复等开战）。
 */
function waitBattle(already) {
  const st = config.delays.battleStartWait
  rewardDismissSeen = 0
  rewardDismissIdx = 0
  if (!already) {
    const waitEnd = Date.now() + st
    let entered = false
    while (Date.now() < waitEnd && running) {
      // 隔 500ms 连续两次都在战斗中才算开战：顶部偶尔闪过 1~2s 的提示条/横幅
      // 会让回合牌探针假阳性（2026-12-22 17:08:12 实机踩过），不能凭一次命中就认定已开战
      if (isInBattle(true)) {
        sleep(500)
        if (isInBattle(true)) {
          entered = true
          break
        }
        continue
      }
      // 点完「废话少说」后鬼选项框又冒出来了（上次没点中 / 框自己重弹）→ 再点一次
      if (optionKind(true) === 'single') {
        Log.w('点完鬼选项后「请选择要做的事」单按钮框又出现了（上次没点中或框重弹），再点一次「废话少说」')
        acceptGhostOption()
        sleep(800)
        continue
      }
      sleep(600)
    }
    if (!entered) {
      Log.w('点完鬼选项后 ' + Math.round(st / 1000) + 's 内没检测到战斗回合牌')
      saveShot('no-battle-' + (done + 1))
      return false
    }
  }
  Log.i('已在战斗中，等战斗结束（上限 ' + Math.round(config.delays.battleWait / 1000) + 's）')
  const end = Date.now() + config.delays.battleWait
  // 从第一次看到「不在战斗 + 任务栏还挂着任务 + 没对话框」起算的连续空等时长
  let idleSince = 0
  while (Date.now() < end && running) {
    sleep(1500)
    if (isInBattle(true)) {
      idleSince = 0
      // 「意外奖励」窗口会把回合牌盖住：它是战斗中的弹窗，先试着点角色关掉
      if (isRewardPopup(false)) {
        dismissRewardPopup()
        continue
      }
      if (isPetAutoWin(false)) {
        Log.i('出现「选择召唤兽自动技能」窗口，点「攻击」恢复自动战斗')
        hand.tap(Math.round(config.points.petAutoAttack[0] * eye.sx()),
          Math.round(config.points.petAutoAttack[1] * eye.sy()), '召唤兽自动技能-攻击')
        sleep(1500)
      }
      continue
    }
    // 回合牌没了：先隔一下再复核，避开战斗出场/入场的过渡帧
    sleep(800)
    if (isInBattle(true)) {
      idleSince = 0
      continue
    }
    if (isBottomDialog(true)) {
      idleSince = 0
      if (!hasQuest(false)) {
        Log.i('战斗结束：已回到场景、任务栏已清空、有结算/对话对话框')
        if (!closeDialogUntilGone('战斗结算对话框')) return false
        // 关掉对话框后任务栏应保持「打开活动看看吧」；若还挂着任务，说明这轮其实没完
        if (!eye.waitCond(function () { return !hasQuest() }, 6000, 500)) {
          Log.w('对话框关了但任务栏还挂着钟馗抓鬼，本轮按未完成处理')
          return false
        }
        return true
      }
      // 任务栏还挂着任务时出现的底部对话框：先看是不是「请选择要做的事」选项框
      // （2026-12-22 17:07 第 73 次实机：点完鬼选项没进战斗，这里先把选项框当普通对话框
      //   点 ✕ 关掉了；选项框要的是点「废话少说，收你来了！（战斗）」而不是 ✕）
      let kk = optionKind(true)
      if (kk === 'multi') {
        Log.w('等战斗时弹出传送确认框（双按钮），点上面「是的，我要去」继续')
        acceptTeleportOption('等战斗传送')
        continue
      }
      if (kk === 'single') {
        Log.w('等战斗时「请选择要做的事」单按钮框又出现了（刚才没点中或框重弹），再点一次「废话少说」')
        acceptGhostOption()
        continue
      }
      // 任务栏还挂着任务时弹出的其它底部对话框不是结算框：先存图留证（以后能看出是什么框），再关掉继续等
      Log.w('底部对话框出现但任务栏还挂着任务（探针 ' + probeText(config.probes.dialogBg) + '），存图后关掉继续等战斗结束')
      saveShot('battle-dialog-' + (done + 1))
      closeDialogUntilGone('战斗后对话')
      continue
    }
    if (!hasQuest(false)) {
      // 没有结算对话框也直接回到了世界（live3 实测）
      sleep(800)
      if (!isInBattle(true) && !hasQuest(false)) {
        Log.i('战斗结束：回到场景、任务栏已清空（无结算对话框）')
        return true
      }
    } else {
      // 不在战斗 + 没对话框 + 任务栏还挂着钟馗抓鬼：正常过渡帧只持续几秒；
      // 连续 12s 都是这样就说明这轮根本没打起来（2026-12-22 17:07 实机 3 分钟空等），
      // 早点按未完成返回，让主循环重新 runQuest 寻路重打，别在 240s 里干等
      if (!idleSince) idleSince = Date.now()
      if (Date.now() - idleSince >= 12000) {
        Log.w('连续 12s 不在战斗且任务栏还挂着钟馗抓鬼（这轮没进战斗），结束本次等待重新寻路')
        saveShot('battle-lost-' + (done + 1))
        return false
      }
    }
  }
  Log.e('等待战斗结束超时（' + Math.round(config.delays.battleWait / 1000) + 's）；当前：' +
    (isInBattle(true) ? '仍在战斗中' : '不在战斗') + '，' +
    (hasQuest(false) ? '任务栏仍有钟馗抓鬼' : '任务栏无任务'))
  saveShot('battle-timeout-' + (done + 1))
  return false
}

/**
 * 做当前这一轮（任务栏已经挂着钟馗抓鬼）：
 *   1) 先保证活动面板/底部对话框没挡路
 *   2) 点底部快捷栏「天眼通符」图标（获取精确坐标）
 *   3) 点任务栏里的红字（地名+坐标 / 鬼名）→ 自动寻路 30–60s
 *   4) 等鬼的选项框 → 点「废话少说，收你来了！（战斗）」→ 等战斗结束
 */
function runQuest() {
  if (isActivityOpen(true)) {
    if (!ensureActivityClosed()) return false
  }
  if (!hasQuest(true)) {
    Log.e('任务栏里没有钟馗抓鬼任务')
    saveShot('no-quest-' + (done + 1))
    return false
  }
  let left = hand.quietLeft()
  if (left > 0) {
    Log.i('寻路保护中，等 ' + Math.ceil(left / 1000) + 's 再点天眼通符')
    sleep(left + 200)
  }
  // 1) 天眼通符（底部快捷栏图标）：用了之后任务描述从「117,103附近」变成精确坐标「87,55处」
  if (!hand.tapPoint('eyeTalisman', '天眼通符')) {
    Log.w('天眼通符没点下去（寻路保护中）')
    return false
  }
  sleep(900)
  // 2) 点任务栏红字触发自动寻路
  let box = null
  try {
    box = eye.redBox(config.questProbe.redArea, true)
  } catch (e) {
    Log.w('定位任务栏红字失败：' + e.message)
  }
  if (box) {
    Log.i('任务栏红字包围盒基准 (' +
      Math.round(box.x0 / eye.sx()) + ',' + Math.round(box.y0 / eye.sy()) + ')~(' +
      Math.round(box.x1 / eye.sx()) + ',' + Math.round(box.y1 / eye.sy()) + ')，点中心 @' + box.cx + ',' + box.cy)
    hand.tap(box.cx, box.cy, '任务栏红字(自动寻路)')
  } else {
    Log.w('任务栏没扫到红字，按兜底点点击')
    hand.tap(Math.round(config.questProbe.click[0] * eye.sx()),
      Math.round(config.questProbe.click[1] * eye.sy()), '任务栏红字(兜底)')
  }
  hand.lockout(config.delays.walkQuietQuest)
  sleep(1200)
  // 3) 等鬼的选项框（寻路 30–60s；鬼在别的图时要经传送 NPC，共可到 ~90s）
  Log.i('等鬼的选项框（寻路 30–60s，可能跨地图传送）')
  if (!waitGhostDialog()) {
    Log.w('没等到鬼的选项框（任务栏红字没点中 / 寻路被打断 / 已经不在原地）')
    saveShot('ghost-timeout-' + (done + 1))
    return false
  }
  // 4) 点「废话少说，收你来了！（战斗）」
  if (!acceptGhostOption()) return false
  // 5) 等开战、等打完
  return waitBattle(false)
}

/**
 * 点完任务栏红字后轮询等「鬼的选项框」（单按钮框）。
 * 途中遇到传送确认框（双按钮，如大唐国境「普陀接引仙女」）就点上面「是的，我要去」继续；
 * 2026-12-21 实测：普陀山的鬼要走 大唐国境→普陀山 传送，全程约 95s。
 */
function waitGhostDialog() {
  const end = Date.now() + config.delays.ghostWalkWait
  let leg = 0
  while (Date.now() < end && running) {
    let kind = optionKind(true)
    if (kind === 'single') return true
    if (kind === 'multi') {
      leg++
      if (leg <= 6) {
        Log.i('去鬼途中遇到传送确认框（第 ' + leg + ' 次），点「是的，我要去」继续赶路')
        acceptTeleportOption('赶路传送')
      }
      sleep(600)
      continue
    }
    sleep(600)
  }
  return false
}

/* ---------------- 兜底 ---------------- */

/**
 * 失败后的兜底：只做「不会把事情搞更糟」的操作：
 *   战斗中 → 什么都不点；
 *   单按钮选项框 → 点掉选项（推进流程）；
 *   双按钮传送框 → 点上面「是的，我要去」（绝不能点下面那个，会被当成取消）；
 *   底部对话框 → 点 ✕ 关；活动弹窗 → 点 ✕ 关。
 */
function recover() {
  try {
    if (isInBattle(true)) {
      Log.w('当前仍在战斗中，兜底不做任何点击')
      return
    }
    if (isFabaoModal(true)) {
      Log.w('兜底：关掉「法宝秘方」弹窗（点「算了」）')
      dismissFabaoModal('兜底')
    }
    let kind = optionKind(true)
    if (kind === 'single') {
      Log.w('兜底：点掉遗留单按钮选项框')
      hand.clearLockout()
      hand.tapPoint('optionBtn', '兜底-选项')
      sleep(1500)
    } else if (kind === 'multi') {
      Log.w('兜底：处理遗留传送确认框')
      acceptTeleportOption('兜底-传送')
    }
    if (isBottomDialog(true)) closeDialogUntilGone('兜底对话框')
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
  lastDoneAt = Date.now()
  saveProgress()
  Log.i('完成第 ' + done + ' 次（今日累计 ' + done + ' 次）')
  Log.status('已完成 ' + done + ' 次')
  notify('钟馗抓鬼完成 ' + done + ' 次')
  if (done === config.dailyLimit) {
    Log.i('已达日常 ' + config.dailyLimit + ' 次；之后全部页钟馗卡片会消失，自动改走「组队」页签（卡片带「完成」角标）继续')
  }
}

function loop() {
  let fail = 0
  let capFix = 0
  let battleRescue = 0
  while (running) {
    Log.status('累计完成 ' + done + ' 次' + (allEntryDead ? '（走组队页）' : ''))
    Log.i('———— 第 ' + (done + 1) + ' 次开始（' + (allEntryDead ? '组队页入口' : '全部页优先') + '）————')
    try {
      ensureGame()
      // 寻路保护期内不做任何操作：点一下就会让正在跑的自动寻路作废
      let quietLeft = hand.quietLeft()
      if (quietLeft > 0) {
        Log.i('寻路保护中，等 ' + Math.ceil(quietLeft / 1000) + 's 再开始新一轮')
        sleep(quietLeft + 200)
      }
      // 屏幕上有上次中断留下的弹层：按「推进/关闭」处理掉，再重新判断
      let k0 = optionKind(true)
      if (k0 === 'single') {
        Log.w('屏幕上有遗留单按钮选项框，先点选项继续')
        if (!acceptOption()) throw new Error('遗留选项框点不掉')
        sleep(1200)
        continue
      }
      if (k0 === 'multi') {
        Log.w('屏幕上有遗留传送确认框，点「是的，我要去」继续')
        acceptTeleportOption('遗留传送')
        sleep(800)
        continue
      }
      if (isFabaoModal(true)) {
        Log.w('屏幕上有遗留的「法宝秘方」弹窗，点「算了」关掉')
        if (!dismissFabaoModal('遗留')) throw new Error('法宝秘方弹窗点不掉')
        sleep(800)
        continue
      }
      if (isBottomDialog(true)) {
        Log.w('屏幕上有遗留底部对话框，先关掉')
        closeDialogUntilGone('遗留对话框')
        continue
      }
      if (isActivityOpen(true)) {
        Log.w('每日活动弹窗还开着（遗留），先关掉')
        if (!ensureActivityClosed()) throw new Error('遗留活动弹窗关不掉')
        continue
      }
      // 已经在战斗中（上次运行中途退出/手动开打）：不点活动、不重复领任务，
      // 安静等这场打完并结算，再记一次完成
      if (isInBattle(true)) {
        Log.w('当前正在战斗中，只等这场战斗结束并结算，不点活动、不重复领任务')
        // 进这一步离上次计数多久？刚记完 1 次就又在「战斗中」（<20s）多半是战斗出场/结算
        // 过渡帧或残影，等它散掉就行，绝不能当第 2 场再记一次
        // （2026-12-22 14:24:38 第 3 次、14:43:01 第 12 次都这样各多记了 1 次）
        let sinceDone = lastDoneAt ? Math.round((Date.now() - lastDoneAt) / 1000) : 999
        if (!waitBattle(true)) throw new Error('进行中的战斗没有正常结算')
        if (sinceDone < 20) {
          Log.w('进入战斗检测时距上次计数只有 ' + sinceDone + 's（上一场结束的过渡帧/残影），不重复计数')
        } else {
          completeRound()
        }
        fail = 0
        capFix = 0
        battleRescue = 0
        continue
      }
      // 身上已经挂着钟馗抓鬼：直接去做，别再点「参加」重复领
      if (hasQuest(true)) {
        Log.w('任务栏已挂着钟馗抓鬼，直接去完成，不再重复领')
        if (!runQuest()) throw new Error('身上那轮钟馗抓鬼没做完')
        completeRound()
        fail = 0
        capFix = 0
        battleRescue = 0
        continue
      }
      // 领新任务：活动 → 日常活动 → 子页签
      if (!openActivity()) throw new Error('打不开每日活动弹窗')
      if (!ensureDailyTab()) throw new Error('进不了日常活动页')
      let res = 'skip'
      // 入口 1：「全部」页（没做满 20 次时钟馗卡片在这里）
      if (!allEntryDead) {
        if (!switchSubTab('all')) throw new Error('切不到日常活动-全部子页签')
        res = joinZhongkui('全部页')
        if (res === 'nocard' || res === 'nobtn') {
          // 全部页已经没有可参加的钟馗卡（多半今日 20 次做满）→ 记住，之后直接走组队页
          allEntryDead = true
          if (store) store.put('allEntryDead', true)
          Log.w('「全部」页没有可参加的钟馗卡片（' + res + '），之后改走「组队」页签')
        } else if (res !== 'ok') {
          Log.w('「全部」页钟馗卡片参加失败（' + res + '），改走「组队」页重试一次')
        }
      }
      // 入口 2：「组队」页（20 次后走这里；或全部页失败时兜底）
      if (res !== 'ok') {
        if (!isActivityOpen(true)) {
          if (!openActivity()) throw new Error('打不开每日活动弹窗（组队入口前）')
        }
        if (!ensureDailyTab()) throw new Error('进不了日常活动页（组队入口前）')
        if (!switchSubTab('team')) throw new Error('切不到日常活动-组队子页签')
        res = joinZhongkui('组队页')
        if (res !== 'ok') throw new Error('全部/组队两个入口都没接下钟馗抓鬼（' + res + '）')
      }
      if (!runQuest()) throw new Error('本轮没等到战斗结束')
      completeRound()
      fail = 0
      capFix = 0
      battleRescue = 0
    } catch (e) {
      // 被 forceStop / 手动停止 打断：立刻退出，别当普通失败吞掉继续跑。
      // 旧版把它记成一次失败后接着循环，结果新实例的 forceStop 停不掉旧实例，
      // 两个实例同时抢点击（2026-12-21 15:19~15:22 实机踩过：Image is already closed / 切不到页签）。
      if (isStopSignal(e)) {
        Log.w('收到停止信号，脚本退出')
        return 'stop'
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
        // 如果失败时人还在战斗里（战斗弹窗盖住回合牌误判、或那场战斗还没结束），
        // 别把脚本停掉：先把这场打完、记一次完成、失败计数清零再继续（最多救 3 次）。
        if (isInBattle(true) && battleRescue < 3) {
          battleRescue++
          Log.w('连续失败 3 次但当前仍在战斗中（第 ' + battleRescue + ' 次救援），先等这场战斗结束再继续，不退出')
          fail = 0
          if (waitBattle(true)) completeRound()
          continue
        }
        Log.e('连续失败 3 次，停止脚本')
        notify('连续失败 3 次，脚本已停止，请看日志')
        return 'fail'
      }
    }
  }
  return 'stop'
}

/**
 * 收工。本脚本没有自然结束节点（20 次后继续组队页循环），只会在
 * 连续失败 3 次（'fail'）或用户手动停止（'stop'）时退出；两种都保留全部日志与截图证据。
 */
function finish(reason) {
  if (reason === 'fail') {
    Log.e('脚本因连续失败停止，今日累计完成 ' + done + ' 次')
    notify('钟馗抓鬼因连续失败停止，今日完成 ' + done + ' 次，请看日志')
  } else {
    Log.w('脚本被停止，今日累计完成 ' + done + ' 次')
  }
  Log.status('结束：今日完成 ' + done + ' 次')
  sleep(1500)
  Log.close()
  exit()
}

/**
 * 找本项目里其它还在跑的脚本实例（返回 {src, id, engine}），没有返回 null。
 * 两个实例同时跑会互相抢点击，表现为「按钮总是关不掉」「计数忽前忽后」。
 *
 * 注意：AutoX 的 engines.all() 每次都会把引擎重新包一层 NativeJavaObject，
 * 所以 `e === engines.myEngine()` 永远不成立，必须用 getId() 比数值来排除自己。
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
      // tools/run.js 是在自己的引擎里直接 require main.js：run.js 引擎本身就是脚本引擎，
      // 所以这里不跳过 run.js（旧版跳过 '/tools/run.js'，结果用 run.js 连点两次运行会漏掉
      // 旧实例，两个实例互相抢点击）。只按「源路径含本项目名 + 不是自己 id」认定。
      if (src.indexOf('mhxy-zhongkui') >= 0) return { src: src, id: eid, engine: e }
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
  return m.indexOf('recycled') >= 0 ||
    m.indexOf('ScreenCapturer') >= 0 ||
    m.indexOf('截图返回空') >= 0
}

function safeCond(fn) {
  try { return String(!!fn()) } catch (e) { return '?' }
}

function safeOptionKind() {
  try { return '"' + optionKind(false) + '"' } catch (e) { return '?' }
}

function main() {
  Log.init()
  Log.i('钟馗抓鬼脚本启动 build=' + BUILD + '，dryRun=' + config.dryRun)
  Log.i('关键参数：参加后禁点=' + (config.delays.walkQuietJoin / 1000) + 's，任务栏后禁点=' +
    (config.delays.walkQuietQuest / 1000) + 's，任务绿/红门槛=' +
    config.questProbe.greenMin + '/' + config.questProbe.redMin + '，图标 MAD 上限=' +
    config.cardGrid.iconMatch.maxMad + '（完成角标 ' + config.cardGrid.iconMatch.maxMadDone + '）')
  notify('钟馗抓鬼 build ' + BUILD + ' 启动中…')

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
  Log.i('今日已完成 ' + done + ' 次；入口=' + (allEntryDead ? '组队页（全部页已标记不可用）' : '全部页优先'))
  Log.i('当前状态：活动弹窗=' + safeCond(isActivityOpen) +
    ' 日常页=' + safeCond(isDailyPage) +
    ' 选项框=' + safeOptionKind() +
    ' 底部对话=' + safeCond(isBottomDialog) +
    ' 战斗中=' + safeCond(isInBattle) +
    ' 钟馗任务=' + safeCond(hasQuest))
  notify('钟馗抓鬼就绪：今日已 ' + done + ' 次')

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
