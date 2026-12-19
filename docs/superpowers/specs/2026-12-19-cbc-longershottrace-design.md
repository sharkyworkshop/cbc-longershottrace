# CBC Longer Shot Trace — 设计说明

**日期：** 2026-12-19  
**目标实例：** `小鲨鱼航空学整合包v1.3.3`（Minecraft 1.21.1 / NeoForge 21.1.265 / Create 6.0.10 / Create Big Cannons 5.11.7）

## 目标

让 CBC 及其附属发射的炮弹烟雾拖尾持续更久、在更大的空间范围内可见，并在 Distant Horizons 已经绘制的远景地形上仍然显示；不替换拖尾的贴图、颜色、透明度、尺寸、随机偏移或物理更新。重火力齐射时自动限制同时存活的拖尾粒子数量，避免帧数随开火次数不断下降。

## 非目标

- 不改变炮弹伤害、弹道、装填、爆炸、声音、炮口焰或弹体本身的渲染。
- 不延长“曳光弹”的发光贴图，也不改变自动炮/重炮的 tracer 光束；本模组处理的是 CBC 的 `TrailSmokeParticleData` 烟雾拖尾。
- 不承诺对不使用 CBC 拖尾粒子的完全自定义渲染器生效，也不承诺在超出显卡远裁剪面的整个 LOD 半径上显示。
- 不改动 Distant Horizons 的 LOD 数据或渲染设置。

## 事实依据

- CBC、CBC Military Supplement、CBC Advanced Technology、CBC Neo Warfare 及 Shaolib 的兼容层都会以 `TrailSmokeParticleData` 生成烟雾拖尾；前三类附属在弹体的服务端与客户端 `tick()` 中同时调用 `Level.addAlwaysVisibleParticle`，但服务端的 `ServerLevel` 并未覆写该方法，因此原版只由附近客户端模拟弹体时本地生成粒子。
- `ClientLevel.addAlwaysVisibleParticle(..., true, ...)` 最终调用 `LevelRenderer.addParticleInternal` 的 `overrideLimiter=true` 分支，绕过 32 格距离和粒子等级限制；`ParticleEngine` 只做视锥和年龄淘汰，不做距离裁剪。真正限制远距显示的是“客户端必须有该弹体才能 tick 出粒子”和相机远裁剪面。
- `TrailSmokeParticle` 在寿命最后 60 tick 淡出；粒子使用烘焙贴图集。修改寿命不会更换粒子类、贴图、缩放、颜色或透明度数值，但会把淡出开始时间推迟到新的 `lifetime - 60`，因此可见时长不是严格随倍率线性增长，短寿命拖尾会以更高密度维持更久。
- Distant Horizons 3.4.1 在方块渲染阶段绘制 LOD，不接管 `ParticleEngine`。更新到 3.4.1 后仍不直接修改 `GameRenderer.getDepthFar()`；整合包内的 Separate Sable Render Distance（SSRD）2.1.1 会通过 `GameRenderer.getProjectionMatrix` 把远平面扩到约 200000，并自行处理 DH 深度。本模组检测到 SSRD 时让出远裁剪控制，避免重复修改。

## 选定方案

1. **服务端捕获并广播**：在 `Level.addAlwaysVisibleParticle` 入口识别 `TrailSmokeParticleData`。仅服务端把粒子位置、初速度、原始寿命写入按维度维护的待发队列，在每 tick 末尾合并为批量网络包，发给广播半径内的玩家。无需客户端持有实体或加载目标区块。
2. **客户端替换本地来源**：在 `ClientLevel.tickNonPassenger` 包裹实体 tick，且仅当服务端通过登录状态包声明“广播已启用”时，才抑制 `AbstractCannonProjectile` 家族实体 tick 中本地生成的 CBC 拖尾；网络包直接调用 `ParticleEngine.createParticle` 注入同样的 `TrailSmokeParticleData`。服务端配置为关闭时状态包为 false，客户端保留原版本地拖尾。粒子仍由原版 `TrailSmokeParticle` 与 `ParticleEngine` 更新、剔除和绘制。
3. **只改寿命**：服务端在广播前把寿命乘以 `trailLifetimeMultiplier`（默认 4，范围 1–32）。贴图、缩放、颜色、透明度数值、淡出代码和运动代码均不改；由于 CBC 固定以最后 60 tick 淡出，淡出起始时间随寿命延后，这是延长寿命的必然结果，已在 README 明示。
4. **预算式优化**：每维度维护一个环形到期表，记录已接收拖尾粒子的存活数。存活数达到 `maxLiveTrailParticles * 90%` 后线性降低接收概率，达到预算上限时不再接收；软阈值以下不抽取随机数，且每个维度使用私有随机源，不消耗世界随机刻的 RNG。另有 `maxTrailParticlesPerTick` 上限和批量打包。客户端按收到的寿命维护另一份硬上限计数，服务端追帧时也限制实际存活粒子数。服务端入队前丢弃非有限或转 float 后溢出的输入。
5. **Distant Horizons 3.4.1 / SSRD 2.1.1 尽力兼容**：若 SSRD 已加载，本模组不改远裁剪，由 SSRD 的约 200000 远平面和 DH 深度接管；否则在检测到 `distanthorizons` 已加载时，把 `GameRenderer.getDepthFar()` 至少提升到客户端 `distantHorizonsFarClipBlocks`（默认 544，范围 0–8192，0 关闭）。默认广播半径 512 在低视距且无 SSRD 时也不会被提前裁掉；需要更远时提高服务端广播半径与客户端远裁剪值（或使用 SSRD）。是否被 LOD 地形正确遮挡取决于 DH/Iris 的深度组合，不对所有光影组合作保证。

