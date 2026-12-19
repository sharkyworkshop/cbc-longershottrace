# CBC Longer Shot Trace 模组介绍

**CBC Longer Shot Trace** 是面向 **Create Big Cannons（机械动力：火炮）** 的 NeoForge 1.21.1 附属模组，**由 B 站 up 主：小鲨鱼工作室 制作**。它把火炮的 **CBC 烟雾拖尾广播到更远的地方**，同时 **默认不延长拖尾寿命、不改变拖尾的样子**，并用粒子预算缓解密集开火时同时出现大量拖尾造成的帧率压力。

> **v0.2.0 默认配置：烟雾寿命倍率 1（与同位置的原版一致），广播半径 512 格。**

**把拖尾送到更远处**
- CBC 和多数火炮附属在客户端与服务端都会调用 `addAlwaysVisibleParticle(new TrailSmokeParticleData(...), ...)`，但原版只在客户端追踪到弹体时本地生成粒子。
- 本模组在服务端捕获该调用，按可配置半径（默认 **512 格**）把粒子的位置、速度和寿命合并成批量包发送给玩家；**不要求目标位置有被追踪的实体或已加载区块**。
- 客户端收到后把同一个 `TrailSmokeParticleData` 交给原版 `ParticleEngine`，由 CBC 的 `TrailSmokeParticle` 更新和绘制。**粒子类、贴图、颜色、透明度数值、缩放、运动与淡出代码均不修改**，资源包对 `trail_smoke` 的替换同样生效。

**默认不延长存留时间**
- `trailLifetimeMultiplier` 默认是 **1**：烟雾寿命、淡出时间与同位置的原版一致，广播只是让原本看不到的地方也能看到同一条拖尾。
- 只有手动提高该配置（1–32）后寿命才会变长；此时同时存活的粒子数增加，粒子预算会更早触发，淡出时刻也会随寿命后移。

**为密集火力减轻负担**
- 每维度统计存活拖尾粒子。默认上限 **12,000**；达到上限的 **90%** 后按剩余预算比例线性降低新粒子的接收概率，达到上限即停止接收，已有粒子继续按各自寿命显示。
- 默认每 tick 最多接收并广播 **2,000** 个粒子，每批最多 **256** 个粒子；服务端使用每维度独立的私有随机源，不消耗世界随机刻的 RNG。
- 负载低于 90% 时所有拖尾正常接收。预算是为了削峰和限制无节制堆积，**不承诺特定硬件上的帧率数字**。

**Distant Horizons 与 SSRD 兼容**
- 广播不依赖实体追踪距离或目标区块加载；**未安装 SSRD 且检测到 Distant Horizons 时**，本模组可把相机远裁剪面至少提高到客户端配置的 **544 格**。
- **检测到 Separate Sable Render Distance（SSRD）时**，由 SSRD 接管超远投影与 DH 深度，本模组不再修改投影，粒子使用 SSRD 的远平面渲染。
- 本模组不改 DH 配置，也不把粒子写入 LOD 顶点缓冲，因此**不保证覆盖整个 DH LOD 半径**：超过相机远裁剪面的内容会被 GPU 裁掉，Iris / 光影、DH 的雾与 LOD 过渡也会影响最终观感。

**覆盖范围**
- 捕获点位于 CBC 与附属共用的 `TrailSmokeParticleData` 上，因此只要附属在服务端弹体 tick 中用该粒子发射拖尾，就自动受益，不依赖具体附属的类名。
- 已核对：**Create Big Cannons 5.11.7**（大炮、自动炮）；**CBC Military Supplement 3.0.7**（双联炮、鱼雷、机架火箭等使用该粒子的弹种）；**CBC Advanced Technology 0.1.4c**（重自动炮、火箭巢的 CBC 拖尾粒子）；**CBC Neo Warfare 0.0.6v**（中型炮、烟雾发射器的 CBC 拖尾粒子）。
- **Shaolib Munitions 0.1.0** 的客户端虚拟弹道 CBC 兼容拖尾仍按原版近距显示，不延长也不远播。
- **不处理**：曳光弹发光 sprite、自动炮 / 大炮的黄色 tracer 光束、炮口焰、爆炸云、烟幕弹的爆炸烟幕、伤害、弹道、装填与声音。使用自定义粒子或自定义渲染器、不使用 `TrailSmokeParticleData` 的附属不在保证范围内。

