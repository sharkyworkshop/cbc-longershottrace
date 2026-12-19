# v0.2.0 更新日志

**首个公开版本。** 本模组 **由 B 站 up 主：小鲨鱼工作室 制作**，让 CBC 火炮的烟雾拖尾 **显示到更远处**。**默认不延长拖尾寿命、不改变拖尾的样子**，并为连续、密集开火加入粒子预算与批量传输，减轻大量拖尾同时存在时的帧率压力。

**更远的可见范围**
- **服务端广播**：捕获 CBC 及附属使用的 `TrailSmokeParticleData`，按可配置半径（默认 **512 格**）批量发送给玩家，不依赖实体追踪距离或目标区块加载。
- **默认保持原版寿命**：`trailLifetimeMultiplier` 默认 **1**，烟雾寿命、淡出时间与同位置的原版一致；可以在配置中手动提高（1–32），默认不会把拖尾存留时间拉长。
- **外观不变**：客户端仍用 CBC 的 `TrailSmokeParticle` 更新和绘制，粒子类、贴图、颜色、透明度、缩放、运动与淡出代码均不修改，资源包对 `trail_smoke` 的替换继续生效。

**性能与稳定性**
- **每维度粒子预算**：默认最多 **12,000** 个存活拖尾粒子；达到 **90%** 后按剩余预算比例降低新粒子的接收概率，达到上限后停止接收，已有粒子继续正常淡出。
- **限制瞬时齐射**：每维度每 tick 最多 **2,000** 个粒子，每批最多 **256** 个；服务端使用每维度独立的私有随机源，不消耗世界随机刻的 RNG。
- **可安全关闭**：任一服务端预算或半径为 0 时自动停用广播，客户端保留原版本地拖尾，不会让烟雾消失。

**Distant Horizons / SSRD 兼容**
- 未安装 SSRD 且检测到 **Distant Horizons 3.4.1+** 时，可把相机远裁剪面至少提高到默认 **544 格**。
- 检测到 **SSRD 2.1.1** 时，由 SSRD 接管约 200000 格的远投影与 DH 深度，本模组不再修改投影。
- 不修改 DH 配置，也不把粒子写入 LOD 顶点缓冲；**不保证覆盖整个 DH LOD 半径**，Iris / 光影、雾与 GPU 远裁剪都会影响最终观感。

**适配与安装**
- **Minecraft 1.21.1 / NeoForge**；必需 Create `6.0.10.x` 与 Create Big Cannons `5.11.7.x`。
- 已核对 Create Big Cannons 5.11.7、CBC Military Supplement 3.0.7、CBC Advanced Technology 0.1.4c、CBC Neo Warfare 0.0.6v 中使用该粒子的拖尾；Shaolib Munitions 0.1.0 的虚拟弹道拖尾仍按原版近距显示。
- **必须同时安装在服务端和客户端**；单人游戏只需在客户端 `mods` 放入 jar，联机时服务端也必须安装。仅客户端不能让原版服务端发送追踪范围外的拖尾。
- 不处理曳光弹、黄色 tracer 光束、炮口焰、爆炸 / 烟幕、伤害、弹道、装填和声音；使用自定义粒子或渲染器的附属不在保证范围内。

**验证**
- **12 个单元测试全部通过**，Gradle 构建成功。
- 验证环境为 Minecraft 1.21.1、NeoForge 21.1.265、Create 6.0.10、CBC 5.11.7、Iris 1.8.14-beta.1、DH 3.4.1、SSRD 2.1.1；以隔离的存档副本启动到世界加载，日志显示模组 0.2.0 加载、DH 世界启动、SSRD 激活、玩家成功加入，`FATAL` 为 0、本模组混入错误为 0。
- **未实测**：游戏内开火后的远近景截图对比、Iris 光影下的最终画面、长时间齐射的 FPS 基准。粒子预算不承诺特定硬件上的帧率数字。

希望每一次开火都能看得更远、更清楚。感谢支持！

# 鸣谢

