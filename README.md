# Project Scaffolds

Project Scaffolds 是一组面向 Spring 项目的 Maven Archetype，提供微服务、DDD 分层和贫血模型三种工程起点。通过 IntelliJ IDEA 或 Maven 命令创建项目后，可以获得独立的多模块工程、可启动应用、基础依赖、示例测试，以及供开发者和 AI 编码代理共同使用的 AI Harness。

所有模板统一使用 **JDK 21、Spring Boot 3.5.14、Maven 3.8.4+（低于 4）**。模块名称使用新项目的 artifactId 作为前缀，Java 源码放入指定包路径。各模板按自身架构定义模块职责、依赖方向与工程约定。

首次使用可以从「快速开始」创建项目，再根据「三种骨架」选择代码组织方式；希望使用 AI 协作开发时，继续阅读「AI Harness」。

## 目录

- [项目提供什么](#项目提供什么)
- [快速开始](#快速开始)
- [如何选择骨架](#如何选择骨架)
- [三种骨架](#三种骨架)
- [基础技术栈与依赖](#基础技术栈与依赖)
- [生成项目中的 AI Harness](#生成项目中的-ai-harness)
- [工程规范与示例代码](#工程规范与示例代码)
- [维护和验证模板](#维护和验证模板)
- [能力边界](#能力边界)
- [常见问题](#常见问题)

## 项目提供什么

生成的项目同时包含三部分：

| 部分 | 内容 | 作用 |
| --- | --- | --- |
| 应用骨架 | Maven 模块、启动类、配置入口、最小接口、公共响应类型 | 提供可构建、可启动的开发起点 |
| 工程验证 | 启动测试、部分架构测试、贫血模板的 Service 测试与 HTTP E2E | 为后续修改提供可重复的反馈 |
| AI Harness | 根与模块指引、架构文档、执行计划、验证脚本、报告和交接摘要 | 将上下文、任务状态和验证入口保存在项目中 |

本仓库与生成项目分别承担不同职责：

```text
project-scaffolds                         维护模板的仓库
    │
    ├── install.sh                       安装三个 Archetype，刷新本地目录
    │
    └── Maven / IDEA 创建项目
            │
            └── 新项目                   独立的 Maven 工程
                ├── 应用模块             编写业务和技术集成
                ├── 文档与执行计划       保存项目约定和任务状态
                └── scripts/verify.sh    检查、构建、测试、报告与交接
```

创建后的工程可以独立开发和维护，不依赖原始参考项目，也不需要将本仓库作为 Maven 父工程。模板更新影响后续新建项目，已有项目需要自行迁移。

## 格式和打包门禁

五套模板均内置 Spotless 2.43.0 / Google Java Format 1.24.0 AOSP，覆盖生产与测试 Java，清理未使用 import。`mvn spotless:check` 只检查，`mvn spotless:apply` 显式修复；`mvn clean verify` 包含格式门禁。创建项目后建议先执行一次 `mvn spotless:apply`：自定义基础包名会改变行长和 import 排序，Archetype 无法预知所有目标包名。

三套完整 Harness 提供 format、format-fix、packaging。full 在运行测试前检查格式，构建后校验 Boot Manifest、Start-Class、BOOT-INF 运行依赖和普通 JAR 布局，保持已有 classifier 命名，不修改部署产物约定。单模块不增加 Harness，在 Maven 构建中使用相同格式门禁；维护端生成验收也检查其最终 JAR。

format-fix 允许预期内容变化，不等于测试验收；format/full 不自动修复。包结构检查只证明产物布局，不代替生产启动验证。根 AGENTS.md 定义模板维护流程，各公共源码同步后才能进行冻结验收。

## 快速开始

### 1. 准备环境

| 工具 | 要求 | 用途 |
| --- | --- | --- |
| JDK | 21 | 编译、测试和运行生成项目 |
| Maven | 3.8.4 或更高，低于 4 | 安装模板、生成项目、执行构建 |
| Python | 3 | 运行 Harness 和模板生成检查 |
| Bash | 可执行脚本 | 调用安装和验证入口 |
| Git | 命令可用 | Harness 环境检查与交接状态摘要 |
| IntelliJ IDEA | 可选 | 通过 Maven Archetype 向导创建工程 |

先确认 `JAVA_HOME`、`PATH` 和 IDEA 的 Maven Runner 使用 JDK 21：

```bash
java -version
mvn --version
python3 --version
```

local / box / prod 启动必须配置数据库连接；test 环境显式使用 H2，构建测试无需外部 MySQL。Redis 或 Nacos 未默认接入。首次构建需要 Maven 能访问所配置的依赖仓库。

### 2. 安装 Archetype

在本仓库根目录执行：

```bash
bash scripts/install.sh
```

脚本执行 Maven `clean install`，将三个 Archetype 安装到当前 Maven 本地仓库，再使用固定版本的 Archetype 插件刷新 `archetype-catalog.xml`。扫描本地仓库时可能输出较多日志。

统一模板 groupId 为 `com.co.kc.scaffolds`，版本为 `1.0.0`：

| Archetype artifactId | 生成的架构 |
| --- | --- |
| `microservice-archetype` | common、plugin、gateway、service、management、test |
| `ddd-multi-module-archetype` | 多模块 DDD：common、domain、application、infrastructure、interfaces、bootstrap，包含 Harness |
| `ddd-single-module-archetype` | 单模块 DDD：一个 src 内按 interfaces、application、domain、infrastructure 分包，不包含 Harness |
| `anemic-multi-module-archetype` | 多模块贫血模型：common、persistence、manager、servers、test，包含 Harness |
| `anemic-single-module-archetype` | 单模块贫血模型：仅 src 内按职责分包，不包含 Harness |

### 3. 创建项目

#### 使用 IntelliJ IDEA

1. 打开 **File → New → Project → Maven Archetype**。旧版本 IDEA 可能位于 **Maven → Create from archetype**。
2. 选择本地目录（Local catalog）。如未显示，使用 **Manage Catalogs** 添加 Maven 本地仓库中的 `archetype-catalog.xml`；默认路径为 `~/.m2/repository/archetype-catalog.xml`。
3. 选择 `com.co.kc.scaffolds` 下的 Archetype，版本选择 `1.0.0`。也可以通过 **Add Archetype** 手动填写模板坐标；已安装到本地时无需填写远程 Repository URL。
4. 填写新项目的 `groupId`、`artifactId`、`version` 和 `package`。
5. 选择 JDK 21，创建项目并等待 Maven 导入完成。

IDEA 的 Maven 本地仓库必须与安装脚本一致。使用自定义 `settings.xml` 或 `localRepository` 时，需要同步 IDEA 设置。

#### 使用命令行

在准备存放新项目的父目录执行，不要在本仓库的 Maven 聚合工程内执行：

```bash
mvn org.apache.maven.plugins:maven-archetype-plugin:3.4.1:generate \
  -DarchetypeCatalog=local \
  -DarchetypeGroupId=com.co.kc.scaffolds \
  -DarchetypeArtifactId=microservice-archetype \
  -DarchetypeVersion=1.0.0 \
  -DgroupId=com.example \
  -DartifactId=order \
  -Dversion=0.0.1-SNAPSHOT \
  -Dpackage=com.example.order \
  -DinteractiveMode=false
```

更换 `archetypeArtifactId` 即可选择其他骨架。

| 参数 | 示例 | 含义 |
| --- | --- | --- |
| `archetypeGroupId` / `archetypeArtifactId` / `archetypeVersion` | `com.co.kc.scaffolds` / `microservice-archetype` / `1.0.0` | 选择已经安装的模板 |
| `groupId` | `com.example` | 新项目的 Maven groupId |
| `artifactId` | `order` | 新项目目录名和模块名前缀，如 `order-plugin` |
| `version` | `0.0.1-SNAPSHOT` | 新项目版本 |
| `package` | `com.example.order` | Java 基础包，可以与 groupId 不同 |

`artifactId` 建议使用小写字母、数字和连字符；`package` 必须是合法的 Java 包名。`rootArtifactId` 是生成器提供的内部变量，用于统一嵌套模块前缀，无需手动填写。

### 4. 验证并启动

进入新项目根目录执行：

```bash
cd order
bash scripts/verify.sh readiness
bash scripts/verify.sh full
```

`full` 会执行环境检查、Harness 自测、文档结构检查和 Maven `clean verify`，并检查实际测试报告。需要直接使用 Maven 时，也可以执行 `mvn clean verify`；该命令不包含 Harness 自测、文档检查和本机证据记录。

验证后，在 IDEA 中运行生成项目 README 列出的启动类，或运行构建产物：

| 骨架 | 默认应用与端口 | 可执行 JAR |
| --- | --- | --- |
| microservice | `GatewayApplication`：8080；`ServiceApplication`：8082；`ManagementApplication`：8083 | 对应模块 `target/<artifactId>-<version>-exec.jar` |
| ddd | `WebApplication`：8080；`AdminApplication`：8081 | 对应模块 `target/<artifactId>-<version>.jar` |
| anemic | `AppApplication`：8080；`AdminApplication`：8081 | 对应模块 `target/<artifactId>-<version>-exec.jar` |

不同生成项目可能使用相同端口，同时运行时需要调整配置。每个应用提供 `/actuator/health`；Web 应用提供 Knife4j 界面 `/doc.html` 和 OpenAPI `/v3/api-docs`；local / box / test 开启，prod 默认关闭。

## 极简单模块版：anemic-single-module

如果只需要一个 `src`，不需要 Maven 子模块和 AI Harness，选择 `anemic-single-module-archetype`。它基于贫血模型的 Controller → Service 职责，保留最少的 Web、参数校验、健康检查和 HTTP 测试。

```text
<项目名>/
├── pom.xml
├── README.md
├── .gitignore
└── src/
    ├── main/
    │   ├── java/<基础包路径>/
    │   │   ├── Application.java
    │   │   ├── controller/
    │   │   ├── service/
    │   │   ├── dto/
    │   │   ├── advice/
    │   │   ├── filter/
    │   │   └── persistence/
    │   │       ├── config/
    │   │       ├── dao/
    │   │       ├── entity/
    │   │       └── service/
    │   └── resources/application.yml
    └── test/java/<基础包路径>/ApplicationTest.java
```

IDEA 的 Add Archetype 填写 `com.co.kc.scaffolds:anemic-single-module-archetype:1.0.0`，Repository 留空。命令行创建时，将前面的 `archetypeArtifactId` 替换为 `anemic-single-module-archetype`。创建后执行 `mvn clean verify`、`mvn spring-boot:run`，无需运行 Harness。

JDK 21 和 Spring Boot 3.5.14 基线不变。内置持久化基类与 Demo Mapper / Service，运行时必须配置数据库；构建测试使用 H2。极简版不生成 `scripts`、`docs`、AGENTS 或独立管理端；以下关于三套完整模板的 AI Harness 说明不适用于极简版。

## 极简单模块 DDD：ddd-single-module

DDD 也提供单模块和多模块两种起点。`ddd-single-module-archetype` 只生成一个 POM 与 src，在基础包下按 interfaces、application、domain、infrastructure 分层；domain 内包含 model 和 repository 扩展位置。不生成 Harness、scripts、docs 或独立管理端。

```text
src/main/java/<基础包路径>/
├── Application.java
├── interfaces/
│   └── dto/
├── application/
├── domain/
│   ├── model/
│   └── repository/
└── infrastructure/
```

IDEA 添加坐标为 `com.co.kc.scaffolds:ddd-single-module-archetype:1.0.0`，Repository 留空。需要独立 Maven 层次和完整 Harness 时选择 `ddd-multi-module-archetype`。两者统一使用 JDK 21 和 Spring Boot 3.5.14；单模块版通过 `mvn clean verify`、`mvn spring-boot:run` 构建和启动。

## 如何选择骨架

| 骨架 | 适合的场景 | 业务逻辑归属 | 主要组织方式 |
| --- | --- | --- | --- |
| microservice | 网关、业务服务和管理端需要分别运行，计划按服务部署与演进 | 各服务内部的应用层和领域层 | 先按运行职责划分，再在服务内分层 |
| ddd | 业务状态、不变量和规则较复杂，需要明确领域所有权 | domain 表达领域规则，application 编排用例 | 将分层边界体现为 Maven 模块 |
| anemic | 常规后台、查询和数据处理，需要直接的 Controller / Service / DAO 分层 | Service 负责业务规则和事务，Entity / DTO 承载数据 | 按接口、业务处理和持久化职责组织 |

微服务和 DDD 可以同时使用：微服务决定服务之间的边界，DDD 组织服务内部的业务模型。贫血模型也需要明确的业务归属、事务和数据访问边界。选择时优先考虑实际业务和部署需要，避免仅为增加层次而拆模块。

## 三种骨架

以下 `<项目名>` 都会替换为创建时填写的 artifactId。

### microservice：按运行职责组织

```text
<项目名>/
├── <项目名>-common
├── <项目名>-plugin
├── <项目名>-gateway
├── <项目名>-service
│   ├── <项目名>-service-facade
│   └── <项目名>-service-server
├── <项目名>-management
└── <项目名>-test
```

| 模块 | 职责 |
| --- | --- |
| common | 共享契约、公共响应和工具，不依赖业务实现 |
| plugin | 通用技术集成扩展位置，后续可拆分数据源、缓存、锁、MQ、RPC、Session、Web 等能力 |
| gateway | 独立网关应用入口，后续接入路由、过滤和协议适配 |
| service | 聚合业务服务；当前包含最小 Facade 契约与服务实现 |
| service-facade | 对外接口与稳定 DTO，不依赖服务实现 |
| service-server | 应用启动和业务实现，内部预留 interfaces、application、domain、infrastructure 包 |
| management | 独立管理应用入口 |
| test | 集中维护跨模块架构测试 |

模块按职责命名。例如项目名为 `order` 时，模块为 `order-plugin`、`order-service` 等；具体业务服务和插件按新增职责命名。当前不生成 Broker。

运行模块通过公共契约协作，技术集成放在 plugin，common 保持稳定。现有 Facade 是进程内接口，网关代理、RPC、服务发现和跨进程调用需要后续接入。当前 plugin 是扩展位置，没有预置完整中间件实现。

模板带有 ArchUnit 检查：common / plugin 不依赖运行实现，Facade 不依赖 Server，domain 不依赖 Spring 和外层包；每类规则都包含违规负例。应用同时生成普通 JAR 供测试依赖和 `-exec.jar` 供启动，test 扫描真实生产类并排除负例。业务契约和跨进程语义仍需要专门测试与 Review。

### ddd：围绕领域模型分层

```text
<项目名>/
├── <项目名>-common
├── <项目名>-domain
├── <项目名>-application
├── <项目名>-infrastructure
├── <项目名>-interfaces
│   ├── <项目名>-interface-common
│   ├── <项目名>-public-api
│   └── <项目名>-admin-api
└── <项目名>-bootstrap
    ├── <项目名>-public-server
    └── <项目名>-admin-server
```

| 模块 | 职责 |
| --- | --- |
| common | 公共响应、契约和工具 |
| domain | 领域模型、不变量和端口，是业务规则的所有者 |
| application | 编排用例，协调领域行为与外部能力 |
| infrastructure | 实现存储、外部服务等技术适配 |
| interfaces | 聚合 public-api、admin-api、interface-common，负责协议适配 |
| bootstrap | 聚合前台与管理端启动应用，完成运行时组装 |

依赖方向指向领域抽象，Controller 将请求交给应用层，基础设施实现领域端口。前台和管理端共享 application、domain，两个启动入口不自动代表两个独立业务上下文。

当前示例提供项目信息接口、启动测试，以及位于 public-server 中的 DDD 架构门禁。门禁检查 domain 和 application 的依赖方向，并包含违规负例；扫描范围是该测试的 classpath。领域模型与存储实现需要随业务建立；没有单独的 test 聚合模块。

### anemic：以 Service 为中心

```text
<项目名>/
├── <项目名>-common
├── <项目名>-persistence
├── <项目名>-manager
├── <项目名>-servers
│   ├── <项目名>-public-server
│   └── <项目名>-admin-server
└── <项目名>-test
    ├── <项目名>-architecture-test
    └── <项目名>-e2e-test
```

两个 Server 各自组织 Controller、Service 和 DTO，共享 persistence 中的数据实体与数据访问能力。仅贫血多模块提供独立 manager 模块，用于外部 HTTP / SDK 等技术适配，默认依赖 common；业务 Service 协调 manager 与 persistence。其他四套模板不新增 manager 模块或占位包。Entity 主要承载数据，业务规则、权限判断与事务由 Service 负责。

```text
HTTP 请求
    ↓
Request DTO + 参数校验
    ↓
Controller                 协议适配
    ↓
Service                    业务判断、用例编排、事务
    ↓
DAO / Mapper               数据查询与写入（后续接入）
    ↓
Entity / 查询结果 → Response DTO → ApiResponse
```

当前 `POST /api/greetings` 示例只运行到 Service，包含参数校验、业务拒绝、统一响应和全局异常处理。两个 Server 的 MVC Advice 保留协议状态和响应头，Filter 提供同步 requestId 与 RT 日志，Logback 显式配置轮转，Actuator 记录 HTTP 指标但不默认公开 metrics。异步生命周期和生产轮转仍需专项验证。独立 HTTP E2E 覆盖正常请求、参数错误和业务拒绝；架构测试约束 Controller 与持久化层之间的依赖方向。

DAO / Mapper 和数据库是扩展位置。Mapper 已能承担数据访问职责时允许 Service 直接调用；只有组合查询或存储细节形成独立职责时才增加 DAO。详细约定见 [DAO 与持久化规范](anemic-multi-module-archetype/src/main/resources/archetype-resources/docs/references/DAO_GUIDE.md)。

## 默认 API 限流

五套模板的应用默认使用 Guava RateLimiter 对 `/api` 与 `/api/**` 执行单进程总量限流，默认 100 permits/s，使用非阻塞 tryAcquire。超限返回 HTTP 429 和 ApiResponse（RATE_LIMITED），不进入 Controller。RATE_LIMIT_ENABLED 可关闭，RATE_LIMIT_PERMITS_PER_SECOND 调整速率，配置位于 application.yml，环境文件命名仍为 local / box / test / prod。

OPTIONS、Actuator、OpenAPI 与静态资源不参与限流。请求日志 Filter 在限流前运行，因此拒绝响应仍带 requestId 并记录状态。Guava 使用平滑突发许可，速率不是严格固定窗口；多实例各自计数，总容量随实例数增加，不替代用户配额、分布式限流或上游网关防护。该默认值是起点，部署前按负载调整。

## HTTP 返回与异常处理

五套模板的应用均内置 ResultAdvice 和 ErrorAdvice，使用统一的 ApiResponse（code、message、data）与 BusinessException。ResultAdvice 仅包装项目 Controller 的普通 JSON，已有包装、String、byte[]、Resource、流式响应、ResponseEntity、ProblemDetail、JsonNode、附件和空响应不改写；Actuator 与 OpenAPI 保持框架协议。

ErrorAdvice 保留 Spring MVC 异常的 HTTP 状态与响应头，不把错误统一转成 200。输入错误返回 400，示例业务拒绝返回 409，未预期异常返回稳定的 500，不向客户端暴露异常详情。DDD domain 不直接依赖 HTTP 错误类型，具体业务错误的 HTTP 状态由应用 / 接口边界决定。

公共实现和协议测试维护在 scripts/web，通过 `python3 scripts/sync-web.py` 同步，完整验证会使用 `--check` 检查漂移。说明见 [Web 返回规范](scripts/web/README-section.md)。

## 日志配置

五套模板的所有可执行应用均内置 logback-spring.xml 和 RequestLoggingFilter。local / box / prod 使用 UTF-8 控制台与滚动文件日志，test 只输出控制台；LOG_PATH 控制目录，LOGGING_LEVEL_ROOT 控制级别。文件按日期和 100MB 大小滚动，保留 14 天、总归档上限 2GB。

日志包含应用名、requestId、线程及消息。同步 HTTP Filter 校验或生成 X-Request-Id，写入 MDC 并返回响应头；完成后恢复上下文，只记录方法、路由模板、状态与耗时，不输出原始 URL、查询参数和请求体。异步、跨线程、跨服务链路传播及部署环境的滚动清理仍需专项验证，不默认引入 SkyWalking。

公共日志模板、Filter 和正反例测试保存在 scripts/logging，通过 `python3 scripts/sync-logging.py` 同步，`--check` 检查漂移，完整验证会检查日志源码同步与生成结果。

## Lombok 与 MapStruct 示例

五套模板均配置 Lombok 1.18.42、MapStruct 1.5.5.Final 和 lombok-mapstruct-binding 注解处理器。BaseEntity、DemoEntity、DatasourceProperties 使用 @Getter / @Setter，DemoService 使用 @RequiredArgsConstructor；不对带密码的配置类使用 @Data，也不机械替换 Java record 或领域不变量。

持久化所属层提供 transformer/DemoTransformer 和 dto/DemoRecordDto，使用 Transformer 命名，演示将 DemoEntity（包括 BaseEntity 继承字段）映射为不可变 DTO，使用 Spring componentModel 与 ReportingPolicy.ERROR。DemoService.findActiveDtoByBusinessCode 展示实际调用；转换器与 MyBatis Mapper 分包，生成实现不纳入源码维护。集成测试验证转换器 Bean 注入及映射结果。

## 基础技术栈与依赖

父 POM 统一使用 Spring Boot 3.5.14，并通过 Maven Enforcer 要求 JDK 21 和 Maven `[3.8.4,4)`。编译使用 `release=21`，Bean Validation 使用 `jakarta.validation`。

| 能力 | 默认配置 | 使用说明 |
| --- | --- | --- |
| Spring Web、参数校验、Actuator | 按 Web 应用或接口模块声明 | 支持示例接口、输入校验与健康检查 |
| AOP、springdoc 2.8.15、Knife4j UI 4.5.0 | 所有 Web 应用声明 | Knife4j 页面为 /doc.html；prod 关闭文档并拦截访问 |
| Jackson | common 声明 | 包含 databind、Java Time、参数名支持 |
| SLF4J、Commons Lang / Collections、Guava | common 声明 | 提供日志接口与常用工具 |
| Lombok | common 使用 provided；父 POM 配置处理器 | 其他模块使用其注解时应自行声明依赖 |
| MapStruct | application 或相应 Server 声明 | 父 POM 配置处理器及 Lombok binding |
| JUnit、AssertJ、Mockito 等测试工具 | 通过 Spring Boot Starter Test 引入 | 测试依赖使用 test scope |
| MyBatis / MyBatis-Plus | 持久化所属层默认引入 MyBatis-Plus Boot 3 Starter 与 JSQLParser | 内置五字段 BaseEntity、乐观锁、防全表写入和分页插件 |
| MySQL JDBC 驱动 | runtime 引入 | local / box / test / prod 环境中通过变量配置连接 |
| Druid 1.2.27 | 持久化所属层引入 | 显式创建 DruidDataSource，绑定 app.datasource，应用关闭时释放连接池 |
| ShardingSphere JDBC 5.5.2 | 持久化所属层引入 | DB_MODE=sharding 时使用规则包装 Druid |
| H2 | runtime | ShardingSphere 元数据类型依赖，同时用于 test 环境，不替代 MySQL 验收 |
| Redisson | 父 POM 管理版本 | 按缓存接入需要声明依赖 |
| MySQL、Spring Data Redis、Caffeine | 版本沿用 Spring Boot BOM | 当前未默认接入外部服务 |

`dependencyManagement` 只管理版本；MyBatis-Plus Starter、JSQLParser 和 MySQL 驱动已在各模板持久化所属层实际声明。Starter 已包含 MyBatis，不重复叠加普通 MyBatis Starter。其他缓存或 RPC 仍按需求接入。

五套模板内置 `BaseService<M, T>`，继承 MyBatis-Plus ServiceImpl，提供 CRUD、分页、Wrapper、存在性查询和空集合安全的批量操作；批量方法使用 Spring 事务。基类属于持久化技术层，业务应用服务与 DDD domain 不继承它。具体子类用 @Service 注册，业务事务仍由用例所属层控制。

五套模板的 BaseEntity 使用自增 Long id、Instant createTime / updateTime、Long isDeleted（0 / 行主键）、@Version Long version（初始 0）。时间由数据库默认值维护。微服务放在 plugin.datasource，DDD 放在 infrastructure.mybatis，多模块贫血放在 repository，单模块贫血放在 persistence；领域对象不继承 ORM 基类。

配置统一按 local / box / test / prod 命名，application.yml 默认选择 local。local / box / prod 必须提供 DB_URL、DB_USERNAME、DB_PASSWORD；test 明确使用 H2，仅供测试。通过 `mvn spring-boot:run -Dspring-boot.run.profiles=local` 选择环境，多模块工程在所属应用模块执行。数据源、Mapper、DemoService 无条件装配，不用 enabled 条件静默跳过；连接初始化与校验失败直接阻止启动。DB_MODE=druid（默认）或 sharding 选择数据源，非法值报错；微服务通过 SHARDING_CONFIG_LOCATION 指定独立规则文件；其余四套模板将规则合并到 application-local/box/test/prod.yml 的 app.datasource.sharding.rules-yaml 多行块，不生成单独规则文件。内嵌分片表达式使用 `$->{...}` 避免 Spring 占位符冲突，默认 SINGLE 示例不代表已经实现业务分片。Mapper 接口使用 @Mapper，XML 放在 resources/mapper。内置可删除的 DemoEntity、DemoMapper 和 mapper/demo/DemoMapper.xml，示范 BaseMapper CRUD、resultMap、自定义参数绑定查询与逻辑删除过滤；sql/demo-ddl.sql 提供需人工审核执行的 MySQL 建表参考，不随应用启动执行，不新增公开的数据库 CRUD 接口。

PersistenceTest 用明确配置的 H2 验证主键、时间映射、乐观锁、逻辑删除和全表更新拦截，MySQL 特有语义仍需真实数据库测试。deleteById 不应被视为自动带版本保护；要求版本控制的删除须显式带版本条件。

## 生成项目中的 AI Harness

AI Harness 是随工程生成的一套协作约定、验证工具和任务记录。它让开发者和 AI 编码代理从项目文件获取架构事实，通过统一命令验证修改，并在中断或交接后恢复任务。

### 五个子系统如何对应到项目

| 子系统 | 项目中的入口 | 解决的问题 |
| --- | --- | --- |
| Instruction：指引 | 根与模块 AGENTS、ARCHITECTURE、模块 README、工程规范 | 从哪里开始读，哪个模块拥有职责，修改应遵守什么规则 |
| Tools：工具 | verify.sh、harness.py、Maven、已有测试 | 如何重复执行检查，如何获得成功或失败反馈 |
| Environment：环境 | readiness、POM、应用配置 | 本机工具与 JDK 是否满足当前工程要求 |
| State：状态 | PROGRESS、设计记录、执行计划 | 当前目标是什么，已完成什么，下次从哪里继续 |
| Feedback：反馈 | 测试报告、.harness 结果、独立 Review | 哪些检查已执行，结果是否对应当前内容，还有什么未验证 |

Harness 本身不调用模型，也不自动启动 AI 代理。使用支持仓库指引的编码代理，或在会话中指定读取这些文件，即可围绕同一份项目事实开展工作。

### 文档各自保存什么

```text
生成项目根目录/
├── README.md                      环境、模块、构建和启动入口
├── ARCHITECTURE.md                依赖方向、边界和所有权
├── AGENTS.md                      AI 工作流程与上下文路由
├── PROGRESS.md                    当前任务和活跃计划的索引
├── <模块>/
│   ├── README.md                  模块职责和聚焦验证命令
│   └── AGENTS.md                  模块局部开发规则
├── docs/
│   ├── references/                编码、测试、SQL、Review、Git、CI、Harness 等规范
│   ├── design-docs/               设计记录模板与索引
│   ├── exec-plans/
│   │   ├── TEMPLATE.md            执行计划模板
│   │   ├── active/                正在进行的计划
│   │   └── completed/             已完成的计划
│   ├── PLANS.md                   计划维护规则
│   ├── SECURITY.md                安全约束与后续接入要求
│   └── RELIABILITY.md             可靠性约束与后续接入要求
├── scripts/
│   ├── verify.sh                  统一命令入口
│   ├── harness.py                 检查、结果记录与报告实现
│   └── test-harness.py            Harness 自身的正反例测试
└── .harness/                      本机生成的验证证据，已被 Git 忽略
```

根文档负责全貌，模块文档负责局部事实，规范负责重复使用的规则，执行计划负责当前任务。`.harness` 可以重建；需求、设计决定和恢复状态应保存在项目文档中。

### 一次开发任务如何进行

1. 读取根 `AGENTS.md`、`PROGRESS.md` 和 `ARCHITECTURE.md`，确认当前任务与模块所有权。
2. 读取受影响模块的 README / AGENTS，以及对应的编码、测试或 SQL 规范。
3. 运行 `readiness`。跨模块变更、公共契约调整或新增运行组件时，从执行计划模板建立计划，并在 PROGRESS 中登记。
4. 明确目标、文件范围、验收条件和聚焦验证命令，再修改实现与所属文档。
5. 先执行受影响模块的测试；失败时根据首个错误缩小问题范围。涉及集成修改时，在内容定稿后执行 `full`。
6. 在计划中记录实际命令、结果、未验证边界和下一步；完成后归档计划并更新 PROGRESS。
7. 交接时运行 `handoff`，由下一位开发者或代理结合计划和本机证据继续工作。

执行计划提供 `not_started`、`active`、`blocked`、`passing` 状态，约定同一计划至多一个任务 active。计划在里程碑后分别维护已实现、聚焦验证、独立 Review、最终验收及演示读写范围。这些状态需要维护者更新，脚本不会自动管理任务或证明验收条件已经全部满足。

可给编码代理这样的任务入口：

```text
先读取 AGENTS.md、PROGRESS.md、ARCHITECTURE.md 和目标模块的 README / AGENTS。
明确本次需求的所属模块、文件范围和验收条件，再实现功能。
跨模块工作按 docs/PLANS.md 建立执行计划。
修改后执行合适的聚焦验证与 full，记录实际结果、剩余问题和恢复步骤。
```

### 验证命令

以下命令均在**生成项目根目录**执行。不要与本仓库用于验证三个模板的 `scripts/verify.sh` 混淆。

| 命令 | 实际执行内容 | 适用时机 |
| --- | --- | --- |
| `bash scripts/verify.sh readiness` | 检查 java、mvn、git 可用，核对 Java 主版本与 POM，展示 Maven 环境 | 首次开发、环境切换 |
| `bash scripts/verify.sh drift` | 检查每个模块的 README / AGENTS、聚合模块无生产 Java、Markdown 本地文件链接 | 文档或模块结构修改 |
| `bash scripts/verify.sh module <module-artifactId>` | 对指定模块及依赖执行 Maven test，记录本次实际测试；无测试时标为 build-only | 局部代码修改 |
| `bash scripts/verify.sh self-test` | 执行 Harness 正反例自测 | 修改检查器后 |
| `bash scripts/verify.sh quick` | drift 与跳过测试的 compile | 开发中的快速反馈 |
| `bash scripts/verify.sh full` | readiness、自测、drift、clean verify，检查 Surefire 测试报告 | 集成修改的完整本地验证 |
| `bash scripts/verify.sh report` | 汇总本机结果，重算内容指纹与 fresh 状态 | 查看已有验证证据 |
| `bash scripts/verify.sh handoff` | 生成 report，并记录 Git 状态和任务入口 | 会话中断、交接 |

专项验证命令：

| 命令 | 实际执行内容 |
| --- | --- |
| `bash scripts/verify.sh architecture` | 三种模板均支持；clean test 只选择架构测试，无实际用例则失败 |
| `bash scripts/verify.sh e2e` | clean test 只选择 HTTP E2E；当前只有贫血模板提供用例，其他模板执行会因无用例失败 |

例如生成项目名为 `order`、使用 microservice 模板时：

```bash
bash scripts/verify.sh module order-service-server
bash scripts/verify.sh full
bash scripts/verify.sh report
bash scripts/verify.sh handoff
```

`module` 接受当前 Maven reactor 中的完整 artifactId。`quick` 会跳过测试，不能作为交付验收。`report` 和 `handoff` 汇总已有结果，不会重新运行测试。构建应串行执行，避免多个进程同时写入相同的 `target` 目录。并行实施需划分文件所有权并安排稳定验收窗口。只交付部分范围时，按生成项目 Git Guide 的隔离快照流程验证并核对暂存内容；隔离通过不代表原工作区整体通过。

### 如何判断验证结果是否仍然有效

每次检查记录开始时间、状态、模块、耗时及运行前后的项目内容指纹：

| 文件 | 内容 |
| --- | --- |
| `.harness/runs/<runId>/result.json` | 每次独立运行的完整记录，保留历史 |
| `.harness/runs/<runId>/output.log` | 实际子命令及 stdout / stderr |
| `.harness/verifications/<mode>.json` | 非模块模式最近一次运行结果 |
| `.harness/verifications/module--<artifactId>.json` | 各模块最近结果，互不覆盖 |
| `.harness/report.json` | 各模式结果和当前 fresh 状态 |
| `.harness/handoff.md` | Git 状态与任务入口摘要 |
| 各模块 `target/surefire-reports/TEST-*.xml` | Maven 测试报告 |

内容指纹覆盖项目文件路径和内容，排除 `.git`、`.idea`、`.harness`、`target`、`__pycache__`、`node_modules`、`dist`、`logs` 和根 `.pi/loops`。其他 `.pi` 配置及项目自身文档仍参与检查。源码、POM 或文档变化后，旧结果会变为 `fresh=false`；运行期间内容变化会标记为 `incomplete` 并返回失败退出码。

`fresh=true` 只说明记录对应当前文件内容且运行期间内容稳定，与成功或失败状态独立。记录包含命令退出码、环境及本次更新的测试报告路径、数量和摘要；无实际测试的 module 运行标为 `verificationKind=build-only`。环境信息用于追溯，不证明外部服务或第三方依赖没有变化，也不代表通过了独立 Review。

运行开始会写入 running 状态，SIGINT / SIGTERM 会保存 incomplete 并停止子进程组。锁文件阻止多个 Harness 同时运行；SIGKILL 或断电可能留下 running 记录与锁，应确认进程停止后清理。信号处理面向 macOS / Linux，Windows 使用 WSL。长期需要保留的失败原因、证据路径和结论应记录到执行计划中。

### 自动检查与人工判断的分工

| 内容 | 当前自动检查 | 仍需测试或 Review |
| --- | --- | --- |
| 模块指引与文档链接 | 文件存在、相对文件链接有效、聚合模块无生产 Java | 文档是否符合实现、标题锚点是否正确 |
| 编译与应用装配 | Maven 构建、已有启动测试、健康端点 | 业务场景、外部服务和部署环境 |
| 微服务依赖边界 | common / plugin、Facade 和 domain 的包依赖规则及负例 | 跨服务契约、数据所有权与业务语义 |
| DDD 依赖方向 | domain 与 application 向内依赖的规则及负例 | 测试 classpath 之外的模块与真实领域行为 |
| 贫血模型分层 | Controller / Service / repository 等约定包的 ArchUnit 规则及负例 | 业务归属、事务、反射或其他间接依赖 |
| 贫血模型 HTTP 行为 | greetings 示例的正常、参数错误、业务拒绝路径 | 新增接口及其真实数据链路 |
| 计划和设计 | 提供模板与文件入口 | 需求覆盖、状态维护、设计取舍与验收结论 |

各模板的具体规则以随项目生成的 Harness Guide 为准：

- [微服务 Harness Guide](microservice-archetype/src/main/resources/archetype-resources/docs/references/HARNESS_GUIDE.md)
- [DDD Harness Guide](ddd-multi-module-archetype/src/main/resources/archetype-resources/docs/references/HARNESS_GUIDE.md)
- [贫血模型 Harness Guide](anemic-multi-module-archetype/src/main/resources/archetype-resources/docs/references/HARNESS_GUIDE.md)

## 工程规范与示例代码

每个模板的 `docs/references/index.md` 汇总编码、测试、SQL、Review、Git、CI 和 Harness 规范。约定按架构适配：DDD 强调领域所有权，贫血模型强调 Service 与数据访问职责，微服务强调契约与实现隔离。

规范文档中包含尚需人工判断的 Review-only 规则。SQL 规范不意味着已接入数据库，CI 规范也不意味着已配置可运行的远程流水线。新增稳定规则时，应同步更新所属文档，并为适合自动化的规则补充正反例。

贫血模板的接口示例使用 Request / Response DTO、Bean Validation、ApiResponse 和全局 Advice。参数错误映射为 HTTP 400，演示业务拒绝映射为 HTTP 409；实际业务应按自己的 HTTP 语义选择状态码。`GET /api/info` 保留简单信息响应，Actuator 使用原生协议，不自动套统一响应包装。

持久化规范覆盖分页上界、稳定排序、写入行数、唯一约束、乐观锁和事务回滚。当前未接入真实数据库，也没有 SQL 自动检查器；这些行为在引入存储后需要真实数据库集成测试验证。

## 维护和验证模板

### 仓库布局

```text
project-scaffolds/
├── pom.xml                              三个 Archetype 的 Maven 聚合入口
├── microservice-archetype/
├── ddd-multi-module-archetype/
├── ddd-single-module-archetype/
├── anemic-multi-module-archetype/
├── anemic-single-module-archetype/
├── scripts/
│   ├── harness-runtime.py               三套模板共用的 Harness 源码
│   ├── harness-contracts.py             共用正反例自测
│   ├── harness-guide.md                 共用 Harness 说明
│   ├── sync-harness.py                  同步到模板，或使用 --check 检查漂移
│   ├── install.sh                       安装模板并刷新本地目录
│   ├── verify.sh                        生成三个项目并执行完整验证
│   ├── check-generated.py               包路径、变量替换、模块引用及基线检查
│   └── test-harness.py                   生成项目 Harness 的正反例检查
└── .verification/                       本机生成与验证输出，已被 Git 忽略
```

每个 Archetype 的 `src/main/resources/archetype-resources/` 保存待生成的 POM、代码、配置、文档和脚本；`src/main/resources/META-INF/maven/archetype-metadata.xml` 描述模块、文件过滤和 Java 包路径处理。修改模板源码时，应同时维护生成描述和文档引用。Harness 公共实现、自测和说明在 scripts 中维护，执行 `python3 scripts/sync-harness.py` 同步到三套模板；完整验证首先使用 `--check` 拒绝未同步的内容。生成项目仍然自包含。

### 完整验证

在**本仓库根目录**执行：

```bash
JAVA21_HOME=/path/to/jdk21 bash scripts/verify.sh
```

脚本依次执行：

1. 使用 JDK 21 安装三个模板并刷新本地 Archetype 目录。
2. 为每个模板生成不同 Maven 坐标和 Java 包名的独立示例项目。
3. 在生成项目中运行 Harness `full`、`report`、`handoff`。
4. 检查参数替换、Java 包路径、模块引用和 JDK / Spring Boot 基线；微服务额外检查顶层模块命名。
5. 执行 Harness 正反例检查及指定模块的聚焦测试。

输出保存在 `.verification/run.*`。当前三种模板合计提供 7 个应用的随机端口启动与健康检查；贫血模板还包含 Service、架构和 HTTP E2E 测试。不要将固定的历史测试数量作为新业务的验收标准。

模板已通过本机命令行生成和端到端验证；IDEA 图形界面的创建向导尚未进行实机验证。

### 修改后如何使用新版模板

修改完成后执行完整验证，或按修改范围先做聚焦检查。仅需重新安装时执行：

```bash
bash scripts/install.sh
```

IDEA 后续新建项目会使用本地已安装的模板。当前仍使用 `1.0.0` 坐标，本地重装会更新该坐标下的内容；正式分发和多人使用时，需要维护明确的模板版本。

## 能力边界

当前项目提供可运行的工程起点和本地协作工作流。已内置 Druid、MyBatis-Plus 与 ShardingSphere 数据源接线，运行环境必须提供数据库配置；尚未接入缓存、鉴权、RPC、服务发现或完整网关代理；管理端没有访问控制实现，部署前需要补齐。

生成内容不包含参考项目中的聊天、短链、广告、账号或权限业务，也不复制原项目的运行配置、凭据或未提交改动。参考项目只用于提炼模块职责和工程实践。

Harness `full` 表示当前模板已有的本地检查与测试通过。真实业务 E2E、数据库正确性、安全、容量、HA 和生产验收，需要根据新项目需求建立专项验证。当前没有实时链路测试、自动 AI 质量评分、自动部署或自动独立评审能力。

## 常见问题

### IDEA 中找不到 Archetype

先确认安装脚本执行成功，再核对 IDEA 的 Maven home、`settings.xml` 和本地仓库路径。添加实际仓库中的 `archetype-catalog.xml`，或使用 Add Archetype 填写固定模板坐标。

### 模板坐标与新项目坐标有什么区别

`com.co.kc.scaffolds:microservice-archetype:1.0.0` 用来选择模板。新项目的 groupId、artifactId、version 和 package 由创建者填写，决定生成工程的命名与源码位置。无需沿用模板维护者的项目命名或包名前缀。

### 为什么 readiness 与 Maven 检查的 JDK 不一致

`readiness` 检查 PATH 中的 `java` 并展示 `mvn --version`，Maven Enforcer 检查实际运行 Maven 的 JDK。核对 `JAVA_HOME`、PATH 和 IDEA Maven Runner，统一为 JDK 21。

### 修改了文档，为什么旧报告变成 fresh=false

文档也参与内容指纹。旧报告仍保留历史结果，但已不对应当前文件内容。纯文档修改通常运行 drift 即可；需要声明当前内容通过完整验证时，应在内容定稿后运行 full。

### 可以直接删除示例代码吗

可以按业务需求替换最小接口、greetings 示例和 package-info 扩展位置。删除或移动代码时同步更新测试、模块文档和架构规则，再执行对应验证。

### 可以只运行 Maven 吗

可以，生成项目是独立的 Maven 工程。`mvn clean verify` 负责构建与测试；Harness 在此基础上增加上下文约定、文档结构检查、检查器自测和内容关联的验证记录。
