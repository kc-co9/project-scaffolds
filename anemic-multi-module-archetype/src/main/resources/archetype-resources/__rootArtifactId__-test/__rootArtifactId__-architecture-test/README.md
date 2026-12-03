# ${rootArtifactId}-architecture-test

统一检查贫血模型包依赖、共享模块边界及前台/管理端隔离。

## Harness 用法

在项目根目录执行：

```bash
bash scripts/verify.sh architecture
```

本模块不放生产 Java。新增规则必须覆盖正反例；新增 E2E 应说明真实组件和替身边界。参考 [Harness Guide](../../docs/references/HARNESS_GUIDE.md)。启动装配测试留在 Server，业务单元测试放在所属模块。
