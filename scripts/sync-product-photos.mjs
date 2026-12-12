#!/usr/bin/env node

import { createHash } from 'node:crypto'
import { existsSync, statSync, realpathSync } from 'node:fs'
import { mkdir, copyFile, writeFile } from 'node:fs/promises'
import path from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'
import { spawn } from 'node:child_process'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const defaultMappingPath = path.join(root, 'scripts', 'product-photo-mappings.json')

function printUsage() {
  console.log(`Usage:
  node scripts/sync-product-photos.mjs [options]

Options:
  --ids 2,3,4,7      Process only these approved equipment IDs.
  --apply            Write images, database fields, backups, and rollback files.
  --allow-pending    Explicitly permit entries marked pending-confirm (review required).
  --repair-missing   Clear image fields whose every uploaded URL is missing on disk.
  --dry-run          Print the plan without writing anything (default).
  --rollback FILE    Read rollback.json; combine with --apply to restore DB/static originals.
  --mapping FILE     Alternative mapping JSON.
  --source DIR       Directory holding the original product photos (overrides PRODUCT_PHOTO_SOURCE_DIR).
  --mysql PATH       MySQL client executable (default: MYSQL_BIN or mysql).

数据库凭据只能通过环境变量提供：
  DB_HOST（默认 localhost）、DB_PORT（默认 3306）、DB_NAME（默认 photography_rental）、
  DB_USERNAME（默认 root）、DB_PASSWORD（必填，无默认值）。

Sharp is resolved from frontend/node_modules/sharp or SHARP_MODULE_PATH.`)
}

function parseArgs(argv) {
  const options = {
    apply: false,
    allowPending: false,
    rollbackPath: '',
    mappingPath: defaultMappingPath,
    mysql: process.env.MYSQL_BIN || 'mysql',
    sourceDir: '',
    ids: null,
    repairMissing: false
  }

  for (let index = 0; index < argv.length; index += 1) {
    const arg = argv[index]
    if (arg === '--apply') options.apply = true
    else if (arg === '--allow-pending') options.allowPending = true
    else if (arg === '--repair-missing') options.repairMissing = true
    else if (arg === '--dry-run') options.apply = false
    else if (arg === '--help' || arg === '-h') options.help = true
    else if (arg === '--rollback') options.rollbackPath = argv[++index] || ''
    else if (arg === '--mapping') options.mappingPath = path.resolve(argv[++index] || '')
    else if (arg === '--source') options.sourceDir = path.resolve(argv[++index] || '')
    else if (arg === '--mysql') options.mysql = argv[++index] || 'mysql'
    else if (arg === '--ids') {
      options.ids = (argv[++index] || '')
        .split(',')
        .map(value => Number.parseInt(value, 10))
        .filter(Number.isFinite)
    } else {
      throw new Error(`Unknown option: ${arg}`)
    }
  }

  return options
}

// 认证凭据只能来自环境变量，不做任何默认值回退，且不打印其值。
function assertDbCredentials() {
  if (!process.env.DB_PASSWORD) {
    throw new Error(
      '缺少环境变量 DB_PASSWORD：数据库口令必须通过该环境变量提供（无默认值）。' +
      '请先设置 DB_PASSWORD 再运行本脚本。'
    )
  }
}

// 素材目录只能通过 --source、PRODUCT_PHOTO_SOURCE_DIR 或映射文件（相对仓库根的路径）指定。
function resolveSourceDir(mapping, options) {
  const candidates = []
  if (options.sourceDir) candidates.push({ from: '--source', value: options.sourceDir })
  if (process.env.PRODUCT_PHOTO_SOURCE_DIR) {
    candidates.push({ from: 'PRODUCT_PHOTO_SOURCE_DIR', value: path.resolve(process.env.PRODUCT_PHOTO_SOURCE_DIR) })
  }
  if (mapping.sourceDir) {
    candidates.push({ from: 'mapping.sourceDir', value: path.resolve(root, mapping.sourceDir) })
  }

  if (!candidates.length) {
    throw new Error(
      '未指定素材目录。请使用 --source <目录>、环境变量 PRODUCT_PHOTO_SOURCE_DIR=<目录>，' +
      '或在映射文件中把 sourceDir 设为相对仓库根的路径。本脚本不会扫描其他目录，也不会创建目录。'
    )
  }

  const chosen = candidates[0]
  if (!existsSync(chosen.value)) {
    throw new Error(`素材目录不存在（来源 ${chosen.from}）: ${chosen.value}`)
  }
  const stat = statSync(chosen.value)
  if (!stat.isDirectory()) {
    throw new Error(`素材目录不是目录（来源 ${chosen.from}）: ${chosen.value}`)
  }
  return chosen.value
}

