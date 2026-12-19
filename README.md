# CBC Longer Shot Trace · 火炮长迹

为 **Create Big Cannons（机械动力：火炮）** 及其附属延长炮弹烟雾拖尾的 NeoForge 模组，面向 `小鲨鱼航空学整合包v1.3.3` 制作。

> Minecraft **1.21.1** · NeoForge **21.1.265** · Create **6.0.10** · Create Big Cannons **5.11.7**

## 它做什么

- **把烟雾拖尾留得更久。** 默认将 CBC 传给客户端的 `TrailSmokeParticleData` 寿命乘以 **4**。整合包默认 `SHORT` 拖尾约 5 秒，大炮约延长到 20 秒；自动炮、附属弹药和原本较长的拖尾也按同一倍率延长。
- **让更远的客户端看得到。** 原版只有在客户端追踪到炮弹实体时才会本地生成拖尾。本模组在服务端捕获同一批粒子事件，合并为批量包，按可配置半径（默认 **512 格**）发送，不要求目标位置有已加载区块或被追踪的实体。
- **不改样子。** 不替换粒子类、贴图、颜色、透明度、缩放、随机漂移或淡出代码；客户端仍由 CBC 的 `TrailSmokeParticle` 和原版 `ParticleEngine` 更新、绘制。资源包里对 `trail_smoke` 的自定义同样有效。
- **重火力下保护帧率。** 每维度统计存活拖尾粒子，存活数达到预算的 90% 后线性降低接收概率，到硬上限停止接收；另有每 tick 上限和 256 点批量打包，减少数据包数量与卡顿峰值。
- **对 Distant Horizons 尽力兼容。** 检测到 DH 时，把相机远裁剪面至少扩大到客户端配置值（默认 544）。粒子进入原版粒子渲染阶段，与 DH 已写入的远景深度测试；DH 负责远景地形，本模组只补上远景中的拖尾。

详细设计与源码依据见 [设计说明](docs/superpowers/specs/2026-12-19-cbc-longershottrace-design.md) 与 [兼容性记录](docs/COMPATIBILITY.md)。

## 覆盖范围

捕获点选在 CBC 和附属共同使用的 `TrailSmokeParticleData` 粒子数据上，因此在服务端实体 tick 中用该粒子发射拖尾的附属可自动受益，不依赖具体附属的类名。

| 整合包内组件 | 版本 | 烟雾拖尾 |
|---|---|---|
| Create Big Cannons | 5.11.7 | 大炮 / 自动炮拖尾延长并远距广播 |
| CBC Military Supplement（CBCmoreshells） | 3.0.7 | 双联炮、鱼雷、机架火箭等使用 CBC 拖尾粒子的弹种 |
| CBC Advanced Technology | 0.1.4c | 重自动炮、火箭巢的 CBC 拖尾粒子 |
| CBC Neo Warfare | 0.0.6v | 中型炮、烟雾发射器的 CBC 拖尾粒子 |
| CBC Equally Opposite / Compact Mount / Terminal Ballistics | 整合包版本 | 弹体本身不另行实现 CBC 拖尾粒子；其物理、伤害与装填逻辑不受影响 |
| Create: The Air War / CBC Enhanced Shells 等自定义特效 | 整合包版本 | 未使用 `TrailSmokeParticleData` 的自定义渲染/粒子不在保证范围内 |
| Shaolib Munitions 的 CBC 兼容拖尾 | 0.1.0 | 客户端虚拟弹道会继续显示原版拖尾，但不会被延长或远距广播 |

**不处理：** 曳光弹的发光 sprite、自动炮/大炮的黄色 tracer 光束、炮口焰、爆炸云、烟幕弹爆炸后的烟幕、伤害、弹道、装填、声音。这些不是本模组所指的 `TrailSmokeParticleData` 拖尾。

## 安装

1. 构建本模组（见下）或下载本仓库 Releases 中的 jar。
2. 把 `cbc_longershottrace-<版本>.jar` 放进整合包的 `mods` 文件夹。
3. **服务端和客户端都要安装**。单人游戏会自动同时提供两端；局域网/专用服务器需要服务端安装，玩家客户端也要安装才能显示广播的拖尾。
4. 依赖：Create 6.0.10.x、Create Big Cannons 5.11.7.x、NeoForge 21.1.228 及以上（在 21.1.265 上构建和验证）。Distant Horizons 3.3.3 为可选兼容目标。

本模组不写入世界数据、不添加方块/物品，可以随时移除。移除前请先关闭游戏。

## 配置

服务端配置位于整合包实例的 `config/cbc_longershottrace-server.toml`（单人世界也可能位于存档的 `serverconfig` 下）：

