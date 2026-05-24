package org.example.learn.flowable.hello;

import org.example.learn.flowable.hello.service.LeaveProcessService;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class LeaveFlowTest {

    @Autowired
    private LeaveProcessService leaveProcessService;

    @Test
    void shouldCompleteLeaveFlowWithHrRecordWhenApproved() {
        ProcessInstance processInstance = leaveProcessService.startLeaveProcess(
                "zhangsan", "lisi", "wangwu", 3, "家中有事"
        );
        assertNotNull(processInstance.getId());

        Map<String, Object> currentNode = leaveProcessService.getCurrentNodeInfo(processInstance.getId());
        assertFalse((Boolean) currentNode.get("ended"));
        assertCurrentActivity(currentNode, "submitLeaveTask", "提交请假申请", "zhangsan");

        completeSingleTask("zhangsan", null);

        currentNode = leaveProcessService.getCurrentNodeInfo(processInstance.getId());
        assertCurrentActivity(currentNode, "managerApprovalTask", "经理审批", "lisi");

        completeSingleTask("lisi", Collections.singletonMap("approved", true));
        completeSingleTask("wangwu", null);

        Map<String, Object> info = leaveProcessService.getProcessInstanceInfo(processInstance.getId());
        assertTrue((Boolean) info.get("ended"));
        assertEquals("approvedEndEvent", info.get("endActivityId"));
        assertFalse((Boolean) info.get("active"));

        currentNode = leaveProcessService.getCurrentNodeInfo(processInstance.getId());
        assertTrue((Boolean) currentNode.get("ended"));
        assertEquals("approvedEndEvent", currentNode.get("endActivityId"));
        assertEquals("审批通过", currentNode.get("endActivityName"));
    }

    @Test
    void shouldRejectLeaveFlowWhenManagerRejects() {
        ProcessInstance processInstance = leaveProcessService.startLeaveProcess(
                "zhangsan", "lisi", "wangwu", 2, "临时有事"
        );

        completeSingleTask("zhangsan", null);
        completeSingleTask("lisi", Collections.singletonMap("approved", false));

        Map<String, Object> info = leaveProcessService.getProcessInstanceInfo(processInstance.getId());
        assertTrue((Boolean) info.get("ended"));
        assertEquals("rejectedEndEvent", info.get("endActivityId"));
    }

    @SuppressWarnings("unchecked")
    private void assertCurrentActivity(Map<String, Object> currentNode,
                                       String activityId,
                                       String activityName,
                                       String assignee) {
        List<Map<String, Object>> nodes = (List<Map<String, Object>>) currentNode.get("currentNodes");
        assertEquals(1, nodes.size());
        assertEquals(activityId, nodes.get(0).get("activityId"));
        assertEquals(activityName, nodes.get(0).get("activityName"));
        assertEquals(assignee, nodes.get(0).get("assignee"));
    }

    private void completeSingleTask(String assignee, Map<String, Object> variables) {
        List<Task> tasks = leaveProcessService.listTasks(assignee);
        assertEquals(1, tasks.size(), assignee + " should have exactly one task");
        leaveProcessService.completeTask(tasks.get(0).getId(), variables);
    }
}
