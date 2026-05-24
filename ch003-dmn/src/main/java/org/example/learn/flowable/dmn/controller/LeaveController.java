package org.example.learn.flowable.dmn.controller;

import org.example.learn.flowable.dmn.service.LeaveProcessService;
import org.example.learn.flowable.dmn.service.LeaveRuleService;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/leave")
public class LeaveController {

    private final LeaveProcessService leaveProcessService;
    private final LeaveRuleService leaveRuleService;

    public LeaveController(LeaveProcessService leaveProcessService, LeaveRuleService leaveRuleService) {
        this.leaveProcessService = leaveProcessService;
        this.leaveRuleService = leaveRuleService;
    }

    @PostMapping("/start")
    public Map<String, Object> start(@RequestBody StartLeaveRequest request) {
        ProcessInstance processInstance = leaveProcessService.startLeaveProcess(
                request.getApplicant(),
                request.getHr(),
                request.getDays(),
                request.getReason()
        );
        Map<String, Object> result = new HashMap<>();
        result.put("processInstanceId", processInstance.getId());
        result.put("variables", leaveProcessService.getProcessInstanceInfo(processInstance.getId()).get("variables"));
        return result;
    }

    @GetMapping("/rules/evaluate")
    public Map<String, Object> evaluateRule(@RequestParam int days) {
        Map<String, Object> ruleResult = leaveRuleService.evaluate(days);
        Map<String, Object> response = new HashMap<>(ruleResult);
        response.put("manager", leaveRuleService.resolveManager(String.valueOf(ruleResult.get("approverLevel"))));
        return response;
    }

    @GetMapping("/tasks")
    public List<Map<String, Object>> tasks(@RequestParam String assignee) {
        return leaveProcessService.listTasks(assignee).stream()
                .map(this::toTaskView)
                .collect(Collectors.toList());
    }

    @PostMapping("/tasks/{taskId}/complete")
    public Map<String, Object> complete(@PathVariable String taskId,
                                        @RequestBody(required = false) CompleteTaskRequest request) {
        Map<String, Object> variables = request == null ? null : request.getVariables();
        leaveProcessService.completeTask(taskId, variables);
        Map<String, Object> result = new HashMap<>();
        result.put("taskId", taskId);
        result.put("completed", true);
        return result;
    }

    @GetMapping("/instances/{processInstanceId}")
    public Map<String, Object> instance(@PathVariable String processInstanceId) {
        return leaveProcessService.getProcessInstanceInfo(processInstanceId);
    }

    private Map<String, Object> toTaskView(Task task) {
        Map<String, Object> view = new HashMap<>();
        view.put("taskId", task.getId());
        view.put("taskName", task.getName());
        view.put("assignee", task.getAssignee());
        view.put("processInstanceId", task.getProcessInstanceId());
        return view;
    }

    public static class StartLeaveRequest {
        private String applicant;
        private String hr;
        private int days;
        private String reason;

        public String getApplicant() {
            return applicant;
        }

        public void setApplicant(String applicant) {
            this.applicant = applicant;
        }

        public String getHr() {
            return hr;
        }

        public void setHr(String hr) {
            this.hr = hr;
        }

        public int getDays() {
            return days;
        }

        public void setDays(int days) {
            this.days = days;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }

    public static class CompleteTaskRequest {
        private Map<String, Object> variables;

        public Map<String, Object> getVariables() {
            return variables;
        }

        public void setVariables(Map<String, Object> variables) {
            this.variables = variables;
        }
    }
}
