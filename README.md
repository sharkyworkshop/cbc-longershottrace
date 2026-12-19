# CBC Longer Shot Trace

Create Big Cannons 的 NeoForge 1.21.1 附属模组：把炮弹的 CBC 烟雾拖尾广播到更远的客户端，并限制同时存活的拖尾粒子数量以保护帧率。

## 功能

- **把烟雾拖尾送到更远处。** CBC 和多数火炮附属在客户端与服务端都会调用 `addAlwaysVisibleParticle(new TrailSmokeParticleData(...), ...)`，但原版只在客户端追踪到弹体时本地生成粒子。本模组在服务端捕获该调用，按可配置半径（默认 **512 格**）把粒子位置、速度和寿命合并成批量包发送给玩家；目标位置不需要有被追踪的实体或已加载区块。
- **默认不延长烟雾的存留时间。** `trailLifetimeMultiplier` 默认是 **1**，烟雾寿命、淡出时间与同位置的原版完全一致；广播只是让原本看不到的地方也能看到同一条拖尾。只有手动提高该配置后寿命才会变长，此时由于 CBC 固定从 `lifetime - 60` 开始淡出，淡出时刻会相应后移，但粒子类、贴图、颜色、透明度数值、缩放、运动代码均不改。
- **保持原版粒子。** 客户端收到数据后直接把同一个 `TrailSmokeParticleData` 交给原版 `ParticleEngine`，由 CBC 的 `TrailSmokeParticle` 更新和绘制。资源包对 `trail_smoke` 的替换同样生效。
- **重火力下保护帧率。** 每维度统计存活拖尾粒子，存活数达到 `maxLiveTrailParticles` 的 90% 后线性降低接收概率，达到上限即停止接收；另有每 tick 上限和 256 点批量打包。服务端使用每维度独立的私有随机源，不消耗世界随机刻的 RNG。
- **Distant Horizons / SSRD 兼容。** 未安装 SSRD 且检测到 DH 时，可把相机远裁剪面至少提高到 `distantHorizonsFarClipBlocks`（默认 544）。检测到 Separate Sable Render Distance（SSRD）时，由 SSRD 接管超远投影和 DH 深度，本模组不再修改投影，粒子使用 SSRD 的远平面渲染。
- **可安全关闭。** 任一服务端预算或半径为 0 时，登录状态包会通知客户端“广播未启用”，客户端保留原版本地拖尾，而不是让烟雾消失。

## 依赖与安装

**必须同时安装在服务端和客户端。** 单人游戏只需要把 jar 放进客户端 `mods`（内置服务端会加载同一个 jar）；多人游戏中服务端未安装时，服务端不会把追踪范围外的弹体和拖尾发送给客户端，仅客户端无法让远处炮弹的拖尾真正出现。

必需的依赖：

| 依赖 | 版本 |
|---|---|
| Minecraft | `1.21.1` |
| NeoForge | `21.1.228` 及以上（在 `21.1.265` 上构建和验证） |
| Create | `6.0.10.x`（`[6.0.10, 6.1.0)`） |
| Create Big Cannons | `5.11.7.x`（`[5.11.7, 5.12.0)`） |

可选兼容依赖：

| 依赖 | 版本 | 说明 |
|---|---|---|
| Distant Horizons | `3.4.1` 及以上 | 未装 SSRD 时本模组可扩展远裁剪面 |
| Separate Sable Render Distance（SSRD） | `2.1.0` 及以上（建议 `2.1.1`） | 存在时由 SSRD 接管超远投影与 DH 深度 |

安装：把 `cbc_longershottrace-<版本>+mc1.21.1.jar` 放入服务端与客户端的 `mods` 文件夹。模组不写入世界数据、不添加方块或物品，可随时移除；移除前请关闭游戏。

## 覆盖范围

捕获点位于 CBC 与附属共同使用的 `TrailSmokeParticleData` 粒子数据上，因此在服务端弹体 tick 中用它发射拖尾的附属自动受益，不依赖具体附属的类名。

| 组件 | 已核对版本 | 结果 |
|---|---:|---|
| Create Big Cannons | 5.11.7 | 大炮、自动炮的 CBC 烟雾拖尾被延长可见范围 |
| CBC Military Supplement | 3.0.7 | 双联炮、鱼雷、机架火箭等使用该粒子的弹种 |
| CBC Advanced Technology | 0.1.4c | 重自动炮、火箭巢的 CBC 拖尾粒子 |
| CBC Neo Warfare | 0.0.6v | 中型炮、烟雾发射器的 CBC 拖尾粒子 |
| Shaolib Munitions | 0.1.0 | 客户端虚拟弹道的 CBC 兼容拖尾继续按原版近距显示，不延长也不远播 |

不处理：曳光弹发光 sprite、自动炮/大炮的黄色 tracer 光束、炮口焰、爆炸云、烟幕弹的爆炸烟幕、伤害、弹道、装填与声音。使用自定义粒子或自定义渲染器而不用 `TrailSmokeParticleData` 的附属不在保证范围内。

## 配置

服务端 `config/cbc_longershottrace-server.toml`（单人世界也可能在存档的 `serverconfig` 下）：

| 键 | 默认 | 范围 | 说明 |
|---|---:|---:|---|
| `trailLifetimeMultiplier` | `1` | 1–32 | 粒子寿命倍率；默认 1 保持原版时长，提高后才会延后淡出并增加同时存活粒子数 |
| `broadcastRadiusBlocks` | `512` | 0–4096 | 广播半径（格）；`0` 关闭延长/广播并让客户端恢复原版本地拖尾 |
| `maxLiveTrailParticles` | `12000` | 0–65535 | 每维度服务端调度预算，同时也是客户端硬性存活上限；`0` 关闭 |
| `maxTrailParticlesPerTick` | `2000` | 0–65535 | 每维度每 tick 最多接收并广播的粒子数；`0` 关闭 |

