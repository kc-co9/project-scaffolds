# CI 接入

流水线应复用本地 `bash scripts/verify.sh full`，不要在同一流水线先重复执行 full 已覆盖的测试。当前未绑定 GitHub、云效或其他平台。

1. 检出完整工程，安装根 POM 指定的 JDK、Maven 3.8.4+、Python 3、Bash 和 Git。
2. 执行 `bash scripts/verify.sh full`，保留原退出码；失败不得由后续报告命令覆盖。
3. 无论成功失败，执行 `bash scripts/verify.sh report`，归档终端构建日志、`.harness` 和各模块 Surefire XML。
4. 缓存 Maven 依赖，不将旧 target 测试产物作为本轮通过证据。

凭据通过 CI 密钥注入，外部集成测试使用独立隔离环境。报告缺失或进程被中止时保留 incomplete，不伪造新成功记录。
