#!/usr/bin/env node

import { mkdir, readdir, writeFile } from 'node:fs/promises'
import { existsSync } from 'node:fs'
import path from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const rootResolved = path.resolve(root)
const sourceDir = path.join(root, 'uploads')
const outputDir = path.join(sourceDir, 'white')
const validationPath = path.join(root, 'frontend', 'visual-audit', 'phase-6-4-e', 'image-resource-validation.json')

const args = process.argv.slice(2)
const apply = args.includes('--apply')

if (args.includes('--help') || args.includes('-h')) {
  console.log(`Usage:
  node scripts/normalize-equipment-white-backgrounds.mjs [--apply]

默认 DRY-RUN：只列出将被归一化的派生文件与目标路径，不写入任何文件。
  --apply   实际写入 uploads/white/*.webp 与校验 JSON（会覆盖已提交的 48 张白底图）。
  --help    显示本帮助。`)
  process.exit(0)
}

const unknownArgs = args.filter(arg => arg !== '--apply')
if (unknownArgs.length) {
  console.error(`未知参数: ${unknownArgs.join(' ')}`)
  console.error('未执行任何写入。使用 --help 查看用法。')
  process.exit(1)
}

function assertInsideRoot(target, label) {
  const resolved = path.resolve(target)
  if (resolved !== rootResolved && !resolved.startsWith(`${rootResolved}${path.sep}`)) {
    throw new Error(`${label} 越界（不在仓库内）: ${resolved}`)
  }
  return resolved
}

// 所有写操作必须经过此门控：未提供 --apply 时拒绝任何写入。
function requireApply(action) {
  if (!apply) {
    throw new Error(`内部错误：未提供 --apply 却尝试 ${action}。已中止，未写入任何文件。`)
  }
}

async function loadSharp() {
  const candidate = path.join(root, 'frontend', 'node_modules', 'sharp', 'dist', 'index.mjs')
  if (!existsSync(candidate)) throw new Error('Sharp was not found in frontend/node_modules.')
  const module = await import(pathToFileURL(candidate).href)
  return module.default || module
}

function isBackgroundLike(pixel) {
  const [red = 0, green = 0, blue = 0] = pixel
  const minimum = Math.min(red, green, blue)
  const maximum = Math.max(red, green, blue)
  const chroma = maximum - minimum
  return minimum >= 218 && maximum <= 249 && chroma <= 24
}

function isBackgroundBridge(pixel) {
  const [red = 0, green = 0, blue = 0] = pixel
  const minimum = Math.min(red, green, blue)
  const maximum = Math.max(red, green, blue)
  const chroma = maximum - minimum
  return minimum >= 210 && maximum <= 252 && chroma <= 18
}
function isTransitionLike(pixel) {
  const [red = 0, green = 0, blue = 0] = pixel
  const minimum = Math.min(red, green, blue)
  const maximum = Math.max(red, green, blue)
  const chroma = maximum - minimum
  return minimum >= 188 && maximum <= 252 && chroma <= 34
}

function colorDistance(left, right) {
  const red = left[0] - right[0]
  const green = left[1] - right[1]
  const blue = left[2] - right[2]
  return Math.sqrt(red * red + green * green + blue * blue)
}

function markEdgeConnectedBackground(data, width, height, channels) {
  const mask = new Uint8Array(width * height)
  const queue = new Int32Array(width * height)
  let head = 0
  let tail = 0
  const pixelAt = index => {
    const offset = index * channels
    return [data[offset], data[offset + 1], data[offset + 2]]
  }

  const trySeed = index => {
    if (!mask[index] && isBackgroundLike(pixelAt(index))) {
      mask[index] = 1
      queue[tail++] = index
    }
  }

  for (let x = 0; x < width; x += 1) {
    trySeed(x)
    trySeed((height - 1) * width + x)
  }
  for (let y = 0; y < height; y += 1) {
    trySeed(y * width)
    trySeed(y * width + width - 1)
  }

  while (head < tail) {
    const index = queue[head++]
    const x = index % width
    const y = Math.floor(index / width)
    const current = pixelAt(index)
    const neighbours = []
    if (x > 0) neighbours.push(index - 1)
    if (x < width - 1) neighbours.push(index + 1)
    if (y > 0) neighbours.push(index - width)
    if (y < height - 1) neighbours.push(index + width)

    for (const neighbour of neighbours) {
      if (mask[neighbour]) continue
      const colour = pixelAt(neighbour)
      if ((isBackgroundLike(colour) || isBackgroundBridge(colour)) && colorDistance(current, colour) <= 32) {
        mask[neighbour] = 1
        queue[tail++] = neighbour
      }
    }
  }

  return mask
}