async function loadSharp() {
  const candidates = [
    process.env.SHARP_MODULE_PATH,
    path.join(root, 'frontend', 'node_modules', 'sharp', 'dist', 'index.mjs')
  ].filter(Boolean)

  for (const candidate of candidates) {
    if (existsSync(candidate)) {
      return import(pathToFileURL(candidate).href)
    }
  }

  throw new Error('Sharp was not found. Run "npm install -D sharp" in frontend/ or set SHARP_MODULE_PATH.')
}

async function loadJson(file) {
  const { default: fs } = await import('node:fs/promises')
  return JSON.parse(await fs.readFile(file, 'utf8'))
}

function sha256(buffer) {
  return createHash('sha256').update(buffer).digest('hex')
}

function parseImageField(value) {
  const text = String(value || '').trim()
  if (!text) return []
  if (text.startsWith('[')) {
    try {
      const parsed = JSON.parse(text)
      return Array.isArray(parsed) ? parsed.filter(Boolean).map(String) : []
    } catch {
      return []
    }
  }
  return text.split(',').map(part => part.trim()).filter(Boolean)
}

function normalizeOldImages(value) {
  const text = String(value ?? '').trim()
  return !text || text === 'NULL' ? null : text
}

function sqlString(value) {
  if (value === null || value === undefined) return 'NULL'
  return `'${String(value).replace(/\\/g, '\\\\').replace(/'/g, "''")}'`
}

function timestamp() {
  const now = new Date()
  const pad = value => String(value).padStart(2, '0')
  return `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}-${pad(now.getHours())}${pad(now.getMinutes())}${pad(now.getSeconds())}`
}

async function estimateWhiteBalance(sharp, source) {
  const { data, info } = await sharp(source)
    .rotate()
    .flatten({ background: '#F7F5F0' })
    .resize(64, 64, { fit: 'inside' })
    .removeAlpha()
    .raw()
    .toBuffer({ resolveWithObject: true })

  let count = 0
  const sums = [0, 0, 0]
  for (let offset = 0; offset < data.length; offset += info.channels) {
    const red = data[offset]
    const green = data[offset + 1]
    const blue = data[offset + 2]
    const luminance = 0.2126 * red + 0.7152 * green + 0.0722 * blue
    if (luminance >= 236) {
      sums[0] += red
      sums[1] += green
      sums[2] += blue
      count += 1
    }
  }

  if (count < 16) return [1, 1, 1]
  const target = [247, 245, 240]
  return target.map((channel, index) => {
    const mean = sums[index] / count
    const scale = mean > 0 ? channel / mean : 1
    return Math.min(1.15, Math.max(0.85, scale))
  })
}

async function exportVariant(sharp, source, whiteBalance, width, height, destination) {
  let quality = 86
  let output

  do {
    output = await sharp(source)
      .rotate()
      .linear(whiteBalance, [0, 0, 0])
      .flatten({ background: '#F7F5F0' })
      .modulate({ saturation: 0.94 })
      .resize(width, height, {
        fit: 'contain',
        background: '#F7F5F0',
        kernel: 'lanczos3'
      })
      .toColorspace('srgb')
      .withMetadata({
        icc: 'srgb',
        exif: { IFD0: { Orientation: '1' } }
      })
      .webp({ quality, effort: 6, smartSubsample: true })
      .toBuffer()
    quality -= 4
  } while (output.length > 300 * 1024 && quality >= 70)

  await writeFile(destination, output)
  return {
    destination,
    width,
    height,
    bytes: output.length,
    sha256: sha256(output)
  }
}

