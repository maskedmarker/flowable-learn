package org.example.learn.flowable.behavior.config;

import org.example.learn.flowable.behavior.candidate.CandidateAssigneeResolver;
import org.example.learn.flowable.behavior.engine.CustomActivityBehaviorFactory;
import org.flowable.spring.SpringProcessEngineConfiguration;
import org.flowable.spring.boot.EngineConfigurationConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FlowableBehaviorConfig {

    @Bean
    public EngineConfigurationConfigurer<SpringProcessEngineConfiguration> customActivityBehaviorConfigurer(
            CandidateAssigneeResolver candidateAssigneeResolver) {
        return configuration -> configuration.setActivityBehaviorFactory(
                new CustomActivityBehaviorFactory(candidateAssigneeResolver)
        );
    }
}
