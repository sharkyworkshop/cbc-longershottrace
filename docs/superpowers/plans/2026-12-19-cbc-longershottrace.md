# CBC Longer Shot Trace Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use subagent-driven-development (recommended) or executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 Minecraft 1.21.1 / NeoForge 上构建一个服务端广播、客户端原版粒子绘制的拖尾延长与优化模组，并发布到 GitHub。

**Architecture:** 服务端混入 `Level.addAlwaysVisibleParticle` 捕获 CBC 的 `TrailSmokeParticleData`，经每维度预算与批处理后通过自定义 payload 广播；客户端抑制实体 tick 中的本地同一来源并在收到 payload 时直接创建原版粒子。另用客户端 `GameRenderer.getDepthFar` 混入在 DH 存在时扩大远裁剪面。

**Tech Stack:** Java 21、Gradle 8.12、NeoForge ModDev 2.0.143、Mixin、NeoForge custom payload、JUnit 5。

**Spec:** `docs/superpowers/specs/2026-12-19-cbc-longershottrace-design.md`

## Global Constraints

- Minecraft `1.21.1`、NeoForge `21.1.265`、Create `6.0.10`、Create Big Cannons `5.11.7`。实际实例的启动元数据与日志确认加载器为 21.1.265；初稿依据邻居工程的 21.1.248，已在构建前更正。
- 默认 `trailLifetimeMultiplier=4`、`broadcastRadiusBlocks=512`、`maxLiveTrailParticles=12000`、`maxTrailParticlesPerTick=2000`。
- 默认客户端 `distantHorizonsFarClipBlocks=544`。
- 不修改 `TrailSmokeParticle` 的贴图、颜色、透明度、缩放、运动或淡出代码。
- 不提交第三方 jar、整合包、运行目录、构建目录或访问令牌。
- 所有生产代码先在缺少该行为时失败的测试后实现；每个任务完成时构建/测试必须通过。

## Review Focus

- 服务端收不到实体追踪的远处弹体仍必须广播；客户端在实体 tick 外收到 payload 时不能被本地抑制逻辑误删。
- 粒子预算在大量粒子同时到期、服务器 tick 跳变和寿命被夹到环形表上限时必须仍不超预算、不影响其他维度。
- 广播半径设为 0、预算设为 0、客户端远裁剪设为 0 时必须是明确的关闭语义，不崩溃、不除零。
- 非有限坐标/速度与异常大的寿命/包计数必须被拒绝或夹紧，不能造成崩溃或超大分配。
- 不支持的自定义拖尾不能被静默替换；README 必须写清覆盖范围、双端安装要求和 DH 远裁剪限制。

---

### Task 1: 纯 Java 预算器与测试

**Files:**
- Create: `src/main/java/com/sharky/longershottrace/trail/TrailBudget.java`
- Test: `src/test/java/com/sharky/longershottrace/trail/TrailBudgetTest.java`

**Interfaces:**
- Produces: `TrailBudget(int ringSize, int maxLive, int maxPerTick)`, `void beginTick(long tick)`, `boolean tryAccept(int lifetime, double roll)`, `int liveCount()`, `int sentThisTick()`.

- [ ] 写失败测试：初始容量内必接收且 `live==10`、超出预算拒绝、每 tick 上限拒绝、`T + lifetime + 1` 到期后恢复容量、`maxLive=100` 时剩余 5 的接收概率为 0.5（0.7 拒绝、0.4 接收）、寿命夹到 `ringSize-2`、tick 大跳变清空。
- [ ] 运行 `./gradlew test --tests '*TrailBudgetTest'`，确认编译失败/测试失败（类尚不存在）。
- [ ] 实现 `TrailBudget`：10% 软阈值 `probability=min(1,(maxLive-live)/max(1,maxLive*0.1))`，环形到期表，单调 tick 处理。
- [ ] 重跑测试至全部通过。
- [ ] 提交 `feat: add adaptive trail particle budget`。

### Task 2: 配置、payload 与常量

**Files:**
- Create: `build.gradle`, `gradle.properties`, `settings.gradle`, gradle wrapper files, `src/main/resources/META-INF/neoforge.mods.toml`, `src/main/resources/cbc_longershottrace.mixins.json`
- Create: `src/main/java/com/sharky/longershottrace/LongerShotTrace.java`
- Create: `src/main/java/com/sharky/longershottrace/TrailServerConfig.java`, `TrailClientConfig.java`
- Create: `src/main/java/com/sharky/longershottrace/network/TrailPoint.java`, `TrailBatchPayload.java`
- Test: `src/test/java/com/sharky/longershottrace/network/TrailPayloadValidationTest.java`

**Interfaces:**
- Produces: `MOD_ID="cbc_longershottrace"`；服务端配置 getter 静态字段；`TrailPoint(double x,double y,double z,float vx,float vy,float vz,int lifetime)`；`TrailBatchPayload(List<TrailPoint> points, int batchSize)` 的 `chunked`、`validate`、`STREAM_CODEC`、`TYPE`；`LongerShotTrace.registerPayloads(RegisterPayloadHandlersEvent)`。

- [ ] 写失败测试：`TrailPoint` 接受有限值并拒绝 NaN/Infinity；负寿命/零寿命夹为 1；`chunked` 将 513 个点拆成 256+256+1。
- [ ] 运行测试确认失败。
- [ ] 添加 Gradle 工程、模组元数据与配置定义；payload codec 使用 varint 计数（读入上限 1024）、3×double、3×float、varint 寿命；`TrailBatchPayload.MAX_BATCH_POINTS=256`，`chunked` 不可变拷贝。
- [ ] 重跑测试至全部通过。
- [ ] 提交 `feat: add forge scaffold, config and trail payload`。

