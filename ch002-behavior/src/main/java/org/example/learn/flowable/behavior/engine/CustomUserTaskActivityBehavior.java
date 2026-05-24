package org.example.learn.flowable.behavior.engine;

import org.example.learn.flowable.behavior.candidate.CandidateAssigneeResolver;
import org.flowable.bpmn.model.UserTask;
import org.flowable.common.engine.impl.el.ExpressionManager;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.impl.bpmn.behavior.UserTaskActivityBehavior;
import org.flowable.task.service.TaskService;
import org.flowable.task.service.impl.persistence.entity.TaskEntity;

import java.util.Collections;
import java.util.List;

/**
 * 自定义 UserTask 行为：经理审批节点由业务规则设置候选人，而非 BPMN assignee。
 */
public class CustomUserTaskActivityBehavior extends UserTaskActivityBehavior {

    private final CandidateAssigneeResolver candidateAssigneeResolver;

    public CustomUserTaskActivityBehavior(UserTask userTask,
                                          CandidateAssigneeResolver candidateAssigneeResolver) {
        super(userTask);
        this.candidateAssigneeResolver = candidateAssigneeResolver;
    }

    @Override
    protected void handleAssignments(TaskService taskService,
                                     String assignee,
                                     String owner,
                                     List<String> candidateUsers,
                                     List<String> candidateGroups,
                                     TaskEntity task,
                                     ExpressionManager expressionManager,
                                     DelegateExecution execution) {
        if (CandidateAssigneeResolver.MANAGER_APPROVAL_TASK.equals(userTask.getId())) {
            String applicant = (String) execution.getVariable("applicant");
            List<String> managers = candidateAssigneeResolver.resolveManagerCandidates(applicant);
            super.handleAssignments(
                    taskService,
                    null,
                    null,
                    managers,
                    Collections.emptyList(),
                    task,
                    expressionManager,
                    execution
            );
            return;
        }
        super.handleAssignments(
                taskService,
                assignee,
                owner,
                candidateUsers,
                candidateGroups,
                task,
                expressionManager,
                execution
        );
    }
}
