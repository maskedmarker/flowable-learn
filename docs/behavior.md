

```java
public class UserTaskActivityBehavior extends TaskActivityBehavior {


    @Override
    public void execute(DelegateExecution execution) {
        // ...
        
        TaskEntity task = taskService.createTask();
        task.setExecutionId(execution.getId());
        task.setTaskDefinitionKey(userTask.getId());

        // ...
        
        // 1. 先落库 TaskEntity
        TaskHelper.insertTask(task, (ExecutionEntity) execution, !skipUserTask);

        // Handling assignments need to be done after the task is inserted, to have an id
        if (!skipUserTask) {
            
            // 2. 再处理 assignee / candidate
            handleAssignments(taskService, activeTaskAssignee, activeTaskOwner, activeTaskCandidateUsers, activeTaskCandidateGroups, task, expressionManager, execution);

            if (processEngineConfiguration.isEnableEntityLinks()) {
                EntityLinkUtil.copyExistingEntityLinks(execution.getProcessInstanceId(), task.getId(), ScopeTypes.TASK);
                EntityLinkUtil.createNewEntityLink(execution.getProcessInstanceId(), task.getId(), ScopeTypes.TASK);
            }

            // 3. 最后才触发 create 监听器
            processEngineConfiguration.getListenerNotificationHelper().executeTaskListeners(task, TaskListener.EVENTNAME_CREATE);

            // 4. 再派发 TASK_CREATED 引擎事件
            // All properties set, now firing 'create' events
            if (CommandContextUtil.getTaskServiceConfiguration(commandContext).getEventDispatcher().isEnabled()) {
                CommandContextUtil.getTaskServiceConfiguration(commandContext).getEventDispatcher().dispatchEvent(FlowableTaskEventBuilder.createEntityEvent(FlowableEngineEventType.TASK_CREATED, task));
            }

        } else {
            TaskHelper.deleteTask(task, null, false, false, false); // false: no events fired for skipped user task
            leave(execution);
        }
    }
}
```


```text
不同 event 的时机对比
event	            相对 ACT_RU_TASK 的时机
create              INSERT 之后（assignee 设置之后）
assignment          assignee 变更之后
complete            任务删除之前（deleteTask 前）
delete              标记删除 / 物理删除之前


实践注意点
create 里可以用 delegateTask.getId()、TaskService 查/改/完成任务。
create 里若抛异常，整个 Command 回滚，ACT_RU_TASK 也不会最终落库。
create 里若 complete()，任务会在同一事务内被删，流程继续往下走。
若需要“任务还不存在”的逻辑，create 不合适；Flowable 没有标准的 pre-insert TaskListener。
```


```text

```



ActivityBehaviorFactory 是干什么的
ActivityBehaviorFactory 是 Flowable 流程引擎内部 的工厂类，用来为 BPMN 里的 每一种节点类型 创建对应的 ActivityBehavior（活动行为）。

可以把它理解成：

BPMN 节点（UserTask、Gateway、StartEvent…）
        ↓
ActivityBehaviorFactory.createXxxBehavior(...)
        ↓
具体的 ActivityBehavior 实现
        ↓
引擎执行到该节点时，调用 behavior.execute(...)
它决定「这种节点在运行时该怎么执行」，属于引擎核心扩展点之一。

和 BPMN 节点的关系
流程部署后，引擎解析 BPMN，为每个节点绑定一个 Behavior。常见对应关系：

BPMN 节点	典型 Behavior
StartEvent
NoneStartEventActivityBehavior
UserTask
UserTaskActivityBehavior
ExclusiveGateway
ExclusiveGatewayActivityBehavior
EndEvent
NoneEndEventActivityBehavior
ServiceTask
ServiceTaskJavaDelegateActivityBehavior 等
例如 UserTask 的 Behavior 会负责：

创建 ACT_RU_TASK
解析 assignee / 候选人
触发 TaskListener
等待 taskService.complete() 后再往下流转
这些都不是业务代码直接写的，而是 UserTaskActivityBehavior 在 ActivityBehaviorFactory 创建后由引擎调用。

它在引擎里的位置
ProcessEngineConfiguration
    └── ActivityBehaviorFactory   ← 工厂
            └── createUserTaskActivityBehavior(...)
            └── createExclusiveGatewayActivityBehavior(...)
            └── ...
流程执行到某节点
    └── 取出该节点绑定的 ActivityBehavior
            └── execute(DelegateExecution)
你在业务里通常 看不到、也不直接调用 这个类；它是在引擎启动、流程部署、流程流转时由 Flowable 内部使用的。

为什么要自定义它？
当你需要 改变某类节点的默认执行逻辑 时，可以自定义 ActivityBehaviorFactory（或某个 Behavior），例如：

场景	做法
UserTask 创建任务时用自定义规则分配办理人
自定义 UserTaskActivityBehavior + 注册到 Factory
ServiceTask 统一走某种调用方式
自定义 ServiceTask 的 Behavior
某种 Gateway 有特殊分支逻辑
自定义 Gateway Behavior
Spring Boot 里常见注册方式：

@Bean
public EngineConfigurationConfigurer<SpringProcessEngineConfiguration> behaviorConfigurer() {
    return config -> config.setActivityBehaviorFactory(new CustomActivityBehaviorFactory());
}
和你当前项目的关系
你的 ch001-hello 用的是 标准 BPMN + 默认 Behavior：

flowable:assignee="${manager}" → 默认 UserTaskActivityBehavior 解析 assignee
网关条件 ${approved == true} → 默认 ExclusiveGatewayActivityBehavior 判断
没有自定义 ActivityBehaviorFactory，也完全正常。

若以后不想用 BPMN 里的 assignee，而想在 任务创建瞬间 统一走业务系统查人，常见两条路：

TaskListener（更简单，学习/demo 常用）
自定义 ActivityBehaviorFactory / UserTaskActivityBehavior（改引擎层，适合统一改造所有 UserTask）
和 IdentityService、TaskListener 的区别
机制	层级	典型用途
ActivityBehaviorFactory
引擎核心
改变节点 怎么执行
TaskListener
任务生命周期钩子
任务 create/complete 时做业务逻辑
IdentityService
身份查询
用户/组、候选组查询
一句话：ActivityBehaviorFactory 是 Flowable 用来给每种 BPMN 节点创建「运行时行为对象」的工厂；节点真正怎么跑（建任务、走网关、调 Java 类等）都由它创建的 ActivityBehavior 决定。