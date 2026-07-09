# CodeReading4：异常处理与日志

## 问题 1：Agent.java:184 的 try-catch 为什么要包整段 think()？如果不 catch 会怎样？

### 1.1 代码片段回顾

`Agent.java:184-188`：

`java try { think(); } catch (Exception e) { e.printStackTrace(); }`

### 1.2 为什么要包整段 think()？

`think()` 是 Agent 的核心决策方法，包含"感知→思考→行动"的整套逻辑，内部会调用消息接收、路径规划、命令下发等多个子方法。把整段 think() 包在 try-catch 中，有以下几个目的：

1. **保证 Agent 主循环不被中断**：Agent 在仿真循环里被反复调度，若 think() 中任一子步骤抛出未捕获异常，异常会沿调用栈向上传播，最终导致 Agent 线程退出，整个救援智能体就此"死掉"。包住整段相当于一道"兜底防线"，确保即使本周期思考出错，下一周期仍能继续运行。

2. **隔离故障影响面**：单个 Agent 的异常不应波及整个仿真平台。Agent 的 think() 由上层调度器调用，若不 catch，异常会冒泡到调度器，可能影响其他 Agent 或整个仿真时钟。

3. **快速定位而非静默吞掉**：`e.printStackTrace()` 把堆栈打到标准错误流，虽然是最简单的处理方式，但至少保留了现场。在工业代码里，更推荐改成 `LOGGER.error("think error", e)`，把堆栈写入日志文件，便于事后排查。

### 1.3 如果不 catch 会怎样？

- **异常向上传播**：Java 异常处理遵循"抛出 → 匹配 → 处理"流程。若当前方法不捕获，JVM 会沿调用栈逐层向上查找匹配的 catch 块。若整条调用链都没有 catch，该线程会被 JVM 终止，并输出栈跟踪。
- **Agent 线程退出**：Agent 通常运行在独立线程中（参见 `AgentLauncher.java:112-117` 的 `thread.join()` 与 `InterruptedException` 处理），线程未捕获异常会直接终止，Agent 不再参与后续仿真。
- **仿真不一致**：如果 Agent 半途死亡，它所负责的救援任务（灭火、搜救、清障）会停滞，导致整个仿真结果不可信。
- **排查困难**：如果异常信息只输出到 stderr 而没有进入日志体系，运维人员很难在事后从日志文件中回溯。

### 1.4 改进建议

- 将 `e.printStackTrace()` 替换为 `LOGGER.error("Agent think() failed", e)`，统一日志输出。
- 对可恢复异常（如消息解析失败）做精细化 catch，对不可恢复异常仍向上抛出。
- 参考"throw early, catch late"原则：在 think() 内部尽早抛出明确异常，在最外层统一处理。

### 1.5 与 throws 声明的对比

`AgentLauncher.java:32-34` 使用 `throws` 在方法签名上声明多个受检异常，这是一种"延迟处理"策略——把异常责任上推给调用方。而 `Agent.java:184` 的 try-catch 则是"就地处理"策略。两者体现了 Java 异常处理的两种风格：

| 风格 | 代表代码 | 适用场景 |
| --- | --- | --- |
| 就地 try-catch | `Agent.java:184` | 主循环、线程入口，必须保证不退出 |
| throws 上抛 | `AgentLauncher.java:32-34` | 启动初始化阶段，失败即终止 |
| try-join-catch | `AgentLauncher.java:112-117` | 等待线程结束，处理中断 |

---

## 问题 2：项目中为什么各处都打日志？日志的 4 个级别分别对应什么场景？

### 2.1 为什么各处都打日志？

1. **运行时不可复现性**：仿真平台是多线程、多智能体并发运行的，出问题时往往无法用调试器单步重现。日志是事后回溯的唯一线索。

2. **分布式协作诊断**：Agent 之间通过消息通信，某个 Agent 的异常可能源于上游 Agent 发来的错误数据。分散在各处的日志可以拼接出完整的消息流与状态流。

3. **性能与行为分析**：通过 LOG.debug 输出每一步的关键状态（如听到的消息、选择的目标），可以复盘 Agent 的决策路径，便于调参与算法改进。

4. **生产可观测性**：相比于 `System.out.println`，日志框架支持级别控制、文件滚动、格式化、异步写入，适合长时间运行的仿真与部署。

参见 `SampleFireBrigade.java:25` 的 `Logger.getLogger(SampleFireBrigade.class)` 和 `SampleSearch.java:42` 的 `DefaultLogger.getLogger(agentInfo.me())`，项目为每个核心类都配了独立 Logger，便于按类名过滤日志。

### 2.2 4 个级别对应场景

| 级别 | 适用场景 | 项目示例 | 是否生产开启 |
| --- | --- | --- | --- |
| **DEBUG** | 详细的调试信息，开发期打开、生产期关闭。用于输出每一步的中间状态、消息内容、决策依据 | `SampleFireBrigade.java:53` `LOG.debug("Heard " + next)` —— 输出收到的每条消息 | 通常关闭 |
| **INFO** | 关键业务节点，正常运行的里程碑事件，生产期常开。如启动、连接成功、周期开始、任务完成 | Agent 启动、模块加载完成、配置读取成功 | 常开 |
| **WARN** | 可恢复的异常或潜在风险，程序仍能继续但需要关注。如配置格式不规范、重试、降级 | 配置行格式不规范被跳过、消息超时但已重试 | 常开 |
| **ERROR** | 不可恢复的错误，影响业务功能，需要立即处理。如文件不存在、I/O 异常、关键依赖失败 | think() 抛出异常、配置文件缺失、连接中断 | 常开 + 告警 |

### 2.3 级别使用原则

- **不要用 ERROR 记录可恢复问题**：否则会污染告警，导致真正的严重问题被淹没。
- **不要用 DEBUG 记录关键节点**：生产环境通常关闭 DEBUG，关键信息应放 INFO。
- **不要"生吞异常"**：catch 后只打 `e.getMessage()` 而不打堆栈，是常见的反模式。应使用 `LOGGER.error("msg", e)` 保留完整堆栈。
- **避免在日志中输出敏感信息**：如用户数据、密钥等。

### 2.4 与异常处理的配合

- 异常被 catch 后，至少应记录一条 ERROR 或 WARN 日志，附带异常对象，便于回溯。
- 日志不能替代异常处理：日志只是"记录"，程序的控制流仍需要通过 return / throw / 降级等手段恢复正常状态。
- 在 `Agent.java:184` 的 catch 块中，`e.printStackTrace()` 实际上就是一种简陋的"日志"，但它输出到 stderr 而非日志文件，且无法按级别过滤，因此应替换为 `LOGGER.error(...)`。

### 2.5 日志框架的选择

项目同时出现了两种 Logger 获取方式：

`java // 方式一：Log4j 原生 Logger Logger.getLogger(SampleFireBrigade.class) // 方式二：项目封装的 DefaultLogger DefaultLogger.getLogger(agentInfo.me())`

`DefaultLogger` 可能是对 Log4j 的二次封装，支持按 Agent 实例区分日志输出（如每个 Agent 一个独立日志文件），便于在多 Agent 仿真中定位某个 Agent 的行为。
