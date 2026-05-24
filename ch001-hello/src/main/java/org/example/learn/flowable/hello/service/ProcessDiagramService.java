package org.example.learn.flowable.hello.service;

import org.flowable.bpmn.BpmnAutoLayout;
import org.flowable.bpmn.model.BpmnModel;
import org.flowable.engine.HistoryService;
import org.flowable.engine.ProcessEngine;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.impl.cfg.ProcessEngineConfigurationImpl;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProcessDiagramService {

    private final RepositoryService repositoryService;
    private final RuntimeService runtimeService;
    private final HistoryService historyService;
    private final ProcessEngine processEngine;

    public ProcessDiagramService(RepositoryService repositoryService,
                                 RuntimeService runtimeService,
                                 HistoryService historyService,
                                 ProcessEngine processEngine) {
        this.repositoryService = repositoryService;
        this.runtimeService = runtimeService;
        this.historyService = historyService;
        this.processEngine = processEngine;
    }

    public InputStream generateDiagram(String processInstanceId) {
        HistoricProcessInstance processInstance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();
        if (processInstance == null) {
            return null;
        }

        BpmnModel bpmnModel = repositoryService.getBpmnModel(processInstance.getProcessDefinitionId());
        if (bpmnModel == null) {
            return null;
        }
        if (bpmnModel.getLocationMap().isEmpty()) {
            new BpmnAutoLayout(bpmnModel).execute();
        }

        List<String> highlightedActivities = resolveHighlightedActivities(processInstance);
        List<String> highlightedFlows = resolveHighlightedFlows(processInstanceId);

        ProcessEngineConfigurationImpl configuration =
                (ProcessEngineConfigurationImpl) processEngine.getProcessEngineConfiguration();
        return configuration.getProcessDiagramGenerator().generateDiagram(
                bpmnModel,
                "png",
                highlightedActivities,
                highlightedFlows,
                configuration.getActivityFontName(),
                configuration.getLabelFontName(),
                configuration.getAnnotationFontName(),
                configuration.getClassLoader(),
                1.0,
                configuration.isDrawSequenceFlowNameWithNoLabelDI()
        );
    }

    private List<String> resolveHighlightedActivities(HistoricProcessInstance processInstance) {
        if (processInstance.getEndTime() == null) {
            return new ArrayList<>(runtimeService.getActiveActivityIds(processInstance.getId()));
        }
        return historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(processInstance.getId())
                .finished()
                .list()
                .stream()
                .filter(activity -> !"sequenceFlow".equalsIgnoreCase(activity.getActivityType()))
                .map(HistoricActivityInstance::getActivityId)
                .distinct()
                .collect(Collectors.toList());
    }

    private List<String> resolveHighlightedFlows(String processInstanceId) {
        List<String> flows = historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(processInstanceId)
                .orderByHistoricActivityInstanceStartTime()
                .asc()
                .list()
                .stream()
                .filter(activity -> "sequenceFlow".equalsIgnoreCase(activity.getActivityType()))
                .map(HistoricActivityInstance::getActivityId)
                .collect(Collectors.toList());
        return flows.isEmpty() ? Collections.emptyList() : flows;
    }
}
