1. 为什么 Agent 要声明为 abstract？
   三点原因：① Agent 是"智能体"的抽象概念，本身不该被 new 实例化，abstract 在编译期就禁止 new Agent()；② 它承载所有子类共用的字段和工具方法（世界模型、act() 模板流程），实现代码复用；③ 把 think() 声明为抽象方法，强制 FireBrigade / AmbulanceTeam / PoliceForce 各自实现决策逻辑，形成统一契约。
2. Tactics.think() 与 Agent.think() 的关系
   二者不是重写关系（不在同一条继承链上），而是委托/调用关系。Agent（上下文）在 think() 中持有 Tactics 引用，把世界状态传给 tactics.think(...)，拿到决策后再驱动 act() 执行。Agent 负责机制（感知、通信、执行），Tactics 负责策略（算法决策），各自体系内部才是真正的 @Override。
3. 什么是策略模式？体现在哪里？
   策略模式：把一组算法各自封装、可相互替换，使算法变化不影响客户端。三要素对应本项目：
抽象策略 = Tactics（定义 think()）
具体策略 = DefaultTacticsFireBrigade 等
上下文 = Agent，持有 Tactics 并调用

收益：新增策略只加类不改老代码（开闭原则）；同一 Agent 可换不同 Tactics，策略可热插拔。