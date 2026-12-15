/**
 * 检查同一个函数作用域内重复声明（const/let/var 同名两次）。
 * 背景：AutoX 的 Rhino 把 const/let 当函数作用域，重名直接
 * "TypeError: redeclaration of const x"，整个模块加载失败。
 *
 * 用法：node check-redecl.js <文件或目录>...
 */
const fs = require('fs')
const path = require('path')

function findMatchingBrace(src, openIdx) {
  let depth = 0
  for (let i = openIdx; i < src.length; i++) {
    const ch = src[i]
    if (ch === '{') depth++
    else if (ch === '}') {
      depth--
      if (depth === 0) return i
    }
  }
  return -1
}

/** 找出源码里所有 function 体（含嵌套），返回 {name, start, end, bodyStart} */
function collectFunctions(src) {
  const out = []
  const re = /\bfunction\b\s*([A-Za-z0-9_$]*)\s*\(/g
  let m
  while ((m = re.exec(src)) !== null) {
    // 从参数括号后找函数体左花括号
    let i = m.index + m[0].length
    let depth = 1
    while (i < src.length && depth > 0) {
      if (src[i] === '(') depth++
      else if (src[i] === ')') depth--
      i++
    }
    while (i < src.length && src[i] !== '{' && src[i] !== ';') i++
    if (src[i] !== '{') continue
    const end = findMatchingBrace(src, i)
    if (end < 0) continue
    out.push({ name: m[1] || '(匿名)', start: i, end: end, bodyStart: i + 1 })
  }
  return out
}

/** 去掉注释和字符串，避免正则误判 */
function strip(src) {
  let out = ''
  let i = 0
  while (i < src.length) {
    const ch = src[i]
    const nx = src[i + 1]
    if (ch === '/' && nx === '/') {
      while (i < src.length && src[i] !== '\n') i++
    } else if (ch === '/' && nx === '*') {
      i += 2
      while (i < src.length && !(src[i] === '*' && src[i + 1] === '/')) i++
      i += 2
    } else if (ch === '"' || ch === "'" || ch === '`') {
      const q = ch
      i++
      while (i < src.length && src[i] !== q) {
        if (src[i] === '\\') i++
        i++
      }
      i++
      out += '""'
    } else {
      out += ch
      i++
    }
  }
  return out
}

function declsIn(src, from, to, skipRanges) {
  const seg = src.slice(from, to)
  const names = []
  const re = /\b(const|let|var)\s+([A-Za-z0-9_$][A-Za-z0-9_$,\s=]*)/g
  let m
  while ((m = re.exec(seg)) !== null) {
    const absPos = from + m.index
    let skipped = false
    for (const r of skipRanges) {
      if (absPos >= r.start && absPos <= r.end) { skipped = true; break }
    }
    if (skipped) continue
    // 只取声明头（到 = 或 ; 为止），再按逗号切开取名字
    let head = m[2]
    const stop = head.search(/[=;\n]/)
    if (stop >= 0) head = head.slice(0, stop)
    head.split(',').forEach(function (part) {
      const nm = part.trim().match(/^([A-Za-z0-9_$]+)/)
      if (nm) names.push(nm[1])
    })
    // 处理 for (let i = 0, j = 0; ...) 之外的续行声明
    re.lastIndex = m.index + m[0].length
  }
  return names
}

/**
 * 找出循环体（for/while 后紧跟 { } 的）里面的 const 声明。
 * Rhino 1.7.14 的 const 只认第一次赋值：循环第 2 次及以后仍停留在第一次的值，
 * 实测 const L = layouts[i] 在 for 循环里永远拿到 layouts[0]。循环内请用 let/var。
 */
function loopConsts(src) {
  const hits = []
  const seen = {}
  const re = /\b(for|while)\s*\(/g
  let m
  while ((m = re.exec(src)) !== null) {
    let i = m.index + m[0].length
    let depth = 1
    while (i < src.length && depth > 0) {
      if (src[i] === '(') depth++
      else if (src[i] === ')') depth--
      i++
    }
    while (i < src.length && /\s/.test(src[i])) i++
    if (src[i] !== '{') continue
    const end = findMatchingBrace(src, i)
    if (end < 0) continue
    const seg = src.slice(i + 1, end)
    const cre = /\bconst\s+([A-Za-z0-9_$]+)/g
    let cm
    while ((cm = cre.exec(seg)) !== null) {
      const abs = i + 1 + cm.index
      const line = src.slice(0, abs).split('\n').length
      const key = cm[1] + '@' + line
      if (seen[key]) continue
      seen[key] = 1
      hits.push({ name: cm[1], line: line })
    }
  }
  return hits
}

function checkFile(file) {
  const raw = fs.readFileSync(file, 'utf8')
  const src = strip(raw)
  const fns = collectFunctions(src)
  const problems = []

  // 顶层作用域：整个文件减去所有函数体
  const top = declsIn(src, 0, src.length, fns)
  findDup(top, '顶层', problems)

  for (const fn of fns) {
    const nested = fns.filter(function (f) {
      return f !== fn && f.start > fn.start && f.end < fn.end
    })
    const names = declsIn(src, fn.bodyStart, fn.end, nested)
    findDup(names, fn.name, problems)
  }

  loopConsts(src).forEach(function (hit) {
    problems.push('循环内 const ' + hit.name + '（约第 ' + hit.line + ' 行，Rhino 里会恒为第一次的值，请改 let/var）')
  })
  return problems
}

function findDup(names, scope, problems) {
  const seen = {}
  for (const n of names) {
    if (seen[n]) {
      if (seen[n] === 1) problems.push(scope + '：' + n)
      seen[n]++
    } else {
      seen[n] = 1
    }
  }
}

const args = process.argv.slice(2)
const files = []
function walk(p) {
  const st = fs.statSync(p)
  if (st.isDirectory()) {
    fs.readdirSync(p).forEach(function (f) { walk(path.join(p, f)) })
  } else if (p.endsWith('.js')) {
    files.push(p)
  }
}
args.forEach(walk)

let total = 0
files.forEach(function (f) {
  const probs = checkFile(f)
  if (probs.length) {
    total += probs.length
    console.log('✗ ' + f)
    probs.forEach(function (p) { console.log('    重复声明 ' + p) })
  } else {
    console.log('✓ ' + f)
  }
})
console.log(total ? ('\n共 ' + total + ' 处重复声明，Rhino 会直接报 redeclaration') : '\n没有重复声明')
process.exit(total ? 1 : 0)
