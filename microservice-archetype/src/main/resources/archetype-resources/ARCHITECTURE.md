# 架构与所有权

## 架构模式

模块按职责划分为：common、plugin、gateway、service、management、test。网关、业务服务和管理端独立运行；Facade 模块只持有契约，Server 持有实现。服务内部采用 DDD 分层，domain 保持框架无关。当前网关仅为工程扩展位置，尚无跨进程调用实现。

## 模块地图

- [common](${rootArtifactId}-common/README.md)
- [plugin](${rootArtifactId}-plugin/README.md)
- [gateway](${rootArtifactId}-gateway/README.md)
- [service](${rootArtifactId}-service/README.md)
- [service-facade](${rootArtifactId}-service/${rootArtifactId}-service-facade/README.md)
- [service-server](${rootArtifactId}-service/${rootArtifactId}-service-server/README.md)
- [management](${rootArtifactId}-management/README.md)
- [test](${rootArtifactId}-test/README.md)

依赖方向为 service / gateway / management → plugin → common，公共模块不反向依赖应用实现。test 集中验证模块边界。plugin 当前是技术集成扩展位置，接入数据源、缓存、锁、MQ、RPC、Session、Web 等能力时按职责拆分。

## 运行边界

可执行应用的入口、默认端口和启动方式见 [README](README.md)。local / box / prod 必须配置数据库并在启动时完成连接校验，test 明确使用 H2；缓存与服务发现尚未默认接入。数据所有权、失败语义及真实 MySQL 验证由所属模块记录。共享模块不持有具体业务状态。

## 架构变更

修改公共契约、部署边界或数据所有权时，在设计文档中记录动机、备选方案、兼容性和验证方式，并同步所属模块的 README 与 AGENTS。架构是否合理需要独立 Review；当前 drift 只验证文档及模块结构，不能证明业务语义。
