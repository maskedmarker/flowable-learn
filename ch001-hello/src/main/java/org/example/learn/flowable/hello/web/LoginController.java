package org.example.learn.flowable.hello.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpSession;

@Controller
public class LoginController {

    private final DemoUserRegistry demoUserRegistry;

    public LoginController(DemoUserRegistry demoUserRegistry) {
        this.demoUserRegistry = demoUserRegistry;
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        if (session.getAttribute(DemoUserRegistry.SESSION_USER_KEY) != null) {
            return "redirect:/tasks";
        }
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        Model model,
                        HttpSession session) {
        return demoUserRegistry.authenticate(username, password)
                .map(user -> {
                    session.setAttribute(DemoUserRegistry.SESSION_USER_KEY, user.getUsername());
                    return "redirect:/tasks";
                })
                .orElseGet(() -> {
                    model.addAttribute("error", "用户名或密码错误");
                    model.addAttribute("username", username);
                    return "login";
                });
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}
