package org.example.learn.flowable.hello.web;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Component
public class DemoUserRegistry {

    public static final String SESSION_USER_KEY = "LOGIN_USER";

    private final Map<String, DemoUser> users = new LinkedHashMap<>();

    public DemoUserRegistry() {
        users.put("zhangsan", new DemoUser("zhangsan", "123456", "张三"));
        users.put("lisi", new DemoUser("lisi", "123456", "李四"));
        users.put("wangwu", new DemoUser("wangwu", "123456", "王五"));
    }

    public Optional<DemoUser> authenticate(String username, String password) {
        DemoUser user = users.get(username);
        if (user == null || !user.getPassword().equals(password)) {
            return Optional.empty();
        }
        return Optional.of(user);
    }

    public Optional<DemoUser> findByUsername(String username) {
        return Optional.ofNullable(users.get(username));
    }
}
