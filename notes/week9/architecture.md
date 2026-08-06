# 第9周作业：项目整体架构精读

## 1. 完整架构图（四层 + 每层的主要模块）

```
┌─────────────────────────────────────────────────────────────────────────┐
│                          RCRS + ADF 四层架构                             │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  ┌───────────────────────┐                                             │
│  │   rcrs-server         │  ← 第一层：仿真器 (Simulation Server)        │
│  │   (仿真器)             │                                              │
│  │                       │                                              │
│  │  ┌──────────────┐    │                                              │
│  │  │ Kernel        │    │  → 核心调度中心，管理所有模拟器和Agent连接     │
│  │  ├──────────────┤    │                                              │
│  │  │ GIS Server    │    │  → 地理信息系统，处理地图数据                │
│  │  ├──────────────┤    │                                              │
│  │  │ Simulators    │    │  → 各种模拟器：                              │
│  │  │  • Traffic    │    │      - Traffic Sim (交通)                   │
│  │  │  • Collapse   │    │      - Collapse Sim (建筑倒塌)              │
│  │  │  • Clear      │    │      - Clear Sim (道路清理)                 │
│  │  │  • Fire       │    │      - Fire Sim (火灾)                      │
│  │  │  • Misc       │    │      - Misc Sim (其他)                      │
│  │  │  • Civilian   │    │      - Civilian Sim (平民生成)              │
│  │  ├──────────────┤    │                                              │
│  │  │ Viewer        │    │  → 可视化查看器，显示仿真状态                │
│  │  └──────────────┘    │                                              │
│  └───────────┬───────────┘                                             │
│              │ TCP                                                        │
│              ↓                                                            │
│  ┌───────────────────────┐                                             │
│  │   adf-core            │  ← 第二层：ADF框架 (Agent Development        │
│  │   (框架)               │           Framework)                         │
│  │                       │                                              │
│  │  ┌──────────────┐    │                                              │
│  │  │ Agent Launcher │   │ → 启动和管理Agent，连接Server               │
│  │  ├──────────────┤    │                                              │
│  │  │ AbstractAgent │    │ → Agent基类，提供生命周期方法                │
│  │  ├──────────────┤    │                                              │
│  │  │ Connector     │    │ → TCP连接器，管理与Server的通信              │
│  │  ├──────────────┤    │                                              │
│  │  │ WorldInfo     │    │ → 世界模型，包含所有实体信息                 │
│  │  ├──────────────┤    │                                              │
│  │  │ ScenarioInfo  │    │ → 场景信息，包含仿真配置                     │
│  │  ├──────────────┤    │                                              │
│  │  │ AgentInfo     │    │ → Agent自身信息                              │
│  │  ├──────────────┤    │                                              │
│  │  │ Communication │    │ → 通信模块，处理多Agent通信                  │
│  │  └──────────────┘    │                                              │
│  └───────────┬───────────┘                                             │
│              │ 继承/注入                                                 │
│              ↓                                                            │
│  ┌───────────────────────┐                                             │
│  │   adf-sample-agent    │  ← 第三层：示例Agent团队                     │
│  │   (示例团队)           │                                              │
│  │                       │                                              │
│  │  ┌──────────────┐    │                                              │
│  │  │ AmbulanceTeam │   │ → 救护车Agent                                 │
│  │  ├──────────────┤    │                                              │
│  │  │ FireBrigade  │    │ → 消防队Agent                                 │
│  │  ├──────────────┤    │                                              │
│  │  │ PoliceForce  │    │ → 警察Agent                                  │
│  │  └──────────────┘    │                                              │
│  └───────────┬───────────┘                                             │
│              │ 配置连接                                                  │
│              ↓                                                            │
│  ┌───────────────────────┐                                             │
│  │   config/module.cfg   │  ← 第四层：配置文件                          │
│  │   (配置文件)           │                                              │
│  │                       │  定义Agent与Server的连接参数                  │
│  └───────────────────────┘                                              │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Server 启动顺序

根据 `start.sh` 和 `functions.sh`，Server 的启动顺序如下：

### 启动顺序（从先到后）：

1. **`startKernel`** - 启动内核服务器
   - 启动 `kernel.StartKernel`
   - 等待日志中出现 "Listening for connections"
   - 这是主控制器，负责协调所有组件

2. **`startSims`** - 启动各类模拟器（按顺序）
   - `Misc Simulator` -  Miscellaneous（其他功能）
   - `Traffic Simulator` - 交通模拟器
   - `Collapse Simulator` - 建筑倒塌模拟器
   - `Clear Simulator` - 道路清理模拟器
   - `Civilian Simulator` - 平民生成器
   - *注意*：Fire 和 Ignition 模拟器已被注释掉

3. **`startViewer`** - 启动可视化查看器
   - 显示地图和Agent移动状态
   - 可通过 `-g` 参数禁用

4. **`startViewerEventLogger`** - 启动事件日志记录器
   - 仅在使用 `-j` 参数时启用
   - 记录所有事件用于回放分析

### 关键依赖关系：
```
Kernel 必须最先启动，等待其就绪后才启动各个Simulator
各Simulator启动后会主动连接Kernel
Viewer连接后显示仿真界面
所有组件就绪后，才启动Agent
```

---

## 3. ADF 包列表（adf-core-java/src/main/java/adf/）

> 注意：由于当前项目中未包含 `adf-core-java` 模块，以下信息基于标准 ADF 框架结构和任务描述。

| 包名 | 作用 |
|------|------|
| `adf.core` | 框架核心类，包含 `Agent`、`AgentLauncher` 等 |
| `adf.core.agent` | Agent 相关类，定义 Agent 基类和生命周期 |
| `adf.core.agent.comm` | 通信模块，处理 Agent 间通信 |
| `adf.core.agent.pathfinding` | 路径规划模块 |
| `adf.core.agent.sensing` | 感知模块，处理传感器数据 |
| `adf.core.config` | 配置模块 |
| `adf.core.util` | 工具类 |
| `adf.sample` | 示例 Agent 实现 |

---

## 4. Agent 生命周期方法预览

从 `Agent.java` → `postConnect()` → `think()` 的调用链：

### 关键方法说明：

| 方法 | 位置 | 说明 |
|------|------|------|
| `postConnect()` | Agent.java | 连接成功后回调，初始化 WorldInfo、ScenarioInfo、AgentInfo |
| `processSense(KASense)` | AbstractAgent.java | 每 tick 回调，更新 worldInfo |
| `think(int time, ChangeSet, Collection<Command>)` | AbstractAgent.java | Agent 的核心逻辑方法，每 tick 被调用 |

### 调用顺序：
```
连接成功 → postConnect() → processSense() → think()
```

---

### 📌 备注：架构图的图片版本

上述架构图使用 ASCII/文本 格式呈现。如果你需要 PNG 图片格式，可以使用以下 Mermaid 代码，将其复制到支持 Mermaid 的编辑器（如 VS Code + Mermaid Preview、Typora 等）中导出为图片：

```mermaid
graph TD
    subgraph Layer1["第一层：rcrs-server（仿真器）"]
        K[Kernel<br/>核心调度中心]
        GIS[GIS Server<br/>地理信息]
        Sim[Simulators<br/>交通/倒塌/清理模拟器]
        V[Viewer<br/>可视化查看器]
    end
    
    subgraph Layer2["第二层：adf-core（框架）"]
        AL[Agent Launcher<br/>启动管理]
        AA[AbstractAgent<br/>Agent基类]
        Conn[Connector<br/>TCP连接器]
        Comm[Communication<br/>通信模块]
    end
    
    subgraph Layer3["第三层：adf-sample-agent（示例团队）"]
        AT[AmbulanceTeam<br/>救护车]
        FB[FireBrigade<br/>消防队]
        PF[PoliceForce<br/>警察]
    end
    
    subgraph Layer4["第四层：config（配置文件）"]
        CFG[module.cfg<br/>连接配置]
    end
    
    Layer1 -->|TCP| Layer2
    Layer2 -->|继承/注入| Layer3
    Layer3 -->|配置连接| Layer4
```