### Task 3: 服务端广播器与事件

**Files:**
- Create: `src/main/java/com/sharky/longershottrace/server/TrailBroadcaster.java`
- Create: `src/main/java/com/sharky/longershottrace/server/TrailEvents.java`
- Create: `src/main/java/com/sharky/longershottrace/mixin/LevelMixin.java`
- Create: `src/main/java/com/sharky/longershottrace/compat/DistantHorizonsCompat.java`

**Interfaces:**
- Consumes: `TrailBudget`、`TrailPoint`、`TrailBatchPayload`、配置 getter。
- Produces: `TrailBroadcaster.enqueue(ServerLevel, TrailSmokeParticleData, double x,double y,double z,double vx,double vy,double vz)`、`flush(ServerLevel)`、`forget(ServerLevel)`；`LevelMixin` 在 HEAD 捕获并 cancel。

- [ ] 添加编解码与混入的可编译实现：每维度 `LevelState` 含预算、待发列表和 `Arrays.asList(players())` 半径过滤；tick 末尾按 `MAX_BATCH_POINTS` 分批用 `PacketDistributor.sendToPlayer` 发送；`LevelTickEvent.Post` 刷新，`LevelEvent.Unload`/服务器停止时清理。
- [ ] 运行 `./gradlew compileJava`，确认混入目标签名与 NeoForge API 编译通过。
- [ ] 提交 `feat: broadcast captured cannon trails beyond entity tracking range`。

### Task 4: 客户端本地抑制、粒子注入与远裁剪

**Files:**
- Create: `src/main/java/com/sharky/longershottrace/client/TrailSourceContext.java`
- Create: `src/main/java/com/sharky/longershottrace/client/ClientTrailReceiver.java`
- Create: `src/main/java/com/sharky/longershottrace/client/ClientLevelMixin.java`
- Create: `src/main/java/com/sharky/longershottrace/client/GameRendererMixin.java`
- Modify: `src/main/java/com/sharky/longershottrace/network/TrailBatchPayload.java`（客户端安全分发）

**Interfaces:**
- Consumes: `TrailBatchPayload`、`TrailPoint`、`TrailClientConfig`、`DistantHorizonsCompat.isLoaded()`。
- Produces: 客户端收到 payload 后循环 `Minecraft.getInstance().particleEngine.createParticle(new TrailSmokeParticleData(p.lifetime()), x,y,z,vx,vy,vz)`；`ClientLevelMixin` 只在 `TrailSourceContext.active` 时取消实体 tick 本地拖尾并向 `Entity.tick()` 注入上下文；`GameRendererMixin` 在 DH 已加载且配置 >0 时提高 `getDepthFar` 返回值。

- [ ] 实现并编译：`ClientTrailReceiver.receive(TrailBatchPayload)` 逐点复核有限值并把寿命夹到 1–20000；`ClientLevelMixin` 的 `@Redirect` 用 try/finally 包住 `Entity.tick()`；`@Inject` 取消 8 参数 `addAlwaysVisibleParticle` 中的 `TrailSmokeParticleData`。
- [ ] 运行 `./gradlew compileJava` 通过。
- [ ] 提交 `feat: render long-range trails client-side with vanilla particles and DH far clip`。

### Task 5: 资源、文档与安装说明

**Files:**
- Create: `src/main/resources/assets/cbc_longershottrace/lang/en_us.json`, `zh_cn.json`（可选但保留项目完整）
- Create: `README.md`, `LICENSE`, `docs/COMPATIBILITY.md`
- Modify: `src/main/resources/META-INF/neoforge.mods.toml`（完整依赖、可选 DH）

**Interfaces:**
- 交付用户可读的安装、配置、覆盖列表、限制与构建命令。

- [ ] README（中文，含英文摘要）说明：拖尾样式不改；服务端+客户端安装；默认倍率/半径/预算；DH 远裁剪调节；已核对附属清单；未覆盖的 tracer 和自定义粒子；开发构建命令与需要下载的依赖。
- [ ] 写 `docs/COMPATIBILITY.md`，记录源码依据的类与调用链、每个附属的 `TrailSmokeParticleData` 调用情况及 CBCMS 自有广播包的已知重叠现象。
- [ ] 添加 MIT LICENSE（Sharky / sharkyworkshop，2026）。
- [ ] 提交 `docs: document installation, compatibility, and limits`。

### Task 6: 全量验证、实机混入检查与 GitHub 发布

**Files:**
- Modify: 视验证结果修复源码与测试。
- Not committed: 本地整合包中的安装 jar（除非单独说明）。

- [ ] 运行 `./gradlew clean test build`，检查测试数、0 失败、jar 生成。
- [ ] 将产物复制为 ASCII 名称并检查 jar 内包含 classes、mixin 配置、mods.toml、README/lang。
- [ ] 在可用的情况下以整合包环境启动客户端到标题界面并检查 `logs/latest.log` 中本模组混入无注入失败；如无法安全启动，明确报告仅完成编译/单元测试，不声称实机渲染验证。
- [ ] 创建 GitHub 公共仓库 `sharkyworkshop/cbc-longershottrace`，推送 `main`，核实远端文件与提交、创建 release/tag 可选。
- [ ] 面向用户报告：仓库链接、构建产物、验证证据、未验证项和已知限制。
