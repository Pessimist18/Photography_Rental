# Phase D0.1 审计报告（快照与发布文件集合差异核对）

## 1. 审计信息

- 审计时间：2026-12-11（Phase D0 完成后）
- 审计模式：只读。本阶段唯一新增文件为本报告；未修改任何现有文件；未执行任何 Git 写操作。
- 结论：**PASS WITH CONDITIONS**（差异完全解释、无发布遗漏；唯一条件见第 7 节）

## 2. 四个清单的实际规模（实测）

| 清单 | 口径 | 文件数 |
|---|---|---:|
| 快照 | 排除 .git/node_modules/target/dist/test-results/.idea/.vscode，包含被 gitignore 的业务文件 | 409 |
| 原始工作区（发布口径） | tracked 未删除 + untracked 非 ignored（即 G1-G8 将提交的集合） | 332 |
| 原始工作区（快照同口径） | 与快照相同的排除规则（含 ignored 业务文件） | 410 |
| 清洗版工作区（排除 .git） | - | 332 |

## 3. 集合差异结果

| 比较 | 结果 |
|---|---|
| 快照有、当前发布口径没有 | **78 个**，全部为 `uploads/*.webp`（逐个明细见第 6 节） |
| 发布口径有、快照没有 | **1 个**：`GITHUB_PHASE_D0_MIGRATION_REPORT.md`（快照之后才创建，符合时序） |
| 原始 vs 清洗版路径集合 | **0 差异**（完全镜像） |

## 4. 数字恒等式（解释 409 / 331 / 78 / 79）

快照时点（Phase D0-A 执行时刻）的发布口径集合是 **331** 个文件
（86 个 tracked 未删除 + 245 个 untracked，其中已包含 Phase C 审计报告）。
此后 D0 报告创建，发布口径变为 332。

正确恒等式：

```text
409（快照） = 331（快照时点发布集） + 78（uploads/ 顶层 WebP，被 gitignore 但属业务资产）
410（当前快照同口径） = 409 + 1（D0 报告，快照后创建）
332（当前发布集） = 331 + 1（D0 报告）
```

**79 与 78 的差异原因**：D0 报告第 2 节写"79 个 = 78 WebP + 1 个本地杂项"，
这是当时用过期基数（330）计算产生的笔误（330 + 78 = 408，与 409 差 1，
于是错误地补了一个"本地杂项"）。实际基数是 331（Phase C 报告当时已存在），
409 = 331 + 78，**不存在第 79 个纳入文件**。
被误当作"第 79 个"的 `.idea/.gitignore` 属于 IDE 本地配置，
被快照排除规则（`.idea`）正确排除，从未进入快照，本审计已实测确认。

## 5. "本地杂项"核实结果

| 项 | 结果 |
|---|---|
| `.idea/.gitignore` 存在于原始工作区 | 是 |
| 被 git 忽略 | 是（.gitignore 的 `.idea/` 规则） |
| 存在于快照 | **否**（被排除规则正确排除） |
| 属于业务运行时资源 | 否（IDE 配置） |
| 应否进入 GitHub | 否 |

## 6. 快照独有 78 个文件逐个明细

78 个文件全部位于 `uploads/` 顶层，全部被 `.gitignore` 的 `uploads/*` 规则忽略，
全部属于业务运行时资源（器材/人员演示图片，可能被本地数据库 `equipment.images`、
`photographer.avatar`、`makeup_artist.avatar` 等 URL 引用）。
按 Phase B 决策（R-2 待定项）它们保留在本地与快照、不进入 GitHub 发布集。

| 相对路径 | 大小(B) | SHA-256 | gitignore 忽略 | 业务运行时资源 |
|---|---:|---|---|---|

## 7. 发布遗漏检查

| 检查 | 结果 |
|---|---|
| 快照时点全部 409 个文件在原始工作区仍存在且 SHA-256 一致 | 是（checked=409，missing=0，hashDiff=0） |
| 当前发布集 332 个文件在清洗版仓库完整存在 | 是（路径与集合 0 差异） |
| G1-G8 应提交文件（332 个）无遗漏 | 是 |
| 应排除文件（78 WebP、.idea 等）无意外混入发布集 | 是 |

**没有任何应当进入 GitHub 的文件被意外遗漏。**

## 8. 结论：PASS WITH CONDITIONS

差异完全解释、无发布遗漏。唯一条件：

