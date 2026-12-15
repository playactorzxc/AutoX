/**
 * 标定工具：把当前画面整屏 + 每块区域裁图存盘，并打印各区域 OCR 结果。
 *
 * 用法：AutoX 里直接运行本文件。产物在 /sdcard/脚本/mhxy-xuanwu/shots/。
 * 看什么：
 *   - 某区域打印为空 → 该区域坐标要改（框歪了或者太小）
 *   - 文字对得上 → 说明该步锚点可直接用
 * 结果同时写进 shots/calibrate.log，出错也会把堆栈写进去。
 */
const config = require('../config.js')
const eye = require('../lib/eye.js')

const outDir = '/sdcard/脚本/mhxy-xuanwu/shots/'
files.ensureDir(outDir + 'init.txt')
const logPath = outDir + 'calibrate.log'

function say(msg) {
  console.log(msg)
  try { files.append(logPath, msg + '\n') } catch (e) {}
}

function stamp() {
  const d = new Date()
  function p(n) { return n < 10 ? '0' + n : '' + n }
  return '' + d.getHours() + p(d.getMinutes()) + p(d.getSeconds())
}

function saveRegion(name, region) {
  const r = eye.toScreen(region)
  const img = images.clip(eye.shot(true), r[0], r[1], r[2], r[3])
  const path = outDir + stamp() + '_' + name + '.png'
  images.save(img, path)
  img.recycle()

  const list = eye.ocr(region)
  say('=== ' + name + ' 基准框' + JSON.stringify(region) + ' → 实机像素' + JSON.stringify(r))
  if (!list.length) {
    say('    (空) 这块没识别到字，坐标要调整')
  }
  for (let i = 0; i < list.length; i++) {
    const it = list[i]
    say('    「' + it.text + '」 conf=' + Number(it.conf).toFixed(2) +
      ' 基准坐标≈' + Math.round(it.cx / eye.sx()) + ',' + Math.round(it.cy / eye.sy()))
  }
}

function main() {
  files.write(logPath, '')
  say('相机启动：requestScreenCapture(true) 强制横屏')

  if (!requestScreenCapture(true)) {
    say('!! 截图权限被拒绝，什么都没法做')
    return
  }
  sleep(1000)

  eye.init()
  const s = eye.size()
  say('屏幕 ' + s.w + 'x' + s.h + '  基准 ' + config.base.w + 'x' + config.base.h +
    '  缩放 ' + eye.sx().toFixed(3) + '/' + eye.sy().toFixed(3))

  const full = outDir + stamp() + '_full.png'
  images.save(eye.shot(true), full)
  say('整屏截图 → ' + full)

  for (var name in config.regions) {
    try {
      saveRegion(name, config.regions[name])
    } catch (e) {
      say('!! 区域 ' + name + ' 出错：' + e.message)
    }
  }

  try {
    const line = eye.findRedLine(config.regions.questPanel)
    if (line) {
      say('任务栏红字命中：「' + line.text + '」 点 ' + Math.round(line.cx) + ',' + Math.round(line.cy))
    } else {
      say('任务栏红字没命中：可能当前没有进行中的任务（空闲时这里是「打开活动看看吧」）')
    }
  } catch (e) {
    say('!! 红字检测出错：' + e.message)
  }

  say('标定完成，图存在 ' + outDir)
  toastLog('标定完成，看图 ' + outDir)
}

try {
  main()
} catch (e) {
  say('!! 脚本异常：' + e.message)
  say(String(e.stack || ''))
}