## 覆盖范围

trait 捕获发生在原版 `Level.addAlwaysVisibleParticle` 这一共同出口，因此凡是在服务端弹体 tick 中调用它并传入 `TrailSmokeParticleData` 的 CBC 附属都会自动受益，包括整合包内实测调用该粒子的：

- Create Big Cannons 5.11.7（大炮、自动炮）
- CBC Military Supplement 3.0.7（双联炮、鱼雷、机架火箭等）
- CBC Advanced Technology 0.1.4c（重自动炮、火箭巢）
- CBC Neo Warfare 0.0.6v（中型炮、烟雾发射器）

Shaolib 的客户端虚拟弹体拖尾仍按原版显示，不会因抑制本地实体拖尾而消失。其他只使用自定义粒子或自定义渲染器的附属不在保证范围内。

## 兼容性与限制

- 服务端与客户端都安装本模组；单人游戏自动满足。
- 依赖版本锁定在整合包的 NeoForge 1.21.1 / Create 6.0.10 / CBC 5.11.7 系列。其他 CBC 5.11.x 未验证。
- 子弹/炮弹必须由服务端 tick 且在区块已加载时正常发出拖尾；已经命中或落地后不再产生新粒子，与原版一致。
- 粒子仍受原版 16,384/渲染层队列上限、视锥、相机远裁剪面和 GPU 能力约束。DH 远裁剪扩展只延长投影远平面，不创建区块或实体。
- 默认寿命倍率 4 将大炮短拖尾从约 5 秒延至约 20 秒；长拖尾的原始寿命同样按倍率放大。粒子预算触发后新粒子的接收概率降低，拖尾会更稀疏，这是有意的性能保护。

## 配置

服务端 `config/cbc_longershottrace-server.toml`：

| 键 | 默认 | 范围 | 含义 |
|---|---:|---:|---|
| `trailLifetimeMultiplier` | 4 | 1–32 | 拖尾寿命倍率 |
| `broadcastRadiusBlocks` | 512 | 0–4096 | 广播半径；0 关闭延长与广播并通知客户端恢复本地原版拖尾 |
| `maxLiveTrailParticles` | 12000 | 0–65535 | 服务端调度预算与客户端硬性存活上限 |
| `maxTrailParticlesPerTick` | 2000 | 0–65535 | 每维度每 tick 最多接收的粒子数 |

客户端 `config/cbc_longershottrace-client.toml`：

| 键 | 默认 | 范围 | 含义 |
|---|---:|---:|---|
| `distantHorizonsFarClipBlocks` | 544 | 0–8192 | 无 SSRD 且 DH 存在时的最小相机远裁剪距离；0 关闭扩展 |

## 验证方式

- 纯 Java 单元测试证明预算的寿命到期、阈值节流、每 tick 上限、软阈值外不消耗随机数、寿命限幅、输入校验与分批。
- `./gradlew build` 证明在真实 NeoForge 21.1.265 / CBC 5.11.7 / Create 6.0.10 编译类路径下构建成功并生成可安装 jar。
- 在整合包环境中启动并检查混入应用日志，条件允许时进行实机开火观察。
- 不在仓库中提交整合包、第三方 jar 或私有日志。