| 键 | 默认 | 范围 | 说明 |
|---|---:|---:|---|
| `trailLifetimeMultiplier` | `4` | 1–32 | 拖尾寿命倍率；客户端收到的就是放大后的寿命 |
| `broadcastRadiusBlocks` | `512` | 0–4096 | 广播半径（格）；`0` 完全关闭本模组 |
| `maxLiveTrailParticles` | `12000` | 0–65535 | 每维度同时存活的广播拖尾粒子上限；`0` 关闭 |
| `maxTrailParticlesPerTick` | `2000` | 0–65535 | 每维度每 tick 最多接收并广播的粒子数；`0` 关闭 |

客户端配置 `config/cbc_longershottrace-client.toml`：

| 键 | 默认 | 范围 | 说明 |
|---|---:|---:|---|
| `distantHorizonsFarClipBlocks` | `544` | 0–8192 | 仅当 DH 已加载时生效的最小相机远裁剪距离；`0` 不修改原版远裁剪面 |

修改配置后需要重启游戏。要让拖尾超过 768 格可见，请同时把服务端 `broadcastRadiusBlocks` 和客户端 `distantHorizonsFarClipBlocks` 提高（后者至少为前者 + 32），并接受更大的网络与 GPU 开销。默认值面向 512 格广播范围。

## 性能说明

寿命倍率会线性增加同时存活的粒子数：默认倍率下，一门持续约 5 秒的大炮短拖尾约占用 1,000 个粒子，延长后约 4,000 个。预算默认 12,000，低于原版单个渲染层的 16,384 上限，给其他粒子留出余量。

- 负载低于预算 90% 时，所有拖尾原样接收，外观与原版一致。
- 超出 90% 后，新粒子按剩余预算比例随机接收；达到预算即停止接收新粒子，已有粒子继续按寿命显示和淡出。此时拖尾密度降低，但不会无限累积。
- 每 tick 上限约束瞬间齐射；批量网络包每批最多 256 个粒子。
- 所有计数按维度独立，切换维度不会互相占满预算。
- 广播半径设为 0 或预算设为 0 时不会继续注入或广播拖尾。

## 与 Distant Horizons 的边界

DH 并不接管原版粒子。3.3.3 在方块渲染阶段写 LOD 深度，粒子仍由原版在稍后的阶段绘制；本模组通过两件事让轨迹在远景可见：

1. 服务端主动把拖尾发给广播半径内的玩家，不再依赖实体追踪距离或区块加载；
2. DH 已加载且配置值大于原版远裁剪面时，提高 `GameRenderer.getDepthFar()`。

因此默认配置在 12 区块视距下可覆盖 512 格；提高两端配置可以继续增加。**不能保证覆盖整个 DH LOD 半径**：超过相机远裁剪面的内容会被 GPU 裁掉，Iris/光影可能改变深度合成方式，DH 的雾和 LOD 质量也可能影响远景观感。本模组不改 DH 的配置文件，也不把粒子塞进 DH 的 LOD 顶点缓冲。

## 构建

要求：JDK 21、PowerShell（下载编译依赖用）。Gradle Wrapper 已包含在仓库中。

```powershell
# 只下载编译所需的两个整合包同版本 jar 到 libs/（已被 .gitignore 忽略）
.\scripts\fetch-dependencies.ps1

.\gradlew.bat test
.\gradlew.bat build
```

产物：`build/libs/cbc_longershottrace-0.1.0+mc1.21.1.jar`。运行 `./gradlew runClient` / `runServer` 需要自行把完整的 Create、CBC 及其运行依赖放入运行目录；通常直接在整合包实例里测试更简单。

## 验证记录

- `TrailBudgetTest`：6 个测试，覆盖容量、到期、每 tick 上限、90% 软阈值概率、超大寿命夹紧与 tick 跳变清理。
- `TrailPayloadValidationTest`：4 个测试，覆盖非有限坐标拒绝、寿命夹紧、256 分批与不可变拷贝。
- 针对目标实例的 Gradle 构建与实机混入检查结果见下方更新和 GitHub Release 说明。

## 许可

本模组自身代码使用 [MIT License](LICENSE)。Create、Create Big Cannons、Distant Horizons 及其附属各有自己的许可；本仓库不包含它们的源码或二进制。

---

### English summary

**CBC Longer Shot Trace** is a NeoForge 1.21.1 addon for Create Big Cannons 5.11.7. It captures CBC `TrailSmokeParticleData` on the server, multiplies only its lifetime, budgets the number of live trail puffs, and broadcasts batched spawns to players within a configurable radius. Clients inject the unchanged vanilla particle type into `ParticleEngine`, and a soft Distant Horizons hook raises the far clip when DH is present. Install on both server and client. It does not modify tracer beams, projectile stats, textures, alpha, scale, physics, or fade code. Default: 4× lifetime, 512-block radius, 12,000 live trail particles, 544-block DH far clip. See the Chinese sections above for configuration and limits.
