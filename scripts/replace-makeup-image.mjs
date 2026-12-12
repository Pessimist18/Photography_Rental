#!/usr/bin/env node

import fs from 'node:fs'
import path from 'node:path'
import { createRequire } from 'node:module'

const root = path.resolve(import.meta.dirname, '..')
const require = createRequire(import.meta.url)
const sharp = require(path.join(root, 'frontend/node_modules/sharp'))

const args = process.argv.slice(2)
const apply = args.includes('--apply')
const sourceIndex = args.indexOf('--source')
const heroSourceIndex = args.indexOf('--hero-source')

// 素材路径不设任何默认值：只能由 --source / --hero-source 或对应环境变量明确指定。
function resolveSourcePath(flagIndex, dirEnv, fileName) {
  if (flagIndex >= 0) {
    const value = args[flagIndex + 1]
    if (!value) throw new Error(`参数 ${args[flagIndex]} 缺少文件路径。`)
    return path.resolve(value)
  }
  if (process.env[dirEnv]) {
    return path.join(path.resolve(process.env[dirEnv]), fileName)
  }
  return ''
}

const sources = {
  makeup: {
    label: 'mono_makeup_01.jpg',
    path: resolveSourcePath(sourceIndex, 'MAKEUP_SOURCE_DIR', 'mono_makeup_01.jpg'),
    hint: '--source <文件> 或 MAKEUP_SOURCE_DIR=<目录>',
    expected: { width: 3072, height: 3840 }
  },
  hero: {
    label: 'hero_bg_winter_01.jpg',
    path: resolveSourcePath(heroSourceIndex, 'HERO_SOURCE_DIR', 'hero_bg_winter_01.jpg'),
    hint: '--hero-source <文件> 或 HERO_SOURCE_DIR=<目录>',
    expected: { width: 3840, height: 2160 }
  }
}

const version = '20261210-220000'
const backupDir = path.join(root, 'backend/uploads/_backup/makeup-image-20261210')

const replacements = [
  {
    slot: 'home-hero',
    source: 'hero',
    baseName: 'home--hero--01',
    directory: path.join(root, 'frontend/src/assets/images/home'),
    ratio: { width: 16, height: 9 },
    crop: { left: 0, top: 0, width: 3840, height: 2160 },
    sizes: [480, 960, 1600],
    baseSize: { width: 2400, height: 1350 },
    maxBytes: 400000,
    processing: 'colour'
  },
  {
    slot: 'og-home',
    source: 'hero',
    baseName: 'og--home--01',
    directory: path.join(root, 'frontend/public'),
    ratio: { width: 1200, height: 630 },
    crop: { left: 0, top: 144, width: 3840, height: 2016 },
    sizes: [],
    baseSize: { width: 1200, height: 630 },
    maxBytes: 400000,
    processing: 'colour'
  },
  {
    slot: 'home-work-beauty',
    source: 'makeup',
    baseName: 'home--work--04',
    directory: path.join(root, 'frontend/src/assets/images/home'),
    ratio: { width: 4, height: 5 },
    crop: { left: 0, top: 0, width: 3072, height: 3840 },
    sizes: [480, 960],
    baseSize: { width: 1200, height: 1500 },
    extraSize: { width: 1600, height: 2000 },
    processing: 'mono'
  },
  {
    slot: 'home-service-makeup',
    source: 'makeup',
    baseName: 'home--service--makeup',
    directory: path.join(root, 'frontend/src/assets/images/home'),
    ratio: { width: 4, height: 5 },
    crop: { left: 0, top: 0, width: 3072, height: 3840 },
    sizes: [480, 960],
    baseSize: { width: 1200, height: 1500 },
    extraSize: { width: 1600, height: 2000 },
    processing: 'mono'
  },
  {
    slot: 'personnel-default-makeup',
    source: 'makeup',
    baseName: 'personnel--default--makeup',
    directory: path.join(root, 'frontend/src/assets/images/personnel'),
    ratio: { width: 3, height: 4 },
    crop: { left: 96, top: 0, width: 2880, height: 3840 },
    sizes: [480, 960],
    baseSize: { width: 1200, height: 1600 },
    extraSize: { width: 1600, height: 2133 },
    processing: 'mono'
  },
  {
    slot: 'personnel-default-makeup-work',
    source: 'makeup',
    baseName: 'personnel--default--makeup-work',
    directory: path.join(root, 'frontend/src/assets/images/personnel'),
    ratio: { width: 4, height: 5 },
    crop: { left: 0, top: 0, width: 3072, height: 3840 },
    sizes: [480, 960],
    baseSize: { width: 1200, height: 1500 },
    extraSize: { width: 1600, height: 2000 },
    processing: 'mono'
  },
  {
    slot: 'personnel-default-makeup-avatar',
    source: 'makeup',
    baseName: 'personnel--default--makeup-avatar',
    directory: path.join(root, 'frontend/src/assets/images/personnel'),
    ratio: { width: 1, height: 1 },
    crop: { left: 0, top: 0, width: 3072, height: 3072 },
    sizes: [480, 960, 1600],
    baseSize: { width: 960, height: 960 },
    processing: 'mono'
  }
]

const sourceProblems = Object.entries(sources).flatMap(([, item]) => {
  if (!item.path) return [`${item.label}: 未提供路径（使用 ${item.hint}）`]
  if (!fs.existsSync(item.path)) return [`${item.label}: 文件不存在: ${item.path}`]
  if (!fs.statSync(item.path).isFile()) return [`${item.label}: 不是文件: ${item.path}`]
  return []
})

