package org.example.learn.flowable.dmn;

import org.example.learn.flowable.dmn.service.LeaveProcessService;
import org.example.learn.flowable.dmn.service.LeaveRuleService;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class LeaveDmnFlowTest {

    @Autowired
    private LeaveRuleService leaveRuleService;

    @Autowired
    private LeaveProcessService leaveProcessService;

    @Test
    void shouldEvaluateLeaveRuleByDays() {
        Map<String, Object> shortLeave = leaveRuleService.evaluate(2);
        assertEquals(false, shortLeave.get("needHr"));
        assertEquals("manager", shortLeave.get("approverLevel"));

        Map<String, Object> mediumLeave = leaveRuleService.evaluate(5);
        assertEquals(true, mediumLeave.get("needHr"));
        assertEquals("manager", mediumLeave.get("approverLevel"));

        Map<String, Object> longLeave = leaveRuleService.evaluate(10);
        assertEquals(true, longLeave.get("needHr"));
        assertEquals("director", longLeave.get("approverLevel"));
    }

    @Test
    void shouldSkipHrWhenDmnSaysNoHrNeeded() {
        ProcessInstance processInstance = leaveProcessService.startLeaveProcess(
                "zhangsan", "wangwu", 2, "短假"
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> variables = (Map<String, Object>) leaveProcessService
                .getProcessInstanceInfo(processInstance.getId()).get("variables");
        assertEquals(false, variables.get("needHr"));
        assertEquals("lisi", variables.get("manager"));

        completeSingleTask("zhangsan", null);
        completeSingleTask("lisi", Collections.singletonMap("approved", true));

        Map<String, Object> info = leaveProcessService.getProcessInstanceInfo(processInstance.getId());
        assertTrue((Boolean) info.get("ended"));
        assertEquals("approvedEndEvent", info.get("endActivityId"));
    }

    @Test
    void shouldRouteToDirectorAndHrWhenLeaveDaysExceedSeven() {
        ProcessInstance processInstance = leaveProcessService.startLeaveProcess(
                "zhangsan", "wangwu", 10, "长假"
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> variables = (Map<String, Object>) leaveProcessService
                .getProcessInstanceInfo(processInstance.getId()).get("variables");
        assertEquals(true, variables.get("needHr"));
        assertEquals("director", variables.get("approverLevel"));
        assertEquals("wangwu", variables.get("manager"));

        completeSingleTask("zhangsan", null);
        completeSingleTask("wangwu", Collections.singletonMap("approved", true));
        completeSingleTask("wangwu", null);

        Map<String, Object> info = leaveProcessService.getProcessInstanceInfo(processInstance.getId());
        assertTrue((Boolean) info.get("ended"));
        assertEquals("approvedEndEvent", info.get("endActivityId"));
    }

    private void completeSingleTask(String assignee, Map<String, Object> variables) {
        List<Task> tasks = leaveProcessService.listTasks(assignee);
        assertEquals(1, tasks.size(), assignee + " should have exactly one task");
        leaveProcessService.completeTask(tasks.get(0).getId(), variables);
    }
}