1. 下次获得文件写授权时，将 `GITHUB_PHASE_D0_MIGRATION_REPORT.md` 第 2 节中
   "纳入的 gitignore 覆盖但属业务资产的文件（79 个）"更正为
   "（78 个，均为 uploads/ 顶层 WebP）"，并注明以本报告为更正依据；
   或在后续报告中直接引用本报告作为更正记录。该笔误不影响快照、迁移与发布集的任何实际内容。

## 9. 终态核对

- 原始工作仓库：未修改（HEAD 5a82eee，51 M + 1 D + 246 ??，0 暂存）。
- 清洗版仓库：未修改（HEAD d2b9844，7 提交，0 暂存，0 remote）。
- 快照：409 文件，未修改。
- 0 提交 / 0 推送 / 数据库未触碰。

**本审计到此停止，等待人工验收。**
| uploads/equipment--1--sony-a7m4-1600.webp | 60394 | 311E582FF123BD7BFDBD153A70D49124A0BB7557E33FABC48BDD7CDDBD8F1ED2 | 是 | 是 |
| uploads/equipment--1--sony-a7m4-480.webp | 14760 | 9EEED34626CFE258139E0D57F660A70B9BFC86F213DF365737B138C8726B4D0C | 是 | 是 |
| uploads/equipment--1--sony-a7m4-960.webp | 33750 | 152C8E33A243400A5B30ECC31902FE80091B444F0EF9850DFD8BA883236BDA98 | 是 | 是 |
| uploads/equipment--1--sony-a7m4-portrait-1600.webp | 61540 | 240EBD98900E0248B77E183765128E49C6479D92137FFE115528ACDB261CE729 | 是 | 是 |
| uploads/equipment--1--sony-a7m4-portrait-480.webp | 14820 | D66C8C1AE4AEA2CE2379D13BD3336270F1E25ECC152EAA17CEFA8249DAB71CDC | 是 | 是 |
| uploads/equipment--1--sony-a7m4-portrait-960.webp | 34136 | 88FDD933F71097E2A0D1CEA08C2CFFED756D41268463A6A9D6A9EB2DB14060D8 | 是 | 是 |
| uploads/equipment--2--canon-r6-mark-ii-1600.webp | 62350 | 4A271C74E8AAF17CD11D947C050A67DEA133C570A76B79285433148167834B85 | 是 | 是 |
| uploads/equipment--2--canon-r6-mark-ii-480.webp | 8140 | 5A69DCC6B492F10ED54F1C330EFB7150BB338038E1B932279EBBBC735149384B | 是 | 是 |
| uploads/equipment--2--canon-r6-mark-ii-960.webp | 28188 | 257F3A4DD6A92345E0CCD6583D4EB3FE14F1768FB9598736C3E80766EC887788 | 是 | 是 |
| uploads/equipment--2--canon-r6-mark-ii-portrait-1600.webp | 62256 | 3780679A12B1242A847D9DE777A1E2D3C2952446BFA87C8DF5251DDE9DEDC6B9 | 是 | 是 |
| uploads/equipment--2--canon-r6-mark-ii-portrait-480.webp | 8444 | A9514056D4A3FA394DFE92A61C8CB8DD309513C01A2FF39E6C3FEC20C948BD58 | 是 | 是 |
| uploads/equipment--2--canon-r6-mark-ii-portrait-960.webp | 28674 | 32A76729CCE212B66DB5298136F6182514D07BC69523D28AEC6E3494F7B8E191 | 是 | 是 |
| uploads/equipment--3--sony-fe-24-70mm-f2-8-gm-ii-1600.webp | 132844 | B8D56005F1CCBE9784C491D21677A2C8787B78B31CF39B26D7BA0A3D7FC69908 | 是 | 是 |
| uploads/equipment--3--sony-fe-24-70mm-f2-8-gm-ii-480.webp | 19848 | 6FACD8F1FCBF98D0C1E68B1227AA3864AC2318990990579D0D6E0A58D0A5725B | 是 | 是 |
| uploads/equipment--3--sony-fe-24-70mm-f2-8-gm-ii-960.webp | 71868 | B11A80CD6A4E7EDC2DEE444B3222119D69E460F3EDA8C1C3022531CFC6C5C215 | 是 | 是 |
| uploads/equipment--3--sony-fe-24-70mm-f2-8-gm-ii-portrait-1600.webp | 134590 | 1B63B376F26E3951256D0C0D3AEAC1E55871DC4A9BD4F613AC8FA5A12317E450 | 是 | 是 |
| uploads/equipment--3--sony-fe-24-70mm-f2-8-gm-ii-portrait-480.webp | 19786 | DBC67B7A80B65006B81D48F1BBAE5C2E095262AC35D9728FC6F88D85C4117DEE | 是 | 是 |
| uploads/equipment--3--sony-fe-24-70mm-f2-8-gm-ii-portrait-960.webp | 69894 | A3307CCB00BB9D3A0509CD53B26B9AE35379F076293F8030838DB3B337609306 | 是 | 是 |
| uploads/equipment--4--canon-rf-50mm-f1-2l-1600.webp | 225586 | 904BD328E57BB02F55623F086CC17AEB588EDC6071068226A50007038BEB6B18 | 是 | 是 |
| uploads/equipment--4--canon-rf-50mm-f1-2l-480.webp | 24232 | 7D55822C0311E4C32EE18AA8FBFD9C3F88A811BBCF2644229C3CD31A545A77BF | 是 | 是 |
| uploads/equipment--4--canon-rf-50mm-f1-2l-960.webp | 103206 | 9F52EE334B9F4A99F780DA37051B8DA34E4CB2E68CF7CD5C1C406467A6F78BE1 | 是 | 是 |
| uploads/equipment--4--canon-rf-50mm-f1-2l-portrait-1600.webp | 221764 | C723B4B89F41EE6F32A9C1191149E4A11F443E7C9A85858685B0863912486B1B | 是 | 是 |
| uploads/equipment--4--canon-rf-50mm-f1-2l-portrait-480.webp | 23940 | FCF8CDBCBEA87DC2C04AF2F647F4898361AE988CD41E83B7FDB49EA5A05674F6 | 是 | 是 |
| uploads/equipment--4--canon-rf-50mm-f1-2l-portrait-960.webp | 103558 | 95AAFAAB3232B186A91AF193DA32C933FD2F0902ABE737AD9F4BF283862BD4F7 | 是 | 是 |
| uploads/equipment--5--godox-v1-1600.webp | 65788 | 7458B3A6ED37FCDED55090F194B82043E84D2FEC5743E45E0E93D46F5DD33346 | 是 | 是 |
| uploads/equipment--5--godox-v1-480.webp | 22562 | 9D8FD8D76CCEAA9DC6D8799B97ADBA134BDCFD006DFB3DFFFADFEECD0748F092 | 是 | 是 |
| uploads/equipment--5--godox-v1-960.webp | 41594 | 1A14F1C1BA038E6AA15282B7FF0240D78F04002AF3F1DD94AA80E74DE66B67E5 | 是 | 是 |
| uploads/equipment--5--godox-v1-portrait-1600.webp | 66682 | AFBF246D0875DB397E7399994E43B270986435A51A80A874CE52B3B7165A3FA6 | 是 | 是 |
| uploads/equipment--5--godox-v1-portrait-480.webp | 22526 | 4F7E6B536047F32742B5FA2327E53AC05453C692CD31C608C0855C7785E01C16 | 是 | 是 |
| uploads/equipment--5--godox-v1-portrait-960.webp | 42208 | 6B5A82B10C7C705674CB074E0052E7482A92C9D6375D9CBC05302AD77B69F32D | 是 | 是 |
| uploads/equipment--6--manfrotto-190xpro4-1600.webp | 60494 | F1DC32D7D635546D591845651417657C38C3BB01CA6135F8515DDF40D82D707A | 是 | 是 |
| uploads/equipment--6--manfrotto-190xpro4-480.webp | 13208 | 07672D443143A0279B72EAAAC3383CC8C129F217525852F2F31753A4021C4686 | 是 | 是 |
| uploads/equipment--6--manfrotto-190xpro4-960.webp | 33334 | 5759674BBE15B178B9CD43296BA09491FC3048C866093135C67EB9FD1A8E71EB | 是 | 是 |
| uploads/equipment--6--manfrotto-190xpro4-portrait-1600.webp | 61906 | 13206914CB391C1FFFCA75AEC3AD536D703E158B5BF6B878EF350BF646A983B0 | 是 | 是 |
| uploads/equipment--6--manfrotto-190xpro4-portrait-480.webp | 13450 | 3747FF2EFF3D0679534693BFB0057D9510B033E7E15CFAB958AB00A1296D173B | 是 | 是 |
| uploads/equipment--6--manfrotto-190xpro4-portrait-960.webp | 33914 | 5F9E3D4860F2A155FF19B0D3057E13B0E312E1629DA7A4FD1DE3E365703CA935 | 是 | 是 |
| uploads/equipment--7--dji-mavic-3-1600.webp | 32132 | 456C46AD7D8735E28962364DB57C43B8DC295AB8E4A2DE2FC80125FCADCC657B | 是 | 是 |
| uploads/equipment--7--dji-mavic-3-480.webp | 7986 | B12F760BD56B0122865B7A39405098D1E625A373070DFEC12C55C8E1FC306240 | 是 | 是 |
| uploads/equipment--7--dji-mavic-3-960.webp | 18266 | 0F013F3875A82F6147CB631D69799B89792306B1A482C663118A854F88564B1B | 是 | 是 |
| uploads/equipment--7--dji-mavic-3-portrait-1600.webp | 33558 | 318204825F4E73B6DBEF43EBFDBFE301E89847F334E19AE4DDE7556D1A4BB024 | 是 | 是 |
| uploads/equipment--7--dji-mavic-3-portrait-480.webp | 8150 | 8C53DC1FFE6CEA72D535A1B0C29E5FBECDA45CC20B2BE802AD32B14B393AC623 | 是 | 是 |
| uploads/equipment--7--dji-mavic-3-portrait-960.webp | 18892 | DA41E3549A29D9EBA4D645C8186863DD379F8BA73D55EC1D3DA03139D3ED1558 | 是 | 是 |
| uploads/equipment--8--sandisk-extreme-plus-128gb-1600.webp | 158886 | 0EEFF2D515F06A656EA8606FA288857D32FD3328E214C7280396D9438A63D244 | 是 | 是 |
| uploads/equipment--8--sandisk-extreme-plus-128gb-480.webp | 30650 | D4875F3DEE857628A4FD3CD21ABD10B599EEC0C0E282494D6EBB086CD2659CAA | 是 | 是 |
| uploads/equipment--8--sandisk-extreme-plus-128gb-960.webp | 87358 | BC799589F1B1E43B8F24E426E737D8EA17A62196E3A38656B6E8D7FE220BE5D8 | 是 | 是 |
| uploads/equipment--8--sandisk-extreme-plus-128gb-portrait-1600.webp | 159084 | D3A50F8AB88E302547985725A5A4738564EDD4EB069DBD13147542761CBABF61 | 是 | 是 |
| uploads/equipment--8--sandisk-extreme-plus-128gb-portrait-480.webp | 30956 | 5A5A90C269EC6D2A25A68D1AF959D49BB43D1C786B2510534C86C6B1E5C28A3E | 是 | 是 |
| uploads/equipment--8--sandisk-extreme-plus-128gb-portrait-960.webp | 86864 | 9FBC7D015B0B260C68FA6E0A3DDE3646CB936FCCB57905378BE014703B7667F2 | 是 | 是 |
| uploads/personnel--makeup-artist--1--su-he-1600.webp | 282092 | C933D2D439B66DD301272E53F128F42DB364CB5B625ABED9DC1BB38F28FB2FC0 | 是 | 是 |
| uploads/personnel--makeup-artist--1--su-he-480.webp | 21270 | 2DFDAE9A0563A1D3540B28A75D954C0334C632C03830E1615DD9F0D95BBB3F2A | 是 | 是 |
| uploads/personnel--makeup-artist--1--su-he-960.webp | 78216 | 26BB35C04A73E04FB37A9D7DFCE2E6BA6AC1C4401EB985360D7C516129D9CD80 | 是 | 是 |
| uploads/personnel--makeup-artist--1--su-he-avatar-1600.webp | 260680 | 4F0BE55E08FFEF964DE7C99CAE02C3F33A37D653EE3F9BCFB4B49937FB57CA59 | 是 | 是 |
| uploads/personnel--makeup-artist--1--su-he-avatar-480.webp | 16718 | C559D325021501FA2F2938AF60C63634E8368758EC6056D23A89CAD7747928B6 | 是 | 是 |
| uploads/personnel--makeup-artist--1--su-he-avatar-960.webp | 62806 | FA47297B5F6374D52586920DAD9247AEABF2C1EE6967C97A7CB3230ABA851FF5 | 是 | 是 |
| uploads/personnel--makeup-artist--2--chen-xi-1600.webp | 280456 | 18BFAE4F55360AAF417C66AFC71AFBA0911296908AF6D4DC63837F3EBE6B2537 | 是 | 是 |
| uploads/personnel--makeup-artist--2--chen-xi-480.webp | 23828 | 1BE707988B14AF31AF5E34099F8DC7B151FCA189004F59EC98454740C1F22600 | 是 | 是 |
| uploads/personnel--makeup-artist--2--chen-xi-960.webp | 90726 | 7B99011925F74C625990C57EEE05C6621329B03ECA43D06596AD8A8B11708478 | 是 | 是 |
| uploads/personnel--makeup-artist--2--chen-xi-avatar-1600.webp | 284780 | 9290BEABDD1BD6ECE5D50633937A098EB10668532BBF304CEEAC5860C1A981B6 | 是 | 是 |
| uploads/personnel--makeup-artist--2--chen-xi-avatar-480.webp | 19548 | DC890560CD3AF1585E885324732F5332C6C04F23D78691B5BCE64555DE43E5B7 | 是 | 是 |
| uploads/personnel--makeup-artist--2--chen-xi-avatar-960.webp | 72332 | A751B077F3F0C2400E86B6BF230970EEAD2B1CC0F864597B70FEAA3AC0A5CFFD | 是 | 是 |
| uploads/personnel--makeup-artist--3--1-1600.webp | 277754 | B141DFE89F7307B948449E9A8D420EC63A3D6C8AB171450A1FD5908D64D9B19D | 是 | 是 |
| uploads/personnel--makeup-artist--3--1-480.webp | 31852 | 7ED91F4F0C17ACB2F45E5125E79419301059937E2BD4FF27F9A3AC3C5D971D67 | 是 | 是 |
| uploads/personnel--makeup-artist--3--1-960.webp | 105602 | 1BB880BE4D492594B21EF08AE8F799BE7E9EF90FD5E4A67C10BE99844A82ED9D | 是 | 是 |
| uploads/personnel--makeup-artist--3--1-avatar-1600.webp | 262806 | 6F411A14B500113EFA1E0A402D05277B97FC5699F57784817C8D3F1CBC3D9DD5 | 是 | 是 |
| uploads/personnel--makeup-artist--3--1-avatar-480.webp | 24318 | E0A7D2F3A85A9AEC4CE6F5E388D39DA2FF5E9D3E3FB965E804E6140A1B184CFC | 是 | 是 |
| uploads/personnel--makeup-artist--3--1-avatar-960.webp | 79224 | DF6506239EED9B838D3D8B1D9BBB83AFABDD3E7AFF5D40FD4144FF6ECB5AED5B | 是 | 是 |
| uploads/personnel--photographer--1--lin-yi-1600.webp | 289524 | 4FD8EDCEFFA73E163E264CE5667CEF13518AE9F397FDDA948B57F2414B9E420C | 是 | 是 |
| uploads/personnel--photographer--1--lin-yi-480.webp | 29062 | B221557BBAD92F69583EE51E233EDC76379C0147ECFA0F8525306949C8216007 | 是 | 是 |
| uploads/personnel--photographer--1--lin-yi-960.webp | 102026 | 0C5033F2C78FE24B15D30AB3ABD0A0272C52EE522223427AB4922E3D3873DFA8 | 是 | 是 |
| uploads/personnel--photographer--1--lin-yi-avatar-1600.webp | 260448 | 2CF700732BE2FF4A00CFD34398A58EAD0B072A2C52EFAC51E61E02DF711410D8 | 是 | 是 |
| uploads/personnel--photographer--1--lin-yi-avatar-480.webp | 24726 | 26102DCAD583604BF64366AFF0326BB2864FE898ABDBE447EF4F73F4B94FF82E | 是 | 是 |
| uploads/personnel--photographer--1--lin-yi-avatar-960.webp | 84438 | 3F73AAC2414D108A339DB711E7635DF2FC6E970384ED7346E0F79BDFB58370BE | 是 | 是 |
| uploads/personnel--photographer--2--zhou-lan-1600.webp | 289460 | D4025C5E971447AC9CAA0C3F7D91A1000801D7D7B497FD273BE37C9CB39D2E82 | 是 | 是 |
| uploads/personnel--photographer--2--zhou-lan-480.webp | 21530 | E58EB60F0B85F12DA1DEDB72A70ED6B6C1A8203DF984F2AF5D35B41412F71548 | 是 | 是 |
| uploads/personnel--photographer--2--zhou-lan-960.webp | 68598 | 1D8223A5D2AB814F081B0A06625D49945D77E119B011E794612C0FD0C5B5FF97 | 是 | 是 |
| uploads/personnel--photographer--2--zhou-lan-avatar-1600.webp | 206432 | 05AAE71D2F93159CC816763D6C0D1F1D1EDCB863D56704FEFBE679ABD979D654 | 是 | 是 |
| uploads/personnel--photographer--2--zhou-lan-avatar-480.webp | 15218 | 50B84176CD2F0B099CD5D1A282D2965D38B0005AB0056CA16BD805EA6E505DAD | 是 | 是 |
| uploads/personnel--photographer--2--zhou-lan-avatar-960.webp | 47632 | A5351D8971C1A0B772BE654DF050DBF415E4A4A91CC48BD16B48CAA4D893EDB9 | 是 | 是 |
