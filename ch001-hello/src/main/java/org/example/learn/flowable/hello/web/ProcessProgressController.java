package org.example.learn.flowable.hello.web;

import org.example.learn.flowable.hello.service.LeaveProcessService;
import org.example.learn.flowable.hello.service.ProcessDiagramService;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;

@Controller
public class ProcessProgressController {

    private final LeaveProcessService leaveProcessService;
    private final ProcessDiagramService processDiagramService;
    private final TaskService taskService;

    public ProcessProgressController(LeaveProcessService leaveProcessService,
                                     ProcessDiagramService processDiagramService,
                                     TaskService taskService) {
        this.leaveProcessService = leaveProcessService;
        this.processDiagramService = processDiagramService;
        this.taskService = taskService;
    }

    @GetMapping("/process/{processInstanceId}")
    public String progressPage(@PathVariable String processInstanceId,
                               HttpServletRequest request,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        DemoUser currentUser = (DemoUser) request.getAttribute("currentUser");
        Map<String, Object> processInfo = leaveProcessService.getProcessInstanceInfo(processInstanceId);
        if (!Boolean.TRUE.equals(processInfo.get("exists"))) {
            redirectAttributes.addFlashAttribute("error", "流程实例不存在");
            return "redirect:/tasks";
        }

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("processInstanceId", processInstanceId);
        model.addAttribute("processInfo", processInfo);
        model.addAttribute("currentNodeInfo", leaveProcessService.getCurrentNodeInfo(processInstanceId));
        model.addAttribute("activityTimeline", leaveProcessService.getActivityTimeline(processInstanceId));
        Task pendingTask = taskService.createTaskQuery()
                .processInstanceId(processInstanceId)
                .taskAssignee(currentUser.getUsername())
                .singleResult();
        model.addAttribute("pendingTask", pendingTask);
        return "process-progress";
    }

    @GetMapping(value = "/process/{processInstanceId}/diagram", produces = MediaType.IMAGE_PNG_VALUE)
    public void diagram(@PathVariable String processInstanceId, HttpServletResponse response) throws Exception {
        InputStream diagram = processDiagramService.generateDiagram(processInstanceId);
        if (diagram == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType(MediaType.IMAGE_PNG_VALUE);
        try (InputStream inputStream = diagram; OutputStream outputStream = response.getOutputStream()) {
            byte[] buffer = new byte[4096];
            int length;
            while ((length = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, length);
            }
        }
    }
}