# 版本适配

- **Minecraft**：`1.21.1`（仅此游戏版本）
- **加载器**：NeoForge `21.1.228` 及以上；在 `21.1.265` 上构建与验证
- **必需依赖**：Create `6.0.10.x`（`[6.0.10, 6.1.0)`）；Create Big Cannons `5.11.7.x`（`[5.11.7, 5.12.0)`）
- **可选兼容**：Distant Horizons `3.4.1` 及以上；Separate Sable Render Distance（SSRD）`2.1.0` 及以上，推荐 `2.1.1`

> **必须同时安装在服务端和客户端。** 单人游戏只需要把 jar 放进客户端 `mods`（内置服务端会加载同一个 jar）。多人游戏中服务端未安装时，服务端不会发送追踪范围外的弹体和拖尾，**仅安装客户端无法让远处炮弹的拖尾真正出现**。

安装：把 `cbc_longershottrace-0.2.0+mc1.21.1.jar` 放入服务端与客户端的 `mods` 文件夹。模组不写入世界数据，不添加方块或物品；移除前请关闭游戏。

# 配置

服务端 `config/cbc_longershottrace-server.toml`（单人世界也可能在存档的 `serverconfig` 下）：

| 键 | 默认 | 范围 | 说明 |
|---|---:|---:|---|
| `trailLifetimeMultiplier` | `1` | 1–32 | 粒子寿命倍率；默认 1 保持原版时长，提高后才会延后淡出并增加同时存活粒子数 |
| `broadcastRadiusBlocks` | `512` | 0–4096 | 广播半径（格）；`0` 关闭广播并让客户端恢复原版本地拖尾 |
| `maxLiveTrailParticles` | `12000` | 0–65535 | 每维度服务端调度预算，也是客户端硬性存活上限；`0` 关闭 |
| `maxTrailParticlesPerTick` | `2000` | 0–65535 | 每维度每 tick 最多接收并广播的粒子数；`0` 关闭 |

客户端 `config/cbc_longershottrace-client.toml`：

| 键 | 默认 | 范围 | 说明 |
|---|---:|---:|---|
| `distantHorizonsFarClipBlocks` | `544` | 0–8192 | 仅当 DH 已加载且未安装 SSRD 时生效的最小相机远裁剪距离；`0` 不修改原版远裁剪面 |

修改配置后需要重启游戏。要让拖尾超过默认远裁剪范围可见，可同时提高服务端的 `broadcastRadiusBlocks` 和客户端的 `distantHorizonsFarClipBlocks`（后者至少为前者 + 32）；若使用 SSRD 2.1.1，则由其约 200000 格的远平面决定，无需调整该客户端选项。任一服务端预算或半径为 0 时，客户端保留原版本地拖尾，不会让烟雾消失。

# 验证说明

- `TrailBudgetTest`：7 个测试，覆盖容量、到期、每 tick 上限、90% 软阈值概率、软阈值外不消耗随机数、超大寿命夹紧与 tick 跳变清理。
- `TrailPayloadValidationTest`：5 个测试，覆盖非有限坐标拒绝、服务端安全丢弃溢出输入、寿命夹紧、256 分批、最大存活数校验与不可变拷贝。共 **12 个测试全部通过**，Gradle 构建通过。
- 验证环境：Minecraft 1.21.1、NeoForge 21.1.265、Create 6.0.10、Create Big Cannons 5.11.7、Iris 1.8.14-beta.1、Distant Horizons 3.4.1、SSRD 2.1.1。以隔离的存档副本启动到世界加载，日志显示模组 0.2.0 加载、DH 世界启动、SSRD 激活、玩家成功加入，`FATAL` 为 0、本模组混入错误为 0。
- **未实测**：世界内开火后的远近景截图对比、Iris 光影下的最终画面、长时间齐射的 FPS 基准。开火观感与帧率表现请以实际环境为准。

# 许可

