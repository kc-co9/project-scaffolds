# 架构与所有权

## 架构模式

领域模型持有业务不变量，application 编排用例，infrastructure 实现领域端口，interfaces 负责协议转换，bootstrap 组装运行应用。依赖方向指向领域抽象。

## 模块地图

- [application](${rootArtifactId}-application/README.md)
- [bootstrap](${rootArtifactId}-bootstrap/README.md)
- [admin-server](${rootArtifactId}-bootstrap/${rootArtifactId}-admin-server/README.md)
- [public-server](${rootArtifactId}-bootstrap/${rootArtifactId}-public-server/README.md)
- [common](${rootArtifactId}-common/README.md)
- [domain](${rootArtifactId}-domain/README.md)
- [infrastructure](${rootArtifactId}-infrastructure/README.md)
- [interfaces](${rootArtifactId}-interfaces/README.md)
- [admin-api](${rootArtifactId}-interfaces/${rootArtifactId}-admin-api/README.md)
- [interface-common](${rootArtifactId}-interfaces/${rootArtifactId}-interface-common/README.md)
- [public-api](${rootArtifactId}-interfaces/${rootArtifactId}-public-api/README.md)

## 运行边界

可执行应用的入口、默认端口和启动方式见 [README](README.md)。local / box / prod 必须配置数据库并在启动时完成连接校验，test 明确使用 H2；缓存与服务发现尚未默认接入。数据所有权、失败语义及真实 MySQL 验证由所属模块记录。共享模块不持有具体业务状态。

## 架构变更

修改公共契约、部署边界或数据所有权时，在设计文档中记录动机、备选方案、兼容性和验证方式，并同步所属模块的 README 与 AGENTS。架构是否合理需要独立 Review；当前 drift 只验证文档及模块结构，不能证明业务语义。