客户端 `config/cbc_longershottrace-client.toml`：

| 键 | 默认 | 范围 | 说明 |
|---|---:|---:|---|
| `distantHorizonsFarClipBlocks` | `544` | 0–8192 | 仅当 DH 已加载且未安装 SSRD 时生效的最小相机远裁剪距离；`0` 不修改原版远裁剪面 |

修改配置后需要重启游戏。要让拖尾超过默认远裁剪范围可见，可提高服务端 `broadcastRadiusBlocks` 和客户端 `distantHorizonsFarClipBlocks`（后者至少为前者 + 32）；若使用 SSRD 2.1.1，则由其约 200000 格的远平面决定，无需调整该客户端选项。

## 性能说明

- 默认寿命倍率 1：一条大炮 `SHORT` 拖尾约 100 tick，按每 tick 10 个粒子计约占用 1,000 个存活粒子，与 CBC 原版相同。预算默认 12,000，低于原版单渲染层的 16,384 上限，给其他粒子留出余量。
- 若把倍率提高到 4，存活数约变为 4 倍（约 4,000/条），因此预算会更早触发节流；这是提高倍率后的预期行为。
- 负载低于预算 90% 时所有拖尾都接收；超过 90% 后新粒子按剩余预算比例随机接收，达到上限后停止接收新粒子，已有粒子继续按各自寿命显示。
- 每 tick 上限约束瞬间齐射；每批最多 256 个粒子；服务端按维度独立计数，客户端按实际收到寿命再做一次硬上限保护，避免服务端追帧时超发。
- 非有限坐标/速度以及转 float 后溢出的输入会被直接丢弃，不会让服务端 tick 崩溃。

## Distant Horizons 与 SSRD

DH 不接管原版粒子：它在方块渲染阶段写 LOD 深度，粒子仍由原版稍后绘制。本模组通过两件事提高远距可见性：

1. 服务端主动向广播半径内的玩家发送粒子包，不依赖实体追踪距离或目标区块加载；
2. 无 SSRD 时，检测到 DH 才把 `GameRenderer.getDepthFar()` 至少提高到客户端配置值；有 SSRD 2.1.1 时，它通过 `GameRenderer.getProjectionMatrix` 把远平面扩到约 200000，并自行对齐 DH 深度，本模组让出投影控制。

这不能保证覆盖整个 DH LOD 半径：超过相机远裁剪面的内容会被 GPU 裁掉，Iris/光影可能改变深度合成，DH 的雾与 LOD 过渡也会影响观感。本模组不改 DH 配置，也不把粒子写入 LOD 顶点缓冲。

## 构建

需要 JDK 21 与 PowerShell（下载编译依赖）。Gradle Wrapper 已包含。

```powershell
# 下载编译所需的 Create 6.0.10 与 CBC 5.11.7 到 libs/（git 忽略，不打包）
.\scripts\fetch-dependencies.ps1

.\gradlew.bat test
.\gradlew.bat build
```

产物：`build/libs/cbc_longershottrace-<版本>+mc1.21.1.jar`。

## 验证记录

- `TrailBudgetTest`：7 个测试，覆盖容量、到期、每 tick 上限、90% 软阈值概率、软阈值外不消耗随机数、超大寿命夹紧与 tick 跳变清理。
- `TrailPayloadValidationTest`：5 个测试，覆盖非有限坐标拒绝、服务端安全丢弃溢出输入、寿命夹紧、256 分批、最大存活数校验与不可变拷贝。
- 验证环境：Minecraft 1.21.1、NeoForge 21.1.265、Create 6.0.10、Create Big Cannons 5.11.7、Iris 1.8.14-beta.1、Distant Horizons 3.4.1、SSRD 2.1.1。Gradle 构建通过；以隔离的存档副本启动到世界加载，日志显示 DH 世界启动、SSRD 激活、玩家成功加入，`FATAL` 为 0、本模组混入错误为 0。
- 世界内开火后的远近景截图对比、Iris 光影下的最终画面、长时间齐射的 FPS 基准。在大量火炮（300）的齐射下，3050+i5的笔记本游戏帧数12到42fps。

## 许可

本模组自身代码使用 [MIT License](LICENSE)。Create、Create Big Cannons、Distant Horizons、SSRD 及其附属各有自己的许可；本仓库不包含它们的源码或二进制。

---

### English summary

**CBC Longer Shot Trace** is a NeoForge 1.21.1 addon for Create Big Cannons. It captures CBC `TrailSmokeParticleData` on the server, batches puffs, budgets live particles, and sends them to players within a configurable radius so trails remain visible beyond normal entity tracking. By default it does **not** lengthen lifetime (`trailLifetimeMultiplier=1`); an optional multiplier is available. Clients inject the same vanilla CBC particle into `ParticleEngine`; textures, alpha values, scale, motion and fade code are untouched. With Distant Horizons 3.4.1 it defers extended projection/DH depth to SSRD when present, otherwise it can raise the far clip. **Install on both server and client:** in multiplayer, a client-only install cannot make trails visible beyond what the unmodified server sends. Required: Minecraft 1.21.1, NeoForge 21.1.228+, Create 6.0.10.x, Create Big Cannons 5.11.7.x. Optional: Distant Horizons 3.4.1+, SSRD 2.1.0+.
