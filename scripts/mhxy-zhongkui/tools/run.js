/**
 * 一键入口 + 自诊断启动器
 *
 * 为什么不再用 engines.execScriptFile 起新引擎：
 *   之前用它启动 main.js，出错时 run.log 和 crash.log 都是空的（新引擎里什么都看不到），
 *   完全没法定位。现在改成「在 run.js 自己的引擎里直接 require main.js」——
 *   这个引擎确定是好的（run.log 就是它写的），任何加载期错误都能被下面这个 catch 抓住写进日志。
 *
 * require 用绝对路径：AutoX 的模块解析里 moduleId 以 "/" 开头会直接当文件加载
 * （AssetAndUrlModuleSourceProvider.loadFromPrivilegedLocations），
 * 而 main.js 内部的 require('./config.js') 会按 main.js 自己的位置解析，不受当前目录影响。
 */
const ROOT = '/sdcard/脚本/mhxy-zhongkui'
const ENTRY = ROOT + '/main.js'
const LOG = ROOT + '/shots/run.log'

function pad(n) { return n < 10 ? '0' + n : '' + n }

function say(m) {
  const d = new Date()
  const t = pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds())
  const line = '[' + t + '] ' + m
  try { console.log(line) } catch (e) {}
  try {
    files.ensureDir(LOG)
    files.append(LOG, line + '\n')
  } catch (e) { /* 写不了就只打印 */ }
}

function describe(e) {
  let cls = ''
  try { cls = e.javaException ? e.javaException.getClass().getName() : '' } catch (e1) {}
  const name = cls || (e && e.name) || (e && e.constructor && e.constructor.name) || 'Error'
  const msg = String((e && e.message) || e)
  return name + ': ' + msg
}

function isStopSignal(e) {
  const s = describe(e)
  return s.indexOf('ScriptInterrupted') >= 0
}

say('==== run.js 启动 ' + new Date().toLocaleString() + ' ====')
try { say('本引擎脚本: ' + engines.myEngine().getSource()) } catch (e) { say('取引擎路径失败: ' + describe(e)) }
say('main.js 存在: ' + files.exists(ENTRY))

let started = false
try {
  require(ENTRY)
  started = true
  say('main.js 已返回（正常结束）')
} catch (e) {
  if (isStopSignal(e)) {
    started = true
    say('main.js 已停止（exit 或手动停止，属正常结束）')
  } else {
    say('！！main.js 抛出异常：' + describe(e))
    say(String((e && e.stack) || '(无堆栈)'))
    try { toastLog('main 报错：' + ((e && e.message) || e)) } catch (e1) {}
  }
}

say(started ? '==== run.js 结束 ====' : '==== run.js 结束（main 未能正常启动）====')