本模组自身代码使用 [MIT License](https://github.com/sharkyworkshop/cbc-longershottrace/blob/main/LICENSE)。Create、Create Big Cannons、Distant Horizons、SSRD 及其附属各有自己的许可；本模组不包含它们的源码或二进制。

# 鸣谢

**CBC Longer Shot Trace 由 B 站 up 主：小鲨鱼工作室 制作。**

B 站主页：https://space.bilibili.com/1921189568

问题反馈与更新通知请关注 B 站：**小鲨鱼工作室**。源码与问题追踪：[GitHub](https://github.com/sharkyworkshop/cbc-longershottrace)。

希望每一次开火都能看得更远、更清楚。感谢支持！

---

# CBC Longer Shot Trace — Overview

**CBC Longer Shot Trace** is a NeoForge 1.21.1 addon for **Create Big Cannons (CBC)**, **created by Bilibili uploader: Sharky Workshop (小鲨鱼工作室)**. It **broadcasts CBC cannon smoke trails farther**, while **keeping their lifetime and appearance unchanged by default** and using a particle budget to ease the frame-rate cost of dense firefights.

> **v0.2.0 defaults: lifetime multiplier 1 (the same as vanilla at that position), broadcast radius 512 blocks.**

**Trails visible farther away**
- CBC and most cannon addons call `addAlwaysVisibleParticle(new TrailSmokeParticleData(...), ...)` on both client and server, but vanilla only spawns the particles locally when the client is tracking the projectile.
- The mod captures that call on the server and batches particle position, velocity and lifetime to players within a configurable radius (default **512 blocks**). **The destination does not need a tracked entity or a loaded chunk.**
- The client hands the same `TrailSmokeParticleData` to vanilla's `ParticleEngine`, and CBC's `TrailSmokeParticle` updates and renders it. **The particle class, texture, colour, alpha values, scale, motion and fade code are untouched.** Resource-pack overrides for `trail_smoke` keep working.

**No longer lifetime by default**
- `trailLifetimeMultiplier` defaults to **1**: lifetime and fade timing match vanilla at the same position. Broadcasting only makes the same trail visible where it could not be seen before.
- Lifetime only increases if you explicitly raise the multiplier (1–32). More particles then stay alive at once, so the particle budget engages earlier and the fade starts later.

**Lighter load under heavy fire**
- Live trail particles are counted per dimension. The default cap is **12,000**. From **90%** of the cap, new particles are accepted with a linearly reduced probability based on remaining budget; at the cap, new particles are rejected while existing ones keep fading normally.
- At most **2,000** particles per dimension are accepted and broadcast per tick, with up to **256** puffs per batch. The server uses a private RNG per dimension and does not consume world random-tick RNG.
- Under 90% load, every trail is accepted. The budget smooths spikes and bounds unbounded pile-ups; **no specific frame-rate number is promised for any hardware.**

**Distant Horizons and SSRD compatibility**
- Broadcasting does not depend on entity-tracking distance or destination chunk loading. **When Distant Horizons is detected and SSRD is not installed**, the mod can raise the camera far clip to at least the client's configured **544 blocks**.
- **When Separate Sable Render Distance (SSRD) is detected**, SSRD owns the extended projection and DH depth; this mod stops modifying the projection and lets particles render against SSRD's far plane.
- The mod does not change DH settings or write particles into LOD vertex buffers, so it **does not guarantee coverage of the entire DH LOD radius**. Content beyond the camera far clip is culled by the GPU, and Iris / shaders, DH fog and LOD transitions also affect the final image.

**Coverage**
- Capture happens at CBC's shared `TrailSmokeParticleData`. Any addon that emits that particle during server-side projectile ticks benefits automatically, regardless of its class names.
- Checked: **Create Big Cannons 5.11.7** (cannons and autocannons); **CBC Military Supplement 3.0.7** (twin guns, torpedoes, rack rockets and other projectiles using the particle); **CBC Advanced Technology 0.1.4c** (heavy autocannon and rocket-pod CBC trails); **CBC Neo Warfare 0.0.6v** (medium-gun and smoke-launcher CBC trails).
- **Shaolib Munitions 0.1.0** client-side virtual-ballistics trails remain at vanilla close range: neither extended nor rebroadcast.
- **Not handled**: tracer glow sprites, autocannon / cannon yellow tracer beams, muzzle flashes, explosion clouds, smoke-grenade screens, damage, ballistics, reloading or sounds. Addons that use custom particles or renderers instead of `TrailSmokeParticleData` are outside the compatibility guarantee.

# Version Compatibility

- **Minecraft**: `1.21.1` (the only supported game version)
- **Loader**: NeoForge `21.1.228` or newer; built and verified on `21.1.265`
- **Required dependencies**: Create `6.0.10.x` (`[6.0.10, 6.1.0)`); Create Big Cannons `5.11.7.x` (`[5.11.7, 5.12.0)`)
- **Optional compatibility**: Distant Horizons `3.4.1+`; Separate Sable Render Distance (SSRD) `2.1.0+` (`2.1.1` recommended)

> **Install on both server and client.** In singleplayer, just put the jar in your client `mods` folder — the integrated server loads the same jar. In multiplayer, an unmodified server does not send projectiles or trails beyond tracking range to clients, so **a client-only install cannot truly make distant cannon trails appear**.

Install: place `cbc_longershottrace-0.2.0+mc1.21.1.jar` in the `mods` folder on both server and client. The mod writes no world data and adds no blocks or items. Close the game before removing it.

# Configuration

Server `config/cbc_longershottrace-server.toml` (in singleplayer it may be under the world's `serverconfig` folder):

| Key | Default | Range | Description |
|---|---:|---:|---|
| `trailLifetimeMultiplier` | `1` | 1–32 | Particle lifetime multiplier. `1` keeps vanilla duration; raising it delays fade and increases live particle count. |
| `broadcastRadiusBlocks` | `512` | 0–4096 | Broadcast radius in blocks. `0` disables broadcasting and restores vanilla local trails on clients. |
| `maxLiveTrailParticles` | `12000` | 0–65535 | Per-dimension server scheduling budget and hard client live cap. `0` disables it. |
| `maxTrailParticlesPerTick` | `2000` | 0–65535 | Maximum particle puffs accepted and broadcast per dimension per tick. `0` disables it. |

Client `config/cbc_longershottrace-client.toml`:

| Key | Default | Range | Description |
|---|---:|---:|---|
| `distantHorizonsFarClipBlocks` | `544` | 0–8192 | Minimum camera far clip when DH is loaded and SSRD is absent. `0` leaves the vanilla far clip untouched. |

Restart the game after changing configuration. To see trails beyond the default far clip, raise the server's `broadcastRadiusBlocks` and the client's `distantHorizonsFarClipBlocks` together (the latter at least the former + 32). With SSRD 2.1.1 its roughly 200,000-block far plane decides, so this client option need not be changed. If any server budget or the radius is `0`, clients keep vanilla local trails rather than losing their smoke.

# Verification Notes

- `TrailBudgetTest`: 7 tests covering capacity, expiry, per-tick limit, 90% soft-threshold probability, no RNG use beyond the soft threshold, oversized lifetime clamping and tick-jump cleanup.
- `TrailPayloadValidationTest`: 5 tests covering rejection of non-finite coordinates, safe server-side dropping of overflowing inputs, lifetime clamping, 256-sized batching, live-count validation and immutable copies. **All 12 tests pass** and the Gradle build succeeds.
- Environment: Minecraft 1.21.1, NeoForge 21.1.265, Create 6.0.10, Create Big Cannons 5.11.7, Iris 1.8.14-beta.1, Distant Horizons 3.4.1, SSRD 2.1.1. On a launch using an isolated copy of a save, logs showed mod 0.2.0 loading, the DH world starting, SSRD activating and a player joining, with `FATAL` count 0 and 0 mixin errors from this mod.
- **Not measured**: in-world before/after firing screenshots at range, final visuals under Iris shaders, or FPS benchmarks for long bursts. Actual firing visuals and frame rates depend on your environment.

# License

This mod's own code is licensed under the [MIT License](https://github.com/sharkyworkshop/cbc-longershottrace/blob/main/LICENSE). Create, Create Big Cannons, Distant Horizons, SSRD and addons have their own licenses; this mod does not include their source code or binaries.

# Acknowledgements

**CBC Longer Shot Trace is created by Bilibili uploader: Sharky Workshop (小鲨鱼工作室).**

Bilibili: https://space.bilibili.com/1921189568

Follow **Sharky Workshop (小鲨鱼工作室)** on Bilibili for issue reports, updates and announcements. Source and issue tracker: [GitHub](https://github.com/sharkyworkshop/cbc-longershottrace).

Here's to every shot being visible farther and more clearly. Thank you for your support!