function includeTransitionRing(mask, data, width, height, channels) {
  const merged = mask.slice()
  const additions = []
  for (let index = 0; index < mask.length; index += 1) {
    if (!mask[index]) continue
    const x = index % width
    const y = Math.floor(index / width)
    const neighbours = []
    if (x > 0) neighbours.push(index - 1)
    if (x < width - 1) neighbours.push(index + 1)
    if (y > 0) neighbours.push(index - width)
    if (y < height - 1) neighbours.push(index + width)
    for (const neighbour of neighbours) {
      if (merged[neighbour]) continue
      const offset = neighbour * channels
      const pixel = [data[offset], data[offset + 1], data[offset + 2]]
      if (isTransitionLike(pixel)) additions.push(neighbour)
    }
  }

  for (const index of additions) merged[index] = 1
  return merged
}

function whiteizeBackground(data, mask, width, height, channels) {
  for (let index = 0; index < mask.length; index += 1) {
    if (!mask[index]) continue
    const x = index % width
    const y = Math.floor(index / width)
    const isBorder = x === 0 || y === 0 || x === width - 1 || y === height - 1
    const offset = index * channels
    const red = data[offset]
    const green = data[offset + 1]
    const blue = data[offset + 2]
    const minimum = Math.min(red, green, blue)
    const maximum = Math.max(red, green, blue)
    const chroma = maximum - minimum

    // Exact background gets pure white. The first two pixel ring is blended by
    // its distance from the known paper background, so product tint is kept.
    const distanceToPaper = colorDistance([red, green, blue], [247, 246, 242])
    const distanceToWarmGrey = colorDistance([red, green, blue], [238, 236, 225])
    if (
      !isBorder &&
      distanceToPaper > 10 &&
      distanceToWarmGrey > 10 &&
      chroma <= 24 &&
      minimum >= 218 &&
      maximum <= 252
    ) {
    const distance = distanceToPaper
      const productWeight = Math.max(0, Math.min(1, (distance - 12) / 20))
      data[offset] = Math.round(red + (255 - red) * (1 - productWeight))
      data[offset + 1] = Math.round(green + (255 - green) * (1 - productWeight))
      data[offset + 2] = Math.round(blue + (255 - blue) * (1 - productWeight))
    } else {
      data[offset] = 255
      data[offset + 1] = 255
      data[offset + 2] = 255
    }
    data[offset + 3] = 255
  }
}

function inspect(data, width, height, channels, mask = null) {
  const pixelAt = (x, y) => {
    const offset = (y * width + x) * channels
    return [data[offset], data[offset + 1], data[offset + 2]]
  }
  const corners = [
    pixelAt(0, 0),
    pixelAt(width - 1, 0),
    pixelAt(0, height - 1),
    pixelAt(width - 1, height - 1)
  ]
  let nonWhiteEdges = 0
  let nonWhiteBackgroundEdges = 0
  let edgePixels = 0
  const check = pixel => {
    edgePixels += 1
    if (pixel[0] !== 255 || pixel[1] !== 255 || pixel[2] !== 255) nonWhiteEdges += 1
  }
  for (let x = 0; x < width; x += 1) {
    check(pixelAt(x, 0))
    check(pixelAt(x, height - 1))
  }
  for (let y = 0; y < height; y += 1) {
    for (const x of [0, width - 1]) {
      const index = y * width + x
      const pixel = pixelAt(x, y)
      check(pixel)
      if (mask && mask[index] && pixel.some(channel => channel !== 255)) {
        nonWhiteBackgroundEdges += 1
      }
    }
  }
  return {
    corners,
    allCornersWhite: corners.every(pixel => pixel.every(channel => channel === 255)),
    edgePixels,
    nonWhiteEdges,
    nonWhiteBackgroundEdges,
    allBackgroundEdgesWhite: nonWhiteBackgroundEdges === 0
  }
}

