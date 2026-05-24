package org.example.learn.flowable.behavior;

import org.example.learn.flowable.behavior.service.LeaveProcessService;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class LeaveCandidateFlowTest {

    @Autowired
    private LeaveProcessService leaveProcessService;

    @Test
    void shouldAssignManagerCandidatesViaCustomBehaviorFactory() {
        ProcessInstance processInstance = leaveProcessService.startLeaveProcess(
                "zhangsan", "wangwu", 2, "家中有事"
        );
        assertNotNull(processInstance.getId());

        completeAssigneeTask("zhangsan", null);

        List<Task> lisiCandidates = leaveProcessService.listCandidateTasks("lisi");
        List<Task> wangwuCandidates = leaveProcessService.listCandidateTasks("wangwu");
        assertEquals(1, lisiCandidates.size());
        assertEquals(1, wangwuCandidates.size());
        assertEquals("managerApprovalTask", lisiCandidates.get(0).getTaskDefinitionKey());
        assertNull(lisiCandidates.get(0).getAssignee());

        String managerTaskId = lisiCandidates.get(0).getId();
        leaveProcessService.claimTask(managerTaskId, "lisi");

        assertEquals(1, leaveProcessService.listAssigneeTasks("lisi").size());
        assertTrue(leaveProcessService.listCandidateTasks("wangwu").isEmpty());

        leaveProcessService.completeTask(managerTaskId, Collections.singletonMap("approved", true));

        completeAssigneeTask("wangwu", null);
    }

    private void completeAssigneeTask(String assignee, Map<String, Object> variables) {
        List<Task> tasks = leaveProcessService.listAssigneeTasks(assignee);
        assertEquals(1, tasks.size(), assignee + " should have exactly one assignee task");
        leaveProcessService.completeTask(tasks.get(0).getId(), variables);
    }
}
