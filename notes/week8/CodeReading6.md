# CodeReading6：Agent 与 Server 的网络通信协议

> 对应训练：第 8 周（7/25 – 7/31）—— 网络编程与 Protobuf 初步

---

## 问题 1：Agent 和 Server 之间用的是什么协议？数据是什么格式？

### 1.1 传输层协议：TCP

Agent 与 Server（Kernel）之间使用的是 **TCP（Transmission Control Protocol）**。

证据链：
- `TCPComponentLauncher.java:30-37` 中，Agent 通过 `new TCPConnection(host, port)` 建立连接，底层调用 `java.net.Socket` 创建 TCP 套接字。
- `TCPConnection.java`（rescuecore2 版本）将 Socket 的输入/输出流封装为 `StreamConnection`，所有读写都基于 TCP 的可靠字节流。
- `StartKernel.java:280-286` 中，Kernel 端通过 `ConnectionManager.listen(port, registry, componentManager)` 在 `KERNEL_PORT_NUMBER_KEY`（默认 27931）上打开 `ServerSocket`，等待 TCP 接入。

**TCP 的特点决定了它适合此场景**：Agent 的命令（移动、灭火、救援）必须可靠送达，不能丢包；TCP 的确认/重传机制正好满足这一要求。

### 1.2 数据格式：Protobuf（Protocol Buffers）

TCP 传输的是**字节流**，但这些字节的具体结构由 **Protobuf** 定义。

- `.proto` 文件：`RCRSProto.proto` 和 `RCRSLogProto.proto` 定义了消息的结构（如 `MessageProto`、`EntityProto`、`ChangeSetProto` 等）。
- 编译产物：`RCRSProto.java` 是根据 `.proto` 文件自动生成的 Java 类，包含 `parseFrom()`（反序列化）和 `toByteArray()`（序列化）方法。

**完整的通信流程**：

```
Agent think()
  ↓ 生成 Command（Protobuf MessageProto）
  ↓ 调用 connection.send(bytes)
TCP 字节流
  ↓ Socket 发送
Kernel ServerSocket.accept()
  ↓ 接收字节流
  ↓ RCRSProto.MessageProto.parseFrom(bytes)
Kernel 解析 Command
  ↓ 传递给 Simulator
Simulator 更新世界状态
```

---

## 问题 2：数据为什么要序列化？直接传 Java 对象行不行？

### 2.1 什么是序列化

序列化（Serialization）是将**内存中的结构化数据**转换为**字节序列**的过程，以便通过网络传输或持久化存储。反序列化则是逆过程。

### 2.2 为什么不直接传 Java 对象？

直接传递 Java 对象在以下关键问题上存在根本性障碍：

**① 语言异构性**

RCRS 是一个开放平台，理论上 Agent 可以用任何语言编写（Python、C++ 等）。Java 原生的序列化（`Serializable`）生成的字节流是 JVM 特定的，只有 Java 程序能解析。Protobuf 是**语言无关**的——`.proto` 文件定义数据契约，任何语言都有对应的 Protobuf 编译器，生成的代码可以互相通信。

**② 版本兼容性**

仿真平台持续迭代，Agent 和 Server 可能运行不同版本。Protobuf 支持**向后/向前兼容**——可以在 `.proto` 中为新字段添加 `optional` / `default` 标记，旧版本忽略新字段，新版本使用旧字段的默认值。而 Java `Serializable` 一旦类结构变化（字段增删、类型修改），反序列化就会抛出 `InvalidClassException`。

**③ 体积与效率**

Protobuf 采用**紧凑的二进制编码**，比 XML/JSON 小 3-10 倍，且编解码速度极快（无需解析文本格式，直接操作字节）。在仿真中，每 timestep 可能有大量实体状态变化需要传输，数据效率直接影响性能。

**④ 明确的契约**

`.proto` 文件是一种**接口契约**——它精确声明了消息包含哪些字段、每个字段的类型。开发者看一眼 `.proto` 就知道双方交换什么数据。而直接传 Java 对象，接口语义隐藏在类定义中，不够清晰。

**⑤ 平台/环境隔离**

Java `Serializable` 依赖 JVM 的类加载器和 `serialVersionUID` 机制。Agent 可能运行在不同的 JVM 实例甚至不同的操作系统上。网络传输不能携带类定义，只能携带数据，序列化正是"数据-only"的表达方式。

### 2.3 对比：Java Serializable vs Protobuf

| 对比项 | Java Serializable | Protobuf |
|--------|-------------------|----------|
| 跨语言 | 仅 Java | 支持 20+ 语言 |
| 版本兼容 | 差（类变更即破裂） | 好（forward/backward compatible） |
| 数据体积 | 较大（包含类元数据） | 紧凑二进制 |
| 编解码速度 | 较慢（反射 + 元数据） | 快（直接字节操作） |
| 契约清晰度 | 需看 Java 类定义 | `.proto` 文件即契约 |
| 调试可读性 | 二进制不可读 | 可配合 JSON 调试 |

### 2.4 项目中 Protobuf 的使用方式

以 `TCPConnection.send()` 为例：

```java
// Agent 端：构造消息 → 序列化为字节 → 通过 TCP 发送
MessageProto message = MessageProto.newBuilder()
    .setUrn(entityURN)
    .addComponents(componentProto)
    .build();
byte[] bytes = message.toByteArray();
connection.send(bytes);
```

```java
// Server 端：接收字节 → 反序列化 → 处理
byte[] bytes = connection.receive();
MessageProto message = MessageProto.parseFrom(bytes);
```

整个过程中，TCP 只负责"可靠地搬运字节"，Protobuf 负责"定义和解释这些字节的含义"。两者各司其职，配合完成跨进程通信。

---

## 小结

| 主题 | 关键认识 |
|------|----------|
| Agent-Server 协议 | TCP（可靠字节流）+ Protobuf（结构化数据格式） |
| 为什么要序列化 | 跨语言、版本兼容、体积效率、明确契约、平台隔离 |
| Protobuf vs Java 序列化 | Protobuf 更轻、更兼容、跨语言，是分布式/多语言系统的标准选择 |
