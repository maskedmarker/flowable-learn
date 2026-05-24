package org.example.learn.flowable.behavior.engine;

import org.example.learn.flowable.behavior.candidate.CandidateAssigneeResolver;
import org.flowable.bpmn.model.UserTask;
import org.flowable.engine.impl.bpmn.behavior.UserTaskActivityBehavior;
import org.flowable.engine.impl.bpmn.parser.factory.DefaultActivityBehaviorFactory;

public class CustomActivityBehaviorFactory extends DefaultActivityBehaviorFactory {

    private final CandidateAssigneeResolver candidateAssigneeResolver;

    public CustomActivityBehaviorFactory(CandidateAssigneeResolver candidateAssigneeResolver) {
        this.candidateAssigneeResolver = candidateAssigneeResolver;
    }

    @Override
    public UserTaskActivityBehavior createUserTaskActivityBehavior(UserTask userTask) {
        return new CustomUserTaskActivityBehavior(userTask, candidateAssigneeResolver);
    }
}