function outputNames(entry, width) {
  const base = `equipment--${entry.equipmentId}--${entry.slug}`
  return {
    square: `${base}-${width}.webp`,
    portrait: `${base}-portrait-${width}.webp`
  }
}

function stripQuery(url) {
  const queryIndex = url.indexOf('?')
  return queryIndex === -1 ? url : url.slice(0, queryIndex)
}

async function processEntry(sharp, mapping, entry, uploadRoot, cacheVersion) {
  const source = path.join(mapping.sourceDir, entry.source)
  if (!existsSync(source)) throw new Error(`Missing source: ${source}`)

  const dimensions = [
    { width: 1600, height: 1600, portraitHeight: 2000 },
    { width: 960, height: 960, portraitHeight: 1200 },
    { width: 480, height: 480, portraitHeight: 600 }
  ]
  const whiteBalance = await estimateWhiteBalance(sharp, source)
  const files = []

  for (const dimension of dimensions) {
    const names = outputNames(entry, dimension.width)
    files.push(await exportVariant(
      sharp,
      source,
      whiteBalance,
      dimension.width,
      dimension.height,
      path.join(uploadRoot, names.square)
    ))
    files.push(await exportVariant(
      sharp,
      source,
      whiteBalance,
      dimension.width,
      dimension.portraitHeight,
      path.join(uploadRoot, names.portrait)
    ))
  }

  const names = outputNames(entry, 1600)
  return {
    entry,
    source,
    primaryUrl: `/uploads/${names.square}?v=${cacheVersion}`,
    squareName: names.square,
    portraitName: names.portrait,
    files
  }
}

