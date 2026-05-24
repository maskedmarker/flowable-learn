

```text
# 1. 启动流程
curl -X POST http://localhost:8080/leave/start \
  -H "Content-Type: application/json" \
  -d '{"applicant":"zhangsan","manager":"lisi","hr":"wangwu","days":3,"reason":"家中有事"}'


# 2. 张三提交 → 3. 李四审批(approved=true) → 4. 王五 HR 备案
curl "http://localhost:8080/leave/tasks?assignee=zhangsan"
curl -X POST http://localhost:8080/leave/tasks/{taskId}/complete

curl "http://localhost:8080/leave/tasks?assignee=lisi"
curl -X POST http://localhost:8080/leave/tasks/{taskId}/complete \
  -H "Content-Type: application/json" \
  -d '{"variables":{"approved":true}}'

curl "http://localhost:8080/leave/tasks?assignee=wangwu"
curl -X POST http://localhost:8080/leave/tasks/{taskId}/complete
```


```text
curl -X POST http://localhost:8080/leave/start \
  -H "Content-Type: application/json" \
  -d '{"applicant":"zhangsan","manager":"lisi","hr":"wangwu","days":3,"reason":"家中有事"}'
  
{"processInstanceId":"5de96077-5728-11f1-b6bf-00155d59b098","processDefinitionId":"leaveApproval:1:2748cba6-5723-11f1-b6bf-00155d59b098"}   


 curl "http://localhost:8080/leave/tasks?assignee=zhangsan"
[{"processInstanceId":"5de96077-5728-11f1-b6bf-00155d59b098","taskName":"提交请假申请","assignee":"zhangsan","taskId":"5debf891-5728-11f1-b6bf-00155d59b098"}]      


curl -X POST http://localhost:8080/leave/tasks/5debf891-5728-11f1-b6bf-00155d59b098/complete




curl "http://localhost:8080/leave/tasks?assignee=lisi"
[{"processInstanceId":"5de96077-5728-11f1-b6bf-00155d59b098","taskName":"经理审批","assignee":"lisi","taskId":"06937a46-5729-11f1-b6bf-00155d59b098"}]  

curl -X POST http://localhost:8080/leave/tasks/06937a46-5729-11f1-b6bf-00155d59b098/complete
{"timestamp":"2026-05-24T04:42:15.310+00:00","status":500,"error":"Internal Server Error","message":"","path":"/leave/tasks/06937a46-5729-11f1-b6bf-00155d59b098/complete"}  


curl "http://localhost:8080/leave/tasks?assignee=wangwu"




curl http://localhost:8080/leave/instances/5de96077-5728-11f1-b6bf-00155d59b098/current-node
```