async function main() {
  const sources = (await readdir(sourceDir, { withFileTypes: true }))
    .filter(entry => entry.isFile() && /^equipment--\d+--.*-(?:480|960|1600)(?:-portrait)?\.webp$/.test(entry.name))
    .map(entry => entry.name)
    .sort()

  if (sources.length !== 48) {
    throw new Error(`Expected 48 source variants, found ${sources.length}.`)
  }

  const relativeOutput = path.relative(root, outputDir).replace(/\\/g, '/')
  const relativeValidation = path.relative(root, validationPath).replace(/\\/g, '/')
  const destinations = sources.map(name => path.join(outputDir, name))

  if (!apply) {
    const existing = destinations.filter(destination => existsSync(destination)).length
    console.log('DRY-RUN：未写入任何文件。加 --apply 执行。')
    console.log(`源目录: ${path.relative(root, sourceDir).replace(/\\/g, '/')}（${sources.length} 个源变体）`)
    console.log(`目标目录: ${relativeOutput}（${existing}/${destinations.length} 个目标已存在，将被覆盖）`)
    console.log(`校验文件: ${relativeValidation}（--apply 时写入）`)
    console.log('注意：uploads/white/ 下的 48 张白底图已随 G7 提交并被 Git 跟踪，--apply 会修改这些受跟踪文件。')
    console.log('')
    for (const destination of destinations) {
      const status = existsSync(destination) ? '覆盖已有' : '新增'
      const tracked = existsSync(destination) ? '（Git 跟踪文件）' : ''
      console.log(`${status}${tracked}  ${path.relative(root, destination).replace(/\\/g, '/')}`)
    }
    return
  }

  assertInsideRoot(outputDir, '输出目录')
  assertInsideRoot(validationPath, '校验文件')
  if (path.resolve(path.dirname(validationPath)) !== rootResolved
    && !path.resolve(path.dirname(validationPath)).startsWith(`${rootResolved}${path.sep}`)) {
    throw new Error(`校验文件目录越界: ${path.resolve(path.dirname(validationPath))}`)
  }

  const sharp = await loadSharp()
  requireApply('创建输出目录')
  await mkdir(outputDir, { recursive: true })
  requireApply('创建校验文件目录')
  await mkdir(path.dirname(validationPath), { recursive: true })

  const results = []
  for (const name of sources) {
    const source = path.join(sourceDir, name)
    const destination = path.join(outputDir, name)
    assertInsideRoot(destination, '派生文件')
    const { data, info } = await sharp(source)
      .toColorspace('srgb')
      .ensureAlpha()
      .raw()
      .toBuffer({ resolveWithObject: true })

    const mask = markEdgeConnectedBackground(data, info.width, info.height, info.channels)
    let expanded = includeTransitionRing(mask, data, info.width, info.height, info.channels)
    expanded = includeTransitionRing(expanded, data, info.width, info.height, info.channels)
    const before = Buffer.from(data)
    whiteizeBackground(data, expanded, info.width, info.height, info.channels)

    requireApply(`写入派生文件 ${name}`)
    await sharp(data, {
      raw: {
        width: info.width,
        height: info.height,
        channels: info.channels
      }
    })
      .removeAlpha()
      .toColorspace('srgb')
      .withMetadata({
        icc: 'srgb',
        exif: { IFD0: { Orientation: '1' } }
      })
      .webp({ lossless: true, effort: 6 })
      .toFile(destination)

    const changedPixels = expanded.reduce((count, value) => count + value, 0)
    results.push({
      source: path.relative(root, source).replace(/\\/g, '/'),
      derivative: path.relative(root, destination).replace(/\\/g, '/'),
      width: info.width,
      height: info.height,
      changedPixels,
      changedRatio: Number((changedPixels / (info.width * info.height)).toFixed(4)),
      beforeBackgroundEdgesNonWhite: inspect(
        before,
        info.width,
        info.height,
        info.channels,
        expanded
      ).nonWhiteBackgroundEdges,
      after: inspect(data, info.width, info.height, info.channels, expanded)
    })
    console.log(`${name}: ${changedPixels.toLocaleString()} background pixels normalized`)
  }

  const failed = results.filter(result => !result.after.allCornersWhite || !result.after.allBackgroundEdgesWhite)
  if (failed.length) throw new Error(`${failed.length} derivatives still have non-white background edges.`)
  requireApply('写入校验文件')
  await writeFile(validationPath, `${JSON.stringify({
    generatedAt: new Date().toISOString(),
    sourceCount: sources.length,
    derivativeCount: results.length,
    allBackgroundEdgesWhite: true,
    results
  }, null, 2)}\n`)
  console.log(`Validated ${results.length} white derivatives: ${relativeValidation}`)
}

main().catch(error => {
  console.error(error.message)
  process.exitCode = 1
})