async function backupOldFiles(mapping, results, applied) {
  await mkdir(mapping.backupDir, { recursive: true })
  for (const result of results) {
    for (const url of parseImageField(result.oldImages)) {
      const filename = stripQuery(url).replace(/^\/uploads\//, '')
      const source = path.join(mapping.uploadDir, filename)
      if (!filename || !existsSync(source)) continue
      const destination = path.join(mapping.backupDir, filename)
      if (existsSync(destination)) continue
      if (applied) await copyFile(source, destination)
    }
  }
}

function buildRollback(mapping, results, previousRollback) {
  const prior = Array.isArray(previousRollback?.entries) ? previousRollback.entries : []
  const currentIds = new Set(results.map(result => result.entry.equipmentId))
  const retained = prior.filter(item => !currentIds.has(item.equipmentId))
  return {
    createdAt: new Date().toISOString(),
    backupDir: path.resolve(root, mapping.backupDir),
    uploadDir: path.resolve(root, mapping.uploadDir),
    entries: [...retained, ...results.map(result => {
      const oldRecord = prior.find(item => item.equipmentId === result.entry.equipmentId)
      return {
        equipmentId: result.entry.equipmentId,
        name: result.entry.name,
        oldImages: oldRecord?.oldImages !== undefined
          ? normalizeOldImages(oldRecord.oldImages)
          : normalizeOldImages(result.oldImages),
        oldEquipmentImageRows: oldRecord?.oldEquipmentImageRows ?? [],
        newImageUrl: result.repairOnly ? null : result.primaryUrl,
        newImageNames: result.repairOnly ? [] : [result.squareName, result.portraitName]
      }
    })]
  }
}

function buildRollbackSql(rollback) {
  const lines = [
    'START TRANSACTION;',
    `-- Restore only product-photo fields touched on ${rollback.createdAt}.`
  ]
  for (const entry of rollback.entries) {
    lines.push(`UPDATE equipment SET images = ${sqlString(entry.oldImages)} WHERE id = ${entry.equipmentId};`)
    if (entry.newImageUrl) {
      lines.push(`DELETE FROM equipment_image WHERE equipment_id = ${entry.equipmentId} AND url = ${sqlString(stripQuery(entry.newImageUrl))};`)
    }
  }
  lines.push('COMMIT;')
  return `${lines.join('\n')}\n`
}

function runMysql(mysqlExecutable, options, sql) {
  assertDbCredentials()
  const args = [
    '--batch',
    '--raw',
    '--default-character-set=utf8mb4',
    '-h', process.env.DB_HOST || 'localhost',
    '-P', process.env.DB_PORT || '3306',
    '-u', process.env.DB_USERNAME || 'root',
    '-D', process.env.DB_NAME || 'photography_rental',
    '-e', sql
  ]

  return new Promise((resolve, reject) => {
    const child = spawn(mysqlExecutable, args, {
      // 口令只经环境变量传入，不进入命令行参数，也不写入日志。
      env: { ...process.env, MYSQL_PWD: process.env.DB_PASSWORD },
      stdio: ['ignore', 'pipe', 'pipe'],
      shell: false
    })
    let stdout = ''
    let stderr = ''
    child.stdout.on('data', chunk => { stdout += chunk })
    child.stderr.on('data', chunk => { stderr += chunk })
    child.on('error', reject)
    child.on('close', code => {
      if (code === 0) resolve(stdout)
      else reject(new Error(`MySQL exited with ${code}: ${stderr.trim() || stdout.trim()}`))
    })
  })
}

function buildDbSql(result) {
  const urlWithoutQuery = stripQuery(result.primaryUrl)
  return [
    `UPDATE equipment SET images = ${sqlString(JSON.stringify([result.primaryUrl]))} WHERE id = ${result.entry.equipmentId};`,
    `INSERT INTO equipment_image (equipment_id, url, sort)
SELECT ${result.entry.equipmentId}, ${sqlString(urlWithoutQuery)}, next_sort
FROM (
  SELECT COALESCE(MAX(sort) + 1, 0) AS next_sort
  FROM equipment_image
  WHERE equipment_id = ${result.entry.equipmentId}
) AS next_row
WHERE NOT EXISTS (
  SELECT 1 FROM equipment_image
  WHERE equipment_id = ${result.entry.equipmentId} AND url = ${sqlString(urlWithoutQuery)}
);`
  ].join('\n')
}

function isInsideDirectory(baseDir, targetPath) {
  const base = path.resolve(baseDir)
  const target = path.resolve(targetPath)
  return target === base || target.startsWith(`${base}${path.sep}`)
}

// 解析最近的已存在祖先的真实路径，用于识别符号链接导致的越界。
function resolvedRealPath(targetPath) {
  let current = path.resolve(targetPath)
  const tail = []
  while (!existsSync(current)) {
    const parent = path.dirname(current)
    if (parent === current) return ''
    tail.unshift(path.basename(current))
    current = parent
  }
  try {
    return path.join(realpathSync(current), ...tail)
  } catch {
    return ''
  }
}

function assertSafeFileName(filename, label) {
  if (!filename) throw new Error(`回滚中止：${label} 文件名为空。`)
  if (filename.includes('\0')) throw new Error(`回滚中止：${label} 文件名含非法字符。`)
  if (path.isAbsolute(filename) || /^[a-zA-Z]:/.test(filename)) {
    throw new Error(`回滚中止：${label} 文件名不得为绝对路径: ${filename}`)
  }
  const segments = filename.split(/[\\/]+/)
  if (segments.some(segment => segment === '..' || segment === '.' || segment === '')) {
    throw new Error(`回滚中止：${label} 文件名含路径穿越或非法片段: ${filename}`)
  }
}

// 校验 base/filename 解析后仍位于 base 内，并检查已存在祖先的真实路径（防符号链接绕过）。
function assertContainedTarget(baseDir, filename, label) {
  assertSafeFileName(filename, label)
  const base = path.resolve(baseDir)
  if (!existsSync(base)) throw new Error(`回滚中止：${label} 目标目录不存在: ${base}`)
  const target = path.resolve(base, filename)
  if (!isInsideDirectory(base, target) || target === base) {
    throw new Error(`回滚中止：${label} 路径越界: ${target}`)
  }
  const baseReal = resolvedRealPath(base)
  const targetReal = resolvedRealPath(target)
  if (baseReal && targetReal && !isInsideDirectory(baseReal, targetReal)) {
    throw new Error(`回滚中止：${label} 真实路径越界（疑似符号链接）: ${targetReal}`)
  }
  return target
}

// rollback.json 中的目录必须是仓库内的 _backup 目录与 uploads 目录，且 rollback.sql 必须位于备份目录内。
function validateRollbackPaths(rollback, rollbackPath) {
  const repoRoot = path.resolve(root)
  const uploadRoot = path.resolve(root, 'uploads')
  if (!rollback || typeof rollback !== 'object') throw new Error('回滚中止：rollback.json 内容无效。')
  if (!rollback.backupDir || !rollback.uploadDir) {
    throw new Error('回滚中止：rollback.json 缺少 backupDir 或 uploadDir。')
  }

  const backupDir = path.resolve(rollback.backupDir)
  const uploadDir = path.resolve(rollback.uploadDir)

  if (!isInsideDirectory(repoRoot, backupDir)) {
    throw new Error(`回滚中止：backupDir 不在仓库内: ${backupDir}`)
  }
  if (!backupDir.split(path.sep).includes('_backup')) {
    throw new Error(`回滚中止：backupDir 不在 _backup 目录下: ${backupDir}`)
  }
  if (!isInsideDirectory(uploadRoot, uploadDir)) {
    throw new Error(`回滚中止：uploadDir 不在 uploads 目录内: ${uploadDir}`)
  }

  const sqlPath = path.resolve(path.dirname(rollbackPath), 'rollback.sql')
  if (!isInsideDirectory(backupDir, sqlPath)) {
    throw new Error(`回滚中止：rollback.sql 不在备份目录内: ${sqlPath}`)
  }
  if (!existsSync(sqlPath)) {
    throw new Error(`回滚中止：rollback.sql 不存在: ${sqlPath}`)
  }

  return { backupDir, uploadDir, sqlPath }
}

async function main() {
  const options = parseArgs(process.argv.slice(2))
  if (options.help) {
    printUsage()
    return
  }

  if (options.rollbackPath) {
    if (!options.apply) {
      console.log('Rollback plan loaded; add --apply to execute it.')
      return
    }

    assertDbCredentials()
    const rollbackPath = path.resolve(options.rollbackPath)
    const rollback = await loadJson(rollbackPath)
    const rollbackPaths = validateRollbackPaths(rollback, rollbackPath)

    // 先完成全部路径校验，再执行数据库恢复与文件恢复；任何校验失败都不会产生写入。
    const restorePlan = []
    for (const entry of rollback.entries || []) {
      for (const url of parseImageField(entry.oldImages)) {
        const filename = stripQuery(url).replace(/^\/uploads\//, '')
        if (!filename) continue
        const source = assertContainedTarget(rollbackPaths.backupDir, filename, '备份文件')
        const target = assertContainedTarget(rollbackPaths.uploadDir, filename, '恢复目标')
        if (existsSync(source)) restorePlan.push({ filename, source, target })
      }
    }

    const { readFile } = await import('node:fs/promises')
    await runMysql(options.mysql, options, await readFile(rollbackPaths.sqlPath, 'utf8'))

    for (const item of restorePlan) {
      await copyFile(item.source, item.target)
      console.log(`Restored ${item.filename}`)
    }

    console.log(`Restored ${(rollback.entries || []).length} equipment image field(s).`)
    return
  }

  const mapping = await loadJson(options.mappingPath)
  assertDbCredentials()
  mapping.sourceDir = resolveSourceDir(mapping, options)
  const selected = mapping.entries.filter(entry => !options.ids || options.ids.includes(entry.equipmentId))
  const blocked = selected.filter(entry => (
    entry.status === 'pending-confirm' &&
    !options.allowPending &&
    !(options.repairMissing && entry.repairMissingOnly)
  ))
  if (blocked.length) {
    console.warn('Refusing to guess. Pending entries require --allow-pending after manual review:')
    for (const entry of blocked) {
      console.warn(`- ${entry.equipmentId}: ${entry.name} (${entry.source}) — ${entry.reviewNote}`)
    }
    process.exitCode = 2
    return
  }

  const entries = selected.filter(entry => entry.status === 'approved' || options.allowPending)
  const processEntries = entries.filter(entry => !entry.repairMissingOnly)
  const repairEntries = selected.filter(entry => options.repairMissing && entry.repairMissingOnly)
  const results = repairEntries.map(entry => ({ entry, repairOnly: true, oldImages: null, files: [] }))

  if (processEntries.length) {
    const sharpModule = await loadSharp()
    const sharp = sharpModule.default || sharpModule
    const uploadRoot = path.resolve(root, mapping.uploadDir)
    const cacheVersion = timestamp()

    for (const entry of processEntries) {
      const processed = await processEntry(sharp, mapping, entry, uploadRoot, cacheVersion)
      processed.oldImages = null
      results.push(processed)
    }
  }

  {
    const currentRows = await runMysql(options.mysql, options, 'SELECT id, images FROM equipment ORDER BY id;')
    for (const line of currentRows.split('\n').slice(1)) {
      const [id, images] = line.split('\t')
      const result = results.find(item => item.entry.equipmentId === Number(id))
      if (result) result.oldImages = normalizeOldImages(images)
    }
  }

  if (options.apply) {
    for (const result of results.filter(item => item.repairOnly)) {
      const urls = parseImageField(result.oldImages)
      const allMissing = urls.length > 0 && urls.every(url => {
        const filename = stripQuery(url).replace(/^\/uploads\//, '')
        return !filename || !existsSync(path.resolve(root, mapping.uploadDir, filename))
      })
      if (!allMissing) {
        throw new Error(`Equipment ${result.entry.equipmentId} has an existing image file; refusing --repair-missing.`)
      }
    }
  }

  console.log(options.apply ? 'APPLY PLAN' : 'DRY-RUN PLAN')
  for (const result of results) {
    console.log(`${result.entry.equipmentId}. ${result.entry.name}`)
    if (result.repairOnly) {
      console.log(`   repair: clear missing-image field (${result.oldImages ?? 'NULL'})`)
    } else {
      console.log(`   source: ${result.source}`)
      console.log(`   primary: ${result.primaryUrl}`)
      for (const file of result.files) {
        console.log(`   ${path.relative(root, file.destination)} — ${file.width}x${file.height}, ${(file.bytes / 1024).toFixed(1)} KiB`)
      }
    }
    if (options.apply) console.log(`   old field: ${result.oldImages ?? 'NULL'}`)
  }

  if (!options.apply) {
    console.log('\nDry run complete. Re-run with --apply to write files and database values.')
    return
  }

  await backupOldFiles(mapping, results, true)
  const rollbackPath = path.join(root, mapping.backupDir, 'rollback.json')
  const rollbackSqlPath = path.join(root, mapping.backupDir, 'rollback.sql')
  const previousRollback = existsSync(rollbackPath) ? await loadJson(rollbackPath) : { entries: [] }
  const rollback = buildRollback(mapping, results, previousRollback)

  await writeFile(rollbackPath, `${JSON.stringify(rollback, null, 2)}\n`)
  await writeFile(rollbackSqlPath, buildRollbackSql(rollback))

  for (const result of results) {
    const sql = result.repairOnly
      ? `UPDATE equipment SET images = '[]' WHERE id = ${result.entry.equipmentId};`
      : buildDbSql(result)
    await runMysql(options.mysql, options, sql)
  }

  console.log(`\nApplied ${results.length} item(s).`)
  console.log(`Rollback JSON: ${path.relative(root, rollbackPath)}`)
  console.log(`Rollback SQL:  ${path.relative(root, rollbackSqlPath)}`)
}

main().catch(error => {
  console.error(error.message)
  process.exitCode = 1
})
