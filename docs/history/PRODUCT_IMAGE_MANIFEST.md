# Product Image Manifest

Generated: 2026-12-10. Source folder: `C:/Users/Q/Desktop/Text/product-photos`.

## Processing Rules

- The real read path is `equipment.images` -> `/uploads/**` -> frontend `ResourceImage`; bundled frontend assets are fallback only.
- Each product has a 1:1 1600px database master and a 4:5 component variant. `ResourceImage` serves 480/960/1600 responsive WebP files and selects the 4:5 variant for current list/detail/home containers.
- Images use paper background `#F7F5F0`, contained framing without cover-crop clipping, corrected orientation, neutral white balance, slight desaturation, sRGB, and metadata stripped except normal orientation.
- The user confirmed processing all remaining products on 2026-12-10. Business fields were not changed: Manfrotto remains `190XDB` and SanDisk remains `Extreme Pro`; their accepted photo/model differences are recorded below.

## Applied Replacements

| Photo source | ID / product | Primary WebP | Aspect ratios / sizes | alt | Status |
|---|---|---|---|---|---|
| `sony_a7m4.jpg` | 1 / Sony A7M4 | `uploads/equipment--1--sony-a7m4-1600.webp` | 1:1 + 4:5; 1600/960/480 | `Sony A7M4 · 相机机身` | Replaced; 800x800 source accepted |
| `canon_r6_mark_ii.jpg` | 2 / Canon R6 Mark II | `uploads/equipment--2--canon-r6-mark-ii-1600.webp` | 1:1 + 4:5; 1600/960/480 | `Canon R6 Mark II · 相机机身` | Replaced |
| `sony_24-70_gm_ii.jpg` | 3 / Sony 24-70mm f2.8 GM II | `uploads/equipment--3--sony-fe-24-70mm-f2-8-gm-ii-1600.webp` | 1:1 + 4:5; 1600/960/480 | `Sony 24-70mm f2.8 GM II · 镜头` | Replaced |
| `canon_rf_50_1.2l.jpg` | 4 / Canon RF 50mm f1.2L | `uploads/equipment--4--canon-rf-50mm-f1-2l-1600.webp` | 1:1 + 4:5; 1600/960/480 | `Canon RF 50mm f1.2L · 镜头` | Replaced |
| `godox_v1.jpg` | 5 / Godox V1 闪光灯 | `uploads/equipment--5--godox-v1-1600.webp` | 1:1 + 4:5; 1600/960/480 | `Godox V1 闪光灯 · 灯光` | Replaced; 1024x768 source accepted |
| `manfrotto_tripod.jpg` | 6 / 曼富图三脚架 | `uploads/equipment--6--manfrotto-190xpro4-1600.webp` | 1:1 + 4:5; 1600/960/480 | `曼富图三脚架 · 三脚架` | Replaced; accepted 190-series/190XPRO4 evidence |
| `dji_mavic_3.jpg` | 7 / DJI Mavic 3 | `uploads/equipment--7--dji-mavic-3-1600.webp` | 1:1 + 4:5; 1600/960/480 | `DJI Mavic 3 · 无人机` | Replaced |
| `sandisk_128gb_sd.jpg` | 8 / SD卡 128G | `uploads/equipment--8--sandisk-extreme-plus-128gb-1600.webp` | 1:1 + 4:5; 1600/960/480 | `SD卡 128G · 配件` | Replaced; accepted Extreme PLUS/Extreme Pro difference |

The complete CSV inventory remains at [frontend/visual-audit/product-photos/product-image-mapping.csv](frontend/visual-audit/product-photos/product-image-mapping.csv).

## Historical A7M4 Note

Before the confirmed replacement, product 1 pointed to `/uploads/7be1a9b00b38411bae9d5e1526463bfd.png`, and all four historical A7M4 upload URLs returned 404. The original pointer is preserved in rollback.json. It was temporarily cleared to `[]` before the user-approved replacement.

## Extras and Duplicates

- `_alt/a7m4_with_lens.jpg`: same body but shown with a kit lens; not used as the single-body image.
- `_alt/manfrotto_190xpro4.jpg`: byte-identical duplicate of `manfrotto_tripod.jpg` (SHA-256 `87582af43cb4ee2cb70f06cc7794d7f179d0387ff2418988482f805a18f416b1`).
- `_alt/manfrotto_290.jpg`: different Manfrotto 290 model; unmatched and unused.
- `_alt/sandisk_extreme_angled.jpg`: different Extreme 180MB/s variant; unmatched and unused.

## Rollback

Backup/rollback directory: `backend/uploads/_backup/product-photos-20261210/`. The rollback JSON contains all 8 original states:

- ID 1 restores the original (broken) `/uploads/7be1a9b00b38411bae9d5e1526463bfd.png` pointer.
- IDs 2-8 restore their previous `NULL` image fields.
- New `equipment_image` rows for IDs 2-8 are deleted during rollback.

One-click database/image restore:

```powershell
$env:DB_PASSWORD='<local-db-password>'
node scripts/sync-product-photos.mjs --rollback backend/uploads/_backup/product-photos-20261210/rollback.json --apply
```

SQL-only restore:

```powershell
$env:MYSQL_PWD='<local-db-password>'
& 'D:\JAVA\app\mysql-9.6.0-winx64\bin\mysql.exe' --default-character-set=utf8mb4 -h localhost -P 3306 -u root -D photography_rental --execute "SOURCE C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental/backend/uploads/_backup/product-photos-20261210/rollback.sql"
```

## Verification

- API list/detail: all 8 products return valid JSON image arrays and HTTP 200.
- Static files: all 48 generated equipment WebP variants return HTTP 200 and `image/webp`.
- Pixel/size checks: all 48 files have the expected 1:1 or 4:5 dimensions and are below 300KB.
- Browser audit: 23 screenshots across 1440/1024/768/390; 0 broken images, 0 image/static 404s, 0 horizontal scroll.
- Frontend tests: 8 passed, 0 failed.
- Frontend production build: passed.
- Backend tests: 113 passed, 0 failed, 27 skipped.

Audit JSON and screenshots: [frontend/visual-audit/product-photos/visual-audit-results.json](frontend/visual-audit/product-photos/visual-audit-results.json).

## Reuse

Dry run:

```powershell
node scripts/sync-product-photos.mjs --ids 1,2,3,4,5,6,7,8
```

Apply:

```powershell
$env:DB_PASSWORD='<local-db-password>'
node scripts/sync-product-photos.mjs --ids 1,2,3,4,5,6,7,8 --apply
```

The script is idempotent: existing primary URLs receive a fresh cache version, and duplicate `equipment_image` rows are not inserted.
