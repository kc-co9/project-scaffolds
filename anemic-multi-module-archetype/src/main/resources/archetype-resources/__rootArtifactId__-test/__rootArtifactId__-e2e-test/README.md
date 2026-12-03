# ${rootArtifactId}-e2e-test

通过随机端口真实 HTTP 验证请求经过 Controller 与 Service 后返回结果。当前没有数据库或跨服务链路。

## Harness 用法

在项目根目录执行：

```bash
bash scripts/verify.sh e2e
```

本模块不放生产 Java。新增规则必须覆盖正反例；新增 E2E 应说明真实组件和替身边界。参考 [Harness Guide](../../docs/references/HARNESS_GUIDE.md)。启动装配测试留在 Server，业务单元测试放在所属模块。
