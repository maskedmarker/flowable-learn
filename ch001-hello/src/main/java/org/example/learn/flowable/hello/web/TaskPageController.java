package org.example.learn.flowable.hello.web;

import org.example.learn.flowable.hello.service.LeaveProcessService;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

@Controller
public class TaskPageController {

    private final LeaveProcessService leaveProcessService;
    private final TaskService taskService;

    public TaskPageController(LeaveProcessService leaveProcessService, TaskService taskService) {
        this.leaveProcessService = leaveProcessService;
        this.taskService = taskService;
    }

    @GetMapping("/tasks")
    public String tasks(HttpServletRequest request, Model model) {
        DemoUser currentUser = (DemoUser) request.getAttribute("currentUser");
        String username = currentUser.getUsername();

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("todoTasks", leaveProcessService.listTodoTaskViews(username));
        model.addAttribute("doneTasks", leaveProcessService.listDoneTaskViews(username));
        return "tasks";
    }

    @PostMapping("/tasks/complete")
    public String completeTask(@RequestParam String taskId,
                               @RequestParam(required = false) Boolean approved,
                               HttpServletRequest request,
                               RedirectAttributes redirectAttributes) {
        DemoUser currentUser = (DemoUser) request.getAttribute("currentUser");
        Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
        if (task == null || !currentUser.getUsername().equals(task.getAssignee())) {
            redirectAttributes.addFlashAttribute("error", "任务不存在或无权办理");
            return "redirect:/tasks";
        }

        Map<String, Object> variables = null;
        if (approved != null) {
            variables = new HashMap<>();
            variables.put("approved", approved);
        }
        leaveProcessService.completeTask(taskId, variables);
        String message = buildCompleteMessage(task, approved);
        redirectAttributes.addFlashAttribute("message", message);
        return "redirect:/tasks";
    }

    private String buildCompleteMessage(Task task, Boolean approved) {
        if (LeaveProcessService.MANAGER_APPROVAL_TASK.equals(task.getTaskDefinitionKey()) && approved != null) {
            return approved ? "经理审批：已通过" : "经理审批：已驳回";
        }
        return "任务已完成：" + task.getName();
    }

    @PostMapping("/tasks/start-leave")
    public String startLeave(@RequestParam int days,
                             @RequestParam String reason,
                             HttpServletRequest request,
                             RedirectAttributes redirectAttributes) {
        DemoUser currentUser = (DemoUser) request.getAttribute("currentUser");
        leaveProcessService.startLeaveProcess(
                currentUser.getUsername(),
                "lisi",
                "wangwu",
                days,
                reason
        );
        redirectAttributes.addFlashAttribute("message", "请假流程已发起");
        return "redirect:/tasks";
    }
}