if (sourceProblems.length) {
  console.error(`源图不可用:\n${sourceProblems.join('\n')}`)
  console.error('未指定素材路径时不会自动搜索其他目录，也不会创建目录。')
  process.exitCode = 1
} else {
  await main()
}

async function main() {
  for (const [key, item] of Object.entries(sources)) {
    const metadata = await sharp(item.path).rotate().metadata()
    if (metadata.width !== item.expected.width || metadata.height !== item.expected.height) {
      throw new Error(
        `${item.label} 应为 ${item.expected.width}x${item.expected.height}，实际 ${metadata.width}x${metadata.height}`
      )
    }
    sources[key].metadata = { width: metadata.width, height: metadata.height }
  }

  const plans = []
  for (const item of replacements) {
    for (const size of exportSizes(item)) {
      const fileName = size === item.baseSize
        ? `${item.baseName}.webp`
        : `${item.baseName}-${size.width}.webp`
      const relativePath = path.relative(root, path.join(item.directory, fileName)).replace(/\\/g, '/')
      const oldFile = fs.existsSync(path.join(item.directory, fileName)) ? relativePath : null
      plans.push({
        slot: item.slot,
        ratio: `${item.ratio.width}:${item.ratio.height}`,
        oldFile,
        newFile: relativePath,
        width: size.width,
        height: size.height
      })
    }
  }

  printPlan(plans, sources, backupDir)
  if (!apply) {
    console.log('\nDRY-RUN：未写入文件。加 --apply 执行。')
    return
  }

  fs.mkdirSync(backupDir, { recursive: true })
  const oldFiles = plans.map(item => item.oldFile).filter(Boolean)
  for (const relativePath of oldFiles) {
    const source = path.resolve(root, relativePath)
    const target = path.join(backupDir, relativePath)
    fs.mkdirSync(path.dirname(target), { recursive: true })
    fs.copyFileSync(source, target)
  }

  const outputs = []
  for (const item of replacements) {
    for (const size of exportSizes(item)) {
      const fileName = size === item.baseSize
        ? `${item.baseName}.webp`
        : `${item.baseName}-${size.width}.webp`
      const output = path.join(item.directory, fileName)
      await renderImage(sources[item.source].path, output, item, size)
      outputs.push({
        slot: item.slot,
        ratio: `${item.ratio.width}:${item.ratio.height}`,
        file: path.relative(root, output).replace(/\\/g, '/'),
        width: size.width,
        height: size.height,
        bytes: fs.statSync(output).size
      })
    }
  }

  writeRollback(plans, sources, backupDir)
  console.log('\n已应用替换：')
  for (const output of outputs) {
    console.log(`${output.width}x${output.height}  ${output.bytes} B  ${output.file}`)
  }
}

async function renderImage(source, output, item, size) {
  let pipeline = sharp(source)
    .rotate()

  if (item.processing === 'mono') {
    pipeline = pipeline.grayscale().linear(1.08, 8)
  } else {
    pipeline = pipeline.linear(1.02, 2)
  }

  pipeline = pipeline
    .toColourspace('srgb')
    .extract(item.crop)
    .resize(size.width, size.height, { fit: 'fill' })
    .webp({ quality: 84, effort: 6, smartSubsample: true })

  await pipeline.toFile(output)
  const bytes = fs.statSync(output).size
  if (bytes > (item.maxBytes || 300000)) {
    throw new Error(`导出超过 ${item.maxBytes || 300000} bytes: ${output} (${bytes} bytes)`)
  }
}

function writeRollback(plans, sourceMap, backupDirectory) {
  const metadata = {
    createdAt: new Date().toISOString(),
    sources: Object.fromEntries(Object.entries(sourceMap).map(([key, item]) => [
      key,
      { label: item.label, path: item.path.replace(/\\/g, '/') }
    ])),
    version,
    databaseFieldsTouched: [],
    backupDir: path.relative(root, backupDirectory).replace(/\\/g, '/')
  }
  fs.writeFileSync(
    path.join(backupDirectory, 'rollback.json'),
    `${JSON.stringify({ ...metadata, plans }, null, 2)}\n`
  )
  fs.writeFileSync(
    path.join(backupDirectory, 'rollback.sql'),
    `-- Makeup and hero image replacement ${version}\n-- This change did not update database image fields.\n-- Restore assets by copying files from ${path.relative(root, backupDirectory).replace(/\\/g, '/')} to frontend/src/assets/images/ and frontend/public/.\n`
  )
}

function printPlan(plans, sourceMap, backupDirectory) {
  console.log('源图:')
  for (const [key, item] of Object.entries(sourceMap)) {
    console.log(`  ${key}: ${item.path}`)
  }
  console.log(`备份目录: ${path.relative(root, backupDirectory).replace(/\\/g, '/')}`)
  console.log('')
  for (const item of plans) {
    console.log(`${item.slot}  ${item.ratio}  ${item.width}x${item.height}  ${item.oldFile || '(new)'} -> ${item.newFile}`)
  }
}

function exportSizes(item) {
  const sizes = [
    item.baseSize,
    item.extraSize,
    ...item.sizes.map(size => ({
      width: size,
      height: Math.round(size * item.ratio.height / item.ratio.width)
    }))
  ].filter(Boolean)

  return sizes.filter((size, index, list) => (
    list.findIndex(candidate => candidate.width === size.width && candidate.height === size.height) === index
  ))
}
