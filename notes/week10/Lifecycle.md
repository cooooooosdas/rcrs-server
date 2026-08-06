# 第10周作业：Agent 生命周期精读

> **⚠️ 注意**：当前项目 `rcrs-server` 仅包含仿真器端代码，不包含 `adf-core-java` 模块中的 `AgentLauncher.java`。以下分析基于 `rcrs-server` 源码（`LaunchComponents.java`、`ComponentLauncher.java`、`AbstractAgent.java`、`WorkerThread.java`）和标准 RCRS 架构。

## 1. Agent 从 main() 到 think() 的完整调用链

```
rescuecore2.LaunchComponents.main(String[] args)
  │
  ↓ 解析命令行参数（-h hostname, -p port, -c config, classname）
  │
TCPComponentLauncher / ComponentLauncher
  │
  ↓ connect(component) → 创建 TCP 连接
  │
AbstractAgent.connect(Connection, RequestIDGenerator, Config)
  │
  ↓ 发送 AKConnect 请求，等待 KAConnectOK
  │
AbstractComponent.postConnect(Connection, Collection<Entity>, Config)
  │
  ↓ 子类 postConnect() 回调
  │   ├─ 初始化 WorldModel
  │   ├─ 缓存实体列表
  │   └─ 初始化索引
  │
MessageListener.messageReceived() → KASense 消息到达
  │
  ↓ processor.push(msg)
  │
MessageProcessor.work() → queue.take() → processMessage()
  │
  ├─ 提取 entityID
  ├─ processSense(KASense)
  │   ├─ model.merge(changeSet)
  │   ├─ 获取 heard messages
  │   └─ think(time, changes, heard)
  │
  ↓ think(int time, ChangeSet, Collection<Command>)
      ├─ 第 1 tick：初始化通信模块
      ├─ 订阅频道
      └─ 业务逻辑（子类实现）
```

### 源码对应：

| 步骤 | 源文件 | 关键方法 |
|------|--------|----------|
| 启动入口 | `LaunchComponents.java` | `main()`, `connect()` |
| 连接器 | `TCPComponentLauncher.java` | `makeConnection()` |
| Agent基类 | `AbstractAgent.java` | `connect()`, `postConnect()`, `processSense()`, `think()` |
| 组件基类 | `AbstractComponent.java` | `postConnect()`, `MessageListener`, `MessageProcessor` |
| 线程 | `WorkerThread.java` | `run()`, `work()` |

---

## 2. 六种 Connector

> ⚠️ 由于当前项目中未包含 `adf-core-java` 模块，无法找到 `AgentLauncher.java` 源文件。

### 基于 rcrs-server 源码的分析：

在 `rcrs-server` 中，Agent 启动使用的是 `LaunchComponents.java`，它只使用 **1个** `TCPComponentLauncher` 来连接 Kernel：

```java
// LaunchComponents.java:53
ComponentLauncher launcher = new TCPComponentLauncher(host, port, config);
```

### ADF 框架推测：

根据任务描述，`AgentLauncher.initConnector()` 注册了 6 种 Connector。这应该是 ADF 框架的实现细节，可能包括：

| 序号 | Connector 类型 | 作用 |
|------|---------------|------|
| 1 | CommandConnector | 发送动作指令（Move, Rescue, Extinguish 等） |
| 2 | SenseConnector | 接收感知数据（KASense） |
| 3 | SpeakConnector | 发送/接收语音通信消息 |
| 4 | SubscribeConnector | 订阅通信频道 |
| 5 | ConnectConnector | 处理连接建立/断开 |
| 6 | UpdateConnector | 接收实体更新通知 |

> **需要实际查看 ADF 框架源码进行确认。**

---

## 3. postConnect() 和 think() 的调用顺序

### 结论：`postConnect()` 先于 `think()` 被调用

**源码证据（AbstractAgent.java 第145-156行）：**

```java
private void handleConnectOK(Connection c, KAConnectOK ok) {
    if (ok.getRequestID() == requestID) {
        c.removeConnectionListener(this);
        postConnect(c, ok.getAgentID(), ok.getEntities(), ok.getConfig());
        // ... 发送 ACK 确认
    }
}

protected void processSense(KASense sense) {
    model.merge(sense.getChangeSet());
    think(sense.getTime(), sense.getChangeSet(), heard);
}
```

**调用顺序**：
1. 连接成功后 → `handleConnectOK()` → `postConnect()`
2. 之后收到 KASense → `processSense()` → `think()`

**原因**：
- Agent 启动时，先与 Kernel 建立 TCP 连接并完成握手
- 握手成功后，Kernel 发送 `KAConnectOK` 消息，其中包含初始的实体列表
- 在接收到这个消息后，才能创建完整的 WorldModel
- `postConnect()` 方法负责初始化 Agent 所需要的基础数据
- 这些数据（WorldModel、AgentInfo等）是 `think()` 方法执行的前提条件
- 因此，`postConnect()` 必须在 `think()` 之前被调用

---

## 4. think() 内抛出异常的处理

### 结论：线程会终止，Agent 停止响应

**源码分析（来自 rcrs-server）：**

查看 `WorkerThread.java`（第42-58行）的 `run()` 方法：

```java
@Override
public void run() {
    setup();
    try {
        while (isRunning()) {
            try {
                running = work();
            }
            catch (InterruptedException e) {
                running = false;
            }
            // ⚠️ 没有 catch 其他异常！
        }
    }
    finally {
        cleanup();
    }
}
```

从 `AbstractComponent.java` 的 `MessageProcessor` 类（第186-215行）可以看出：

```java
@Override
public boolean work() throws InterruptedException {
    String ndc = getPreferredNDC();
    if (ndc != null) {
        Logger.pushNDC(ndc);
    }
    try {
        Logger.trace("MessageProcessor working: " + queue.size() + " messages in the queue");
        Message msg = queue.take();
        Logger.trace("Next message: " + msg);
        AbstractComponent.this.processMessage(msg);  // 这里会调用 think()
        return true;
    } finally {
        if (ndc != null) {
            Logger.popNDC();
        }
    }
}
```

### 具体行为：

1. **异常发生时**：
   - `work()` 方法中的异常会向上传播
   - `WorkerThread.run()` 只捕获了 `InterruptedException`
   - 其他异常（如 RuntimeException、空指针等）**不会被捕获**
   - 导致线程终止

2. **线程终止后的影响**：
   - `MessageProcessor` 线程不再处理消息
   - Agent 无法接收新的 KASense 消息
   - Agent 实际上已经"死亡"

3. **总结**：
   - `think()` 内抛出异常 → 线程终止 → Agent 停止响应
   - **强烈建议**：在 `think()` 方法内部使用 try-catch 包裹业务逻辑
   - 推荐做法：
     ```java
     @Override
     protected void think(int time, ChangeSet changes, Collection<Command> heard) {
         try {
             // 业务逻辑
         } catch (Exception e) {
             Logger.error("Error in think(): " + e.getMessage());
         }
     }
     ```