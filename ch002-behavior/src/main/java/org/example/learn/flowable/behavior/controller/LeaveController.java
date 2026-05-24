package org.example.learn.flowable.behavior.controller;

import org.example.learn.flowable.behavior.service.LeaveProcessService;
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

    public LeaveController(LeaveProcessService leaveProcessService) {
        this.leaveProcessService = leaveProcessService;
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
        return result;
    }

    @GetMapping("/tasks/assignee")
    public List<Map<String, Object>> assigneeTasks(@RequestParam String assignee) {
        return leaveProcessService.listAssigneeTasks(assignee).stream()
                .map(this::toTaskView)
                .collect(Collectors.toList());
    }

    @GetMapping("/tasks/candidate")
    public List<Map<String, Object>> candidateTasks(@RequestParam String userId) {
        return leaveProcessService.listCandidateTasks(userId).stream()
                .map(this::toTaskView)
                .collect(Collectors.toList());
    }

    @PostMapping("/tasks/{taskId}/claim")
    public Map<String, Object> claim(@PathVariable String taskId, @RequestParam String userId) {
        leaveProcessService.claimTask(taskId, userId);
        Map<String, Object> result = new HashMap<>();
        result.put("taskId", taskId);
        result.put("claimedBy", userId);
        return result;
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

    private Map<String, Object> toTaskView(Task task) {
        Map<String, Object> view = new HashMap<>();
        view.put("taskId", task.getId());
        view.put("taskName", task.getName());
        view.put("taskDefinitionKey", task.getTaskDefinitionKey());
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
