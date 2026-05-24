package org.example.learn.flowable.dmn.delegate;

import org.example.learn.flowable.dmn.service.LeaveRuleService;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component("leaveRuleDelegate")
public class LeaveRuleDelegate implements JavaDelegate {

    private final LeaveRuleService leaveRuleService;

    public LeaveRuleDelegate(LeaveRuleService leaveRuleService) {
        this.leaveRuleService = leaveRuleService;
    }

    @Override
    public void execute(DelegateExecution execution) {
        int days = ((Number) execution.getVariable("days")).intValue();
        Map<String, Object> ruleResult = leaveRuleService.evaluate(days);
        if (ruleResult == null || ruleResult.isEmpty()) {
            throw new IllegalStateException("DMN decision leaveApprovalRule returned empty result");
        }

        execution.setVariable("needHr", ruleResult.get("needHr"));
        execution.setVariable("approverLevel", ruleResult.get("approverLevel"));
        execution.setVariable("manager", leaveRuleService.resolveManager(String.valueOf(ruleResult.get("approverLevel"))
        ));
    }
}
