package org.example.learn.flowable.hello.service;

import org.flowable.engine.HistoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.flowable.task.api.history.HistoricTaskInstance;
import org.example.learn.flowable.hello.model.TaskItemView;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class LeaveProcessService {

    public static final String PROCESS_KEY = "leaveApproval";
    public static final String MANAGER_APPROVAL_TASK = "managerApprovalTask";

    private final RuntimeService runtimeService;
    private final TaskService taskService;
    private final HistoryService historyService;

    public LeaveProcessService(RuntimeService runtimeService,
                               TaskService taskService,
                               HistoryService historyService) {
        this.runtimeService = runtimeService;
        this.taskService = taskService;
        this.historyService = historyService;
    }

    public ProcessInstance startLeaveProcess(String applicant, String manager, String hr,
                                             int days, String reason) {
        Map<String, Object> variables = new HashMap<>();
        variables.put("applicant", applicant);
        variables.put("manager", manager);
        variables.put("hr", hr);
        variables.put("days", days);
        variables.put("reason", reason);
        return runtimeService.startProcessInstanceByKey(PROCESS_KEY, variables);
    }

    public List<Task> listTasks(String assignee) {
        return taskService.createTaskQuery()
                .taskAssignee(assignee)
                .orderByTaskCreateTime()
                .asc()
                .list();
    }

    public List<TaskItemView> listTodoTaskViews(String assignee) {
        return listTasks(assignee).stream()
                .map(this::toTodoTaskView)
                .collect(Collectors.toList());
    }

    public List<TaskItemView> listDoneTaskViews(String assignee) {
        return historyService.createHistoricTaskInstanceQuery()
                .taskAssignee(assignee)
                .finished()
                .orderByHistoricTaskInstanceEndTime()
                .desc()
                .list()
                .stream()
                .map(this::toDoneTaskView)
                .collect(Collectors.toList());
    }

    public void completeTask(String taskId, Map<String, Object> variables) {
        if (variables == null || variables.isEmpty()) {
            taskService.complete(taskId);
            return;
        }
        taskService.complete(taskId, variables);
    }

    public Map<String, Object> getCurrentNodeInfo(String processInstanceId) {
        HistoricProcessInstance historicProcessInstance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();

        Map<String, Object> result = new HashMap<>();
        if (historicProcessInstance == null) {
            result.put("exists", false);
            return result;
        }

        result.put("exists", true);
        result.put("processInstanceId", processInstanceId);
        result.put("ended", historicProcessInstance.getEndTime() != null);

        if (historicProcessInstance.getEndTime() != null) {
            result.put("currentNodes", java.util.Collections.emptyList());
            result.put("endActivityId", historicProcessInstance.getEndActivityId());
            result.put("endActivityName", resolveActivityName(processInstanceId, historicProcessInstance.getEndActivityId()));
            return result;
        }

        List<Task> activeTasks = taskService.createTaskQuery()
                .processInstanceId(processInstanceId)
                .orderByTaskCreateTime()
                .asc()
                .list();

        List<Map<String, Object>> currentNodes = activeTasks.stream()
                .map(task -> {
                    Map<String, Object> node = new HashMap<>();
                    node.put("activityId", task.getTaskDefinitionKey());
                    node.put("activityName", task.getName());
                    node.put("taskId", task.getId());
                    node.put("assignee", task.getAssignee());
                    return node;
                })
                .collect(Collectors.toList());

        if (currentNodes.isEmpty()) {
            List<String> activeActivityIds = runtimeService.getActiveActivityIds(processInstanceId);
            currentNodes = activeActivityIds.stream()
                    .map(activityId -> {
                        Map<String, Object> node = new HashMap<>();
                        node.put("activityId", activityId);
                        node.put("activityName", resolveActivityName(processInstanceId, activityId));
                        return node;
                    })
                    .collect(Collectors.toList());
        }

        result.put("currentNodes", currentNodes);
        return result;
    }

    public Map<String, Object> getProcessInstanceInfo(String processInstanceId) {
        HistoricProcessInstance historicProcessInstance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();

        Map<String, Object> result = new HashMap<>();
        if (historicProcessInstance == null) {
            result.put("exists", false);
            return result;
        }

        result.put("exists", true);
        result.put("processInstanceId", historicProcessInstance.getId());
        result.put("ended", historicProcessInstance.getEndTime() != null);
        result.put("endActivityId", historicProcessInstance.getEndActivityId());

        ProcessInstance activeInstance = runtimeService.createProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();
        result.put("active", activeInstance != null);
        result.put("variables", loadProcessVariables(processInstanceId));
        return result;
    }

    public List<Map<String, Object>> getActivityTimeline(String processInstanceId) {
        return historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(processInstanceId)
                .orderByHistoricActivityInstanceStartTime()
                .asc()
                .list()
                .stream()
                .filter(activity -> !"sequenceFlow".equalsIgnoreCase(activity.getActivityType()))
                .map(activity -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("activityId", activity.getActivityId());
                    item.put("activityName", activity.getActivityName());
                    item.put("activityType", activity.getActivityType());
                    item.put("startTime", activity.getStartTime());
                    item.put("endTime", activity.getEndTime());
                    item.put("finished", activity.getEndTime() != null);
                    return item;
                })
                .collect(Collectors.toList());
    }

    private String resolveActivityName(String processInstanceId, String activityId) {
        if (activityId == null) {
            return null;
        }
        return historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(processInstanceId)
                .activityId(activityId)
                .orderByHistoricActivityInstanceStartTime()
                .desc()
                .list()
                .stream()
                .map(activity -> activity.getActivityName())
                .filter(name -> name != null && !name.isEmpty())
                .findFirst()
                .orElse(activityId);
    }

    private TaskItemView toTodoTaskView(Task task) {
        TaskItemView view = new TaskItemView();
        view.setTaskId(task.getId());
        view.setTaskName(task.getName());
        view.setTaskDefinitionKey(task.getTaskDefinitionKey());
        view.setProcessInstanceId(task.getProcessInstanceId());
        view.setCreateTime(task.getCreateTime());
        fillLeaveVariables(view, task.getProcessInstanceId());
        return view;
    }

    private TaskItemView toDoneTaskView(HistoricTaskInstance task) {
        TaskItemView view = new TaskItemView();
        view.setTaskId(task.getId());
        view.setTaskName(task.getName());
        view.setTaskDefinitionKey(task.getTaskDefinitionKey());
        view.setProcessInstanceId(task.getProcessInstanceId());
        view.setCreateTime(task.getCreateTime());
        view.setEndTime(task.getEndTime());
        fillLeaveVariables(view, task.getProcessInstanceId());
        return view;
    }

    private void fillLeaveVariables(TaskItemView view, String processInstanceId) {
        Map<String, Object> variables = loadProcessVariables(processInstanceId);
        Object days = variables.get("days");
        if (days instanceof Number) {
            view.setDays(((Number) days).intValue());
        }
        Object reason = variables.get("reason");
        if (reason != null) {
            view.setReason(String.valueOf(reason));
        }
    }

    private Map<String, Object> loadProcessVariables(String processInstanceId) {
        ProcessInstance activeInstance = runtimeService.createProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();
        if (activeInstance != null) {
            return runtimeService.getVariables(processInstanceId);
        }
        return historyService.createHistoricVariableInstanceQuery()
                .processInstanceId(processInstanceId)
                .list()
                .stream()
                .collect(Collectors.toMap(
                        variable -> variable.getVariableName(),
                        variable -> variable.getValue(),
                        (left, right) -> right
                ));
    }
}
