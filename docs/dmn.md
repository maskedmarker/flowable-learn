

```text
Flowable DMN 是 Flowable 里专门做 决策/规则 的子引擎，对应 DMN（Decision Model and Notation，决策模型与标注） 标准。


BPMN 管的是 流程怎么走（谁先谁后、分支、人工任务）；
DMN 管的是 业务规则怎么判（满足什么条件 → 得出什么结果）。


典型场景：

场景	                      用 DMN 做什么
请假审批                    天数 ≤ 3 → 经理批；> 3 → 总监批
贷款风控                    根据收入、年龄、信用分 → 通过/拒绝/人工复核
折扣计算                    VIP 等级 + 订单金额 → 折扣率
路由规则                    部门、金额 → 走哪条审批链





和 BPMN 的关系
BPMN 流程
  ├─ UserTask（人审批）
  ├─ ServiceTask（调 Java）
  └─ BusinessRuleTask / DecisionTask  ← 调 DMN 决策表
           ↓
      DMN 决策表（.dmn 文件）
           ↓
      输出结果（如 approvalLevel=2, needHr=true）
           ↓
      BPMN 用结果走网关 / 设 assignee
一句话：BPMN 编排流程，DMN 封装可变的业务规则。
```


```text
Flowable DMN 核心概念



概念	                                                说明
Decision（决策）                                      一个决策定义，类似 BPMN 的 Process
Decision Table（决策表）                              最常见形式：行=规则，列=输入/输出
Input                                               传入变量（如 days、dept）
Output                                              输出结果（如 approverRole、needHr）
Hit Policy                                          多条规则命中时的策略（FIRST、UNIQUE、COLLECT 等）
```

````text
在 Flowable 里的技术形态



主要 API：

@Autowired
private DmnDecisionService dmnDecisionService;
// 执行决策
Map<String, Object> result = dmnDecisionService.createExecuteDecisionBuilder()
    .decisionKey("leaveApprovalRule")
    .variable("days", 5)
    .variable("dept", "tech")
    .executeWithSingleResult()
    .getEntryMap();
// result 可能含 approverRole=director
BPMN 里可通过 Decision Task 或 Business Rule Task 调用 DMN，Java 里也可直接调 DmnDecisionService。




相关表（了解即可）
DMN 也有自己的定义表和运行时/历史表，前缀常见：

前缀	                        含义
ACT_DMN_DECISION            决策定义
ACT_DMN_DEPLOYMENT          DMN 部署
ACT_HI_DMN_*                DMN 执行历史

与 ACT_RE_PROCDEF、ACT_RU_TASK 等流程表 分开存储。
````