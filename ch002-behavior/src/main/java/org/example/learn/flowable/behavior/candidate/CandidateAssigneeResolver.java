package org.example.learn.flowable.behavior.candidate;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 模拟业务系统：根据申请人解析经理审批节点的候选人。
 */
@Component
public class CandidateAssigneeResolver {

    public static final String MANAGER_APPROVAL_TASK = "managerApprovalTask";

    public List<String> resolveManagerCandidates(String applicant) {
        if ("zhangsan".equals(applicant)) {
            return Arrays.asList("lisi", "wangwu");
        }
        if ("lisi".equals(applicant)) {
            return Collections.singletonList("wangwu");
        }
        return Collections.singletonList("lisi");
    }
}
