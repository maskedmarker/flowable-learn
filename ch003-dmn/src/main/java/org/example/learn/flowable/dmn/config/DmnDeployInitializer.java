package org.example.learn.flowable.dmn.config;

import org.example.learn.flowable.dmn.service.LeaveRuleService;
import org.flowable.dmn.api.DmnRepositoryService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class DmnDeployInitializer implements ApplicationRunner {

    private final DmnRepositoryService dmnRepositoryService;

    public DmnDeployInitializer(DmnRepositoryService dmnRepositoryService) {
        this.dmnRepositoryService = dmnRepositoryService;
    }

    @Override
    public void run(ApplicationArguments args) {
        long count = dmnRepositoryService.createDecisionTableQuery()
                .decisionTableKey(LeaveRuleService.DECISION_KEY)
                .count();
        if (count == 0) {
            dmnRepositoryService.createDeployment()
                    .name("leave-approval-dmn")
                    .addClasspathResource("dmn/leave-approval-rule.dmn")
                    .deploy();
        }
    }
}
