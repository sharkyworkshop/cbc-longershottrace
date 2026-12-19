# 兼容性记录

以下结论来自对实际发布 jar 的类文件检查、CBC 5.11.7+mc.1.21.1 官方对应 tag 的源码，以及反编译的附属字节码。没有修改或重新分发这些模组。

## 捕获点为什么有效

1. CBC `AbstractBigCannonProjectile.tick()`（以及自动炮、附属的同类 tick）在 `level.isClientSide || level.hasChunk(pos)` 分支内调用 `level.addAlwaysVisibleParticle(new TrailSmokeParticleData(lifetime), true, ...)`。该调用在逻辑服务端也会执行，但 `ServerLevel` 没有覆写 `addAlwaysVisibleParticle`，继承的 `Level` 方法为空，所以原来服务端的调用被丢弃。
2. 本模组在 `Level.addAlwaysVisibleParticle(ParticleOptions,boolean,double×3,double×3)` 入口，当 `this instanceof ServerLevel` 且参数为 `TrailSmokeParticleData` 时，把原始位置、速度、寿命交给 `TrailBroadcaster` 并取消原来的空调用。
3. 客户端在 `ClientLevel.tickNonPassenger` 中实体 `tick()` 周围置位 `TrailSourceContext`。仅当服务端通过 `TrailStatusPayload` 声明广播已启用，且当前实体属于 `AbstractCannonProjectile` 家族时，`ClientLevel.addAlwaysVisibleParticle` 才丢弃该窗口内的 CBC 拖尾粒子；禁用配置的服务器会发送 false，客户端保留本地原版拖尾。
4. 批量包在客户端主线程解码后直接调用 `Minecraft.getInstance().particleEngine.createParticle(new TrailSmokeParticleData(lifetime), ...)`，绕过本地抑制且不要求实体/区块存在。粒子本身没有改动。
5. `ClientLevel` 的原始 8 参数 `addAlwaysVisibleParticle` 不会收到我们的网络粒子，因此即使包处理器在下一 tick 前运行也不会被抑制。

## 已确认使用 CBC 拖尾粒子的组件

对验证环境中的模组 jar 做了常量池扫描，并用反编译源码核对调用上下文：

| 模组 | 版本 | 调用位置（节选） | 处理结果 |
|---|---|---|---|
| Create Big Cannons | 5.11.7 | `AbstractBigCannonProjectile.tick`、`AbstractAutocannonProjectile.tick` | 大炮/自动炮原版拖尾全部捕获 |
| CBC Military Supplement | 3.0.7 | `AbstractDualCannonProjectile.tick`、`CBCMSClientHandlers.addTrailFromServer`、`AbstractRackedRocketProjectile`、`AbstractDualRackedRocketProjectile`、`AbstractRackedLoiteringRocketProjectile` | 弹体 tick 中的调用被捕获并套用广播/预算 |
| CBC Advanced Technology | 0.1.4c | `AbstractHeavyAutocannonProjectile.tick`、`AbstractRocket.tick`、`AbstractMediumRocket.tick` | 被捕获；燃料火箭的 `CannonSmokeParticleData` 火焰不处理 |
| CBC Neo Warfare | 0.0.6v | `AbstractMediumcannonProjectile.tick`、`SmokeDischargerProjectile.tick` | 被捕获；仍生成原版烟雾粒子 |
| Shaolib Munitions | 0.1.0 | `CbcMunitionClientEffects.emitTrailSmoke`（客户端虚拟弹道） | 没有服务端实体 tick 对应调用；不抑制、不延长、不远距广播，原版近距显示保持 |

对 `CBC Equally Opposite 0.1.3`、`CBC Compact Mount 1.2.2`、`CBC Terminal Ballistics 0.3.5`、`CBC Enhanced Shells`、`Create: The Air War` 的反编译未发现以 `TrailSmokeParticleData` 表达其核心拖尾；它们仍可改变弹体行为，但本模组不修改这些逻辑，也不对其自定义粒子/渲染器提供延长。

## 已知重叠与边界

- **CBC Military Supplement 自有网络包。** 该附属的 `AbstractDualCannonProjectile` 除弹体 tick 外，还会每 5 tick 用 `ClientboundCBCMSTrailPacket` 向玩家发送额外的 `TrailSmokeParticleData(320)`（客户端在包处理器中生成、不在实体 tick 窗口内）。本模组不拦截该第三方包，因此该弹种的拖尾可能同时包含附属原包与我们的广播包，密度略高；样式与颜色仍由同一 CBC 粒子决定。若未来需要精确去重，应增加可选的 CBCMS 混入模块，而不是取消它的全部原版粒子。
- **只捕获 `addAlwaysVisibleParticle(..., true, ...)` 的 8 参数重载。** 目标 CBC 与附属均使用该重载；7 参数重载或直接调用 `addParticle` 的自定义特效不在范围内。
- **服务端来源。** 只在逻辑服务端实体 tick 中实际发出的拖尾会被延长/远播；纯客户端渲染器生成的拖尾继续按原版逻辑显示。
- **预算先到先得。** 高负载时，已经在预算内的粒子保留，新粒子的接收概率下降。这样可避免卡顿尖峰，代价是拖尾变稀而不是缩短已有拖尾。
- **服务器追帧。** 服务端预算按游戏 tick 计时；客户端另有按实际收到寿命计数的硬上限，因此服务端补发多个 tick 的包时不会让客户端实际存活粒子超过 `maxLiveTrailParticles`。服务端随机接收判定使用每维度私有随机源，不消耗 `ServerLevel.random`。
- **默认寿命不变。** 默认 `trailLifetimeMultiplier=1`，不改变 CBC 的存留时间；广播只是在更远处重建同样的粒子。只有手动提高倍率后寿命才会变长：CBC 的 `TrailSmokeParticle` 固定从 `lifetime - 60` 开始淡出，因此提高倍率时淡出时刻后移，整体可见时长不与倍率严格成线性比例。
- **Distant Horizons 3.4.1 与 SSRD 2.1.1。** DH 3.4.1 元数据声明与 SSRD < 1.8.6 不兼容，与 SSRD 2.1.x 搭配时应使用 2.1.0 及以上。SSRD 2.1.1 的 `GameRendererProjMixin` 在 `getProjectionMatrix` 返回时把远平面扩到约 200000，并用 `DHRenderUtilProjMixin` 对齐 DH 深度。本模组检测到 `ssrd` 已加载时跳过自己的 `getDepthFar` 修改，直接沿用 SSRD 的投影；未安装 SSRD 时才按 `distantHorizonsFarClipBlocks` 扩展。DH 的雾、LOD 过渡、光影与深度方向仍不在本模组控制内。
- **版本。** 编译目标为 Minecraft 1.21.1、NeoForge 21.1.265、Create 6.0.10、CBC 5.11.7，运行兼容目标为 Distant Horizons 3.4.1 / SSRD 2.1.1。其他版本未做运行时验证；CBC 的内部包/方法若变更，混入目标可能失配。
