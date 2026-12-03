# ${rootArtifactId}-test

测试聚合入口，管理架构检查与 HTTP E2E。

## Harness 用法

在项目根目录执行：

```bash
bash scripts/verify.sh full
```

本模块不放生产 Java。新增规则必须覆盖正反例；新增 E2E 应说明真实组件和替身边界。参考 [Harness Guide](../docs/references/HARNESS_GUIDE.md)。启动装配测试留在 Server，业务单元测试放在所属模块。