**模组制作：B 站 up 主 小鲨鱼工作室**
B 站主页：https://space.bilibili.com/1921189568
源码与问题追踪：https://github.com/sharkyworkshop/cbc-longershottrace

---

# v0.2.0 Changelog

**First public release.** This mod is **created by Bilibili uploader: Sharky Workshop (小鲨鱼工作室)** and makes CBC cannon smoke trails **visible at greater distances**. It **keeps trail lifetime and appearance unchanged by default**, and adds a particle budget plus batched transport for sustained, heavy fire to ease the frame-rate cost of many trails existing at once.

**Visibility at longer range**
- **Server-side broadcast**: captures the `TrailSmokeParticleData` used by CBC and addons and batches it to players within a configurable radius (default **512 blocks**), independent of entity-tracking distance or destination chunk loading.
- **Vanilla lifetime by default**: `trailLifetimeMultiplier` defaults to **1**, so smoke lifetime and fade timing match vanilla at the same position. You can raise it manually (1–32); by default trails do not stay alive longer.
- **Unchanged appearance**: clients still update and draw with CBC's `TrailSmokeParticle`. Particle class, texture, colour, alpha, scale, motion and fade code are untouched, and resource-pack overrides for `trail_smoke` still apply.

**Performance and stability**
- **Per-dimension particle budget**: at most **12,000** live trail particles by default. From **90%** of the cap, acceptance probability for new particles scales down with the remaining budget; at the cap new particles stop arriving while existing ones keep fading normally.
- **Burst control**: at most **2,000** particles per dimension per tick and up to **256** per batch. Each dimension uses a private server RNG and does not consume world random-tick RNG.
- **Safe opt-out**: if any server budget or the radius is 0, broadcasting disables itself and clients keep vanilla local trails — smoke does not simply disappear.

**Distant Horizons / SSRD compatibility**
- When **Distant Horizons 3.4.1+** is detected without SSRD, the camera far clip can be raised to at least the default **544 blocks**.
- When **SSRD 2.1.1** is detected, SSRD owns the roughly 200,000-block far projection and DH depth; this mod stops modifying the projection.
- DH settings and LOD vertex buffers are not modified. **Coverage of the entire DH LOD radius is not guaranteed**: Iris / shaders, fog and GPU far-plane culling all affect the final image.

**Compatibility and installation**
- **Minecraft 1.21.1 / NeoForge**; requires Create `6.0.10.x` and Create Big Cannons `5.11.7.x`.
- Checked with trails using this particle in Create Big Cannons 5.11.7, CBC Military Supplement 3.0.7, CBC Advanced Technology 0.1.4c and CBC Neo Warfare 0.0.6v. Shaolib Munitions 0.1.0 virtual-ballistics trails remain at vanilla close range.
- **Install on both server and client.** In singleplayer, put the jar in your client `mods` folder; in multiplayer the server must install it too. A client-only install cannot make an unmodified server send trails beyond tracking range.
- Tracers, yellow tracer beams, muzzle flashes, explosions / smoke screens, damage, ballistics, reloading and sounds are not handled. Addons using custom particles or renderers are outside the compatibility guarantee.

**Verification**
- **All 12 unit tests pass** and the Gradle build succeeds.
- Verification environment: Minecraft 1.21.1, NeoForge 21.1.265, Create 6.0.10, CBC 5.11.7, Iris 1.8.14-beta.1, DH 3.4.1, SSRD 2.1.1. A launch using an isolated copy of a save reached world load; logs showed mod 0.2.0 loading, the DH world starting, SSRD activating and a player joining, with `FATAL` count 0 and 0 mixin errors from this mod.
- **Not measured**: in-world before/after firing screenshots at range, final visuals under Iris shaders, or FPS benchmarks for long bursts. The particle budget does not promise a particular frame rate on any hardware.

Here's to every shot being visible farther and more clearly. Thank you for your support!

# Acknowledgements

**Mod created by Bilibili uploader: Sharky Workshop (小鲨鱼工作室)**
Bilibili: https://space.bilibili.com/1921189568
Source and issue tracker: https://github.com/sharkyworkshop/cbc-longershottrace
