package org.example.learn.flowable.dmn.service;

import org.flowable.dmn.api.DmnRuleService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class LeaveRuleService {

    public static final String DECISION_KEY = "leaveApprovalRule";

    private final DmnRuleService dmnRuleService;

    public LeaveRuleService(DmnRuleService dmnRuleService) {
        this.dmnRuleService = dmnRuleService;
    }

    public Map<String, Object> evaluate(int days) {
        return dmnRuleService.createExecuteDecisionBuilder()
                .decisionKey(DECISION_KEY)
                .variable("days", days)
                .executeWithSingleResult();
    }

    public String resolveManager(String approverLevel) {
        if ("director".equals(approverLevel)) {
            return "wangwu";
        }
        return "lisi";
    }
}
