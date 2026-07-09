# 第五周代码阅读作业（CodeReading3）

## 问题 1：`Collection<EntityID> unexploredBuildings` 为什么用 Collection 而不是 List？

### 结论
用 `Collection` 而不是 `List` 声明，是**面向接口编程（Programming to Interface）**的典型体现，目的是把"具体实现"延迟到使用处决定，让代码更灵活、更易替换。

### 原因分析

**① Collection 是 List/Set/Queue 的共同父接口，更"抽象"**
Java 集合框架以 `Collection` 为单列集合的根接口，其下派生出 `List`、`Set`、`Queue` 三大子接口。`List` 只是 `Collection` 的一种实现方向（有序、可重复、有下标）。
用 `Collection` 声明，意味着该变量可以接受 `ArrayList`、`HashSet`、`LinkedList`、`ArrayDeque` 等任意子类型的实现，而不被锁定在"有序、按下标访问"的语义里。

**② 业务语义上不需要"下标访问"**
在 `SampleFireBrigade.java` 中，`unexploredBuildings` 表示"尚未探索的建筑集合"。对它的常见操作是：
- 遍历（for-each）
- 判断是否包含某建筑（contains）
- 移除已探索的建筑（remove）

这些操作 `Collection` 接口已经全部提供，并不需要 `List` 特有的 `get(index)`、`set(index, e)` 等下标方法。如果用 `List` 声明，反而暴露了不必要的 API，违背了**最小接口原则**。

**③ 实现可在运行时灵活替换**
从 `SampleFireBrigade.java:40` 的 `new HashSet<>(buildingIDs)` 可以看到，实际创建的是 `HashSet`。如果将来发现去重不是必需、改成 `ArrayList` 更快，或改成 `LinkedHashSet` 保留插入顺序，调用方代码无需修改——只要它只依赖 `Collection` 接口的方法即可。

**④ 统一了后续方法的参数类型**
项目中常会有方法签名形如 `void explore(Collection<EntityID> buildings)`，用父接口当参数类型，可以同时接收 `List`、`Set` 等多种实参，复用性更高。

> 一句话总结：**用最宽的接口类型声明变量，用最具体的实现类去实例化**，这是 Java 集合使用中的最佳实践。

---

## 问题 2：`EnumSet.of(...)` 是什么作用？对比普通 Set 有什么好处？

### `EnumSet.of(...)` 的作用
`EnumSet.of(E first, E... rest)` 是一个**静态工厂方法**，用于创建一个包含指定枚举常量的 `EnumSet` 实例。例如在 `Agent.java:70` 中：

```java
EnumSet<StandardEntityURN> set = EnumSet.of(
    StandardEntityURN.FIRE_BRIGADE,
    StandardEntityURN.AMBULANCE_TEAM,
    StandardEntityURN.POLICE_FORCE
);
```

它返回一个专门存放 `StandardEntityURN` 枚举的 Set，里面只能放这个枚举类型的常量，加入其他类型会在编译期报错（类型安全）。[原文](@context-ref?id=0)

### 对比普通 Set（HashSet/TreeSet）的好处

| 对比项       | EnumSet                                 | HashSet / TreeSet                  |
|--------------|------------------------------------------|------------------------------------|
| 存储类型     | 只能存同一枚举类型的常量                 | 可存任意对象（满足泛型约束即可）   |
| 内部结构     | 位向量（bit vector）                     | 哈希表 / 红黑树                    |
| 内存占用     | 极小，一个 long 数组即可表示 64 个元素   | 每个 Node 对象都有额外开销         |
| add/remove/contains | 位运算，O(1) 且非常快          | O(1) 平均 / O(log n)               |
| 遍历顺序     | 按枚举常量的**声明顺序**（自然有序）     | HashSet 无序；TreeSet 按排序       |
| 类型安全     | 编译期就保证只能放指定枚举               | 运行时靠泛型+equals 保证           |

### 具体优势说明

**① 极致的内存与速度**
`EnumSet` 内部用 `long[]` 数组按位存储，每个枚举常量占 1 bit。比如 `StandardEntityURN` 有几十个常量，一个 `long`（64 位）就能装下，比 `HashSet` 节省一个数量级内存。`contains()`、`add()` 等操作都是位运算，几乎免费。

**② 类型安全**
`EnumSet<MyEnum>` 在编译期就限制了元素类型，不会出现"误放别的对象"的情况。而用 `HashSet` 虽然也有泛型保护，但若有人用原始类型 `HashSet` 接收，仍可能混入异类对象。

**③ 遍历顺序就是枚举声明顺序**
`EnumSet` 的迭代顺序与枚举常量在源码中的声明顺序一致，语义清晰、可预测。`HashSet` 则无任何顺序保证，`TreeSet` 需要额外实现比较器。

**④ 与 EnumMap 配合非常高效**
`EnumMap` 同样用数组实现，与 `EnumSet` 配对使用时，可以做"枚举 → 值"的高效映射，常用于状态机、配置表等场景。

**⑤ 自带工厂方法，写法简洁**
除了 `EnumSet.of(...)`，还有 `EnumSet.allOf(MyEnum.class)`、`EnumSet.noneOf(...)`、`EnumSet.range(...)` 等便捷方法，无需手写 new + add。

### 在项目中的典型用途
`Agent.java:70` 用 `EnumSet<StandardEntityURN>` 来表示"本智能体关心的实体类型集合"，例如只关心火灾、平民等特定 URN。这种"在一组固定枚举中选若干个"的场景，正是 `EnumSet` 的最佳用武之地——既快又省内存，还能保证只放合法 URN。[原文](@context-ref?id=1)

---

## 小结

| 主题 | 关键认识 |
|------|----------|
| `Collection` vs `List` | 声明用最宽接口、实例化用最具体实现，换取灵活性和可替换性 |
| `EnumSet.of(...)` | 专用于枚举的高效位向量 Set，内存小、速度快、顺序自然、类型安全 |