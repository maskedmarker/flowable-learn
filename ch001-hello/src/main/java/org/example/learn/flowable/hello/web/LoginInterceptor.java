package org.example.learn.flowable.hello.web;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@Component
public class LoginInterceptor implements HandlerInterceptor {

    private final DemoUserRegistry demoUserRegistry;

    public LoginInterceptor(DemoUserRegistry demoUserRegistry) {
        this.demoUserRegistry = demoUserRegistry;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        HttpSession session = request.getSession(false);
        if (session != null) {
            String username = (String) session.getAttribute(DemoUserRegistry.SESSION_USER_KEY);
            if (username != null && demoUserRegistry.findByUsername(username).isPresent()) {
                request.setAttribute("currentUser", demoUserRegistry.findByUsername(username).get());
                return true;
            }
        }
        response.sendRedirect("/login");
        return false;
    }
}
