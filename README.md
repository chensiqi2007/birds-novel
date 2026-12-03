# Time Novel

#### 介绍
Time Novel 是一个小说建站系统，提供书城、分类排行、章节阅读和个人书架，支持后台推荐管理和分布式内容采集。


#### 软件架构
| 模块 | 职责 |
| --- | --- |
| `time-novel-web` | 读者站和小说接口，默认端口 `20100` |
| `time-novel-admin` | 管理后台，默认端口 `20101` |
| `time-novel-job` | 采集任务、队列和阅读统计 |
| `time-novel-service` | 共享业务逻辑和 MongoDB 数据访问 |
| `time-novel-common` | 公共模型、工具和基础依赖 |

前台从仓库根目录的 `templates/` 加载主题，默认使用 `we`。前台、后台和采集服务通过 MongoDB 和 Redis 共享数据及任务状态。

#### 阅读外观

在 **我的 → 设置** 或章节工具栏的 **Aa** 中打开阅读外观，无需登录。可跟随系统明暗模式，选择预设、设置自定义底色和字号，也可以选用本机图片并调整遮罩；更改会即时预览，可随时恢复默认。

偏好与压缩后的背景图片仅保存在当前浏览器，不上传、不跨设备同步。刷新或切换章节后会继续使用原设置，清除站点数据后会恢复默认。`we` 和 `default` 共同使用 `templates/shared/static/reader/` 中的样式和脚本。


#### 技术选型

| 技术                 | 说明                                                         
| -------------------- | ---------------------------
| SpringBoot           | Spring应用快速开发脚手架  
| WebMagic             | 爬虫框架
| Hutool               | 简化开发工具包
| ikanalyzer           | 分词器
| MongoDb              | 数据库
| Shiro                | 安全框架  
| Redis                | 分布式缓存                                                
| Redisson             | 实现rpc远程调用、消息队列、延迟消息队列、topic                                     
| Lombok               | 简化对象封装工具                                                                               
| Thymeleaf            | 模板引擎     
| Layui                | 前端UI   
| Vue                  | 前端UI 
| Vant                 | 前端UI
| Pear Admin           | 前端UI  

#### 开发计划
- [x] 0.1
    - [x] 数据采集-任务执行
    - [x] 数据采集-插队任务
    - [x] wap模板
    - [x] 阅读数据统计
    - [x] 后台管理-推荐管理
    - [x] 后台管理-采集规则管理
- [ ] 0.2
    - [ ] 采集优化
- [ ] 0.3
    - [ ] app
- [x] 0.2 已完成
    - [x] 后台管理-数据统计展示
    - [x] 后台管理-上传书籍
    - [x] 后台管理-采集监控
    - [x] 后台管理-用户管理


#### 项目演示站
项目演示站（待完善）

###### 前端展示

首页：

![首页](https://img-blog.csdnimg.cn/e4a58943acd24ddc969d1167e8cf18c7.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_11,color_FFFFFF,t_70,g_se,x_16)

分类：

![分类](https://img-blog.csdnimg.cn/0e9673573a7c43038e375e819278513a.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_11,color_FFFFFF,t_70,g_se,x_16)

排行：

![排行](https://img-blog.csdnimg.cn/77ecca52f61e4e44bb891b3b82b63945.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_11,color_FFFFFF,t_70,g_se,x_16)

书架：

![书架](https://img-blog.csdnimg.cn/8d98a02c80fd4d6a97863cf9feb1a796.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_11,color_FFFFFF,t_70,g_se,x_16)

用户登录：

![用户登录](https://img-blog.csdnimg.cn/2b8e7145b33f4488903ebbe0daff066e.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_11,color_FFFFFF,t_70,g_se,x_16)

简介：

![简介](https://img-blog.csdnimg.cn/2c8727265ea94b20a3962f77df537f91.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_11,color_FFFFFF,t_70,g_se,x_16)

阅读：

![阅读](https://img-blog.csdnimg.cn/ce771ce51bb047b592a9c5cf7503485e.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_11,color_FFFFFF,t_70,g_se,x_16)

章节目录：

![章节目录](https://img-blog.csdnimg.cn/fae7022867aa4621ac85ab13a726b42d.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_11,color_FFFFFF,t_70,g_se,x_16)

###### 后台管理

登录：

![登录](https://img-blog.csdnimg.cn/f0f8fc5a0b634f59938562b90934ecbf.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_20,color_FFFFFF,t_70,g_se,x_16)

推荐设置：

![推荐设置](https://img-blog.csdnimg.cn/9109889d02fb458b9a03743df9f3517c.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_20,color_FFFFFF,t_70,g_se,x_16)

书籍查询：

![书籍查询](https://img-blog.csdnimg.cn/1fde1f3e875d42b19263f2a8a027d013.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_20,color_FFFFFF,t_70,g_se,x_16)

规则管理：

![规则管理](https://img-blog.csdnimg.cn/8beda25d5ba044f7abf33552d72004db.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_20,color_FFFFFF,t_70,g_se,x_16)

规则新增、复制：

![规则新增](https://img-blog.csdnimg.cn/40a04d793ad34d4388958aedeb5a81db.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_20,color_FFFFFF,t_70,g_se,x_16)

xpath规则测试：

![xpath规则测试](https://img-blog.csdnimg.cn/9c7b4488e6024fa3ab1e021f7c88d402.png?x-oss-process=type_d3F5LXplbmhlaQ,shadow_50,text_Q1NETiBA6Kej5b-n5bCP56ul5a2Q,size_20,color_FFFFFF,t_70,g_se,x_16)

#### 本地构建与启动

1. 准备 JDK 11、Maven 3.8 或更新版本，以及本地 MongoDB 和 Redis 实例。
2. 启动前通过环境变量或 Spring Boot 启动参数指定自己的 `spring.data.mongodb.uri`、`spring.redis.host`、`spring.redis.port`、`spring.redis.password` 和 `jwt.tokenSecretKey`。不要使用仓库里旧的连接信息或密钥。使用本机目录存放图片时，也可覆盖 `novelImagePath`。
3. 从仓库根目录执行 `mvn -DskipTests package`。已有的集成测试会连接外部服务，先配置隔离的测试环境再运行。
4. 在仓库根目录分别启动前台和后台（每条命令使用一个终端）：

   ```shell
   java "-Dloader.path=target/time-novel-lib" -jar time-novel-web/target/time-novel-web.jar
   java "-Dloader.path=target/time-novel-lib" -jar time-novel-admin/target/time-novel-admin.jar
   ```

   前台：<http://localhost:20100>；后台：<http://localhost:20101>。

#### 公告与站长推荐

- **站点管理 → 公告管理**：编辑一条书城首页公告。勾选「在书城首页发布」并保存即可上线；取消勾选后再保存即可下线，内容会保留在后台。
- **书籍管理 → 站长推荐**：按书名搜索已有书籍，在对应推荐类型下添加或移除。站长推荐显示在书城首页，书荒推荐仍用于原有随机推荐。

前后台须连接同一套 MongoDB 和 Redis。公告使用新集合 `siteAnnouncement`，首次保存时创建，无需迁移已有数据。

#### 数据统计、上传书籍与采集监控

- **工作空间 → 数据统计**：实时汇总书籍、章节、正文、读者、采集规则数量，并展示累计阅读/点击/收藏、分类分布、热门书籍与最近更新。数据来自 MongoDB，取不到数据时列表显示为空。
- **书籍管理 → 上传书籍**：录入书名、作者、分类等元信息，正文使用富文本编辑器（TinyMCE），可切换到 HTML 源码并支持预览，保存后可生成可用于阅读的换行与标题等网页排版。上传会写入 `novel`、`chapter`、`content`、`novelConver`，并刷新相关缓存；同名书籍会被拒绝，正文中的 `<script>`、`<iframe>` 会被移除。
- **采集管理 → 采集监控**：展示各采集规则的启用状态、初始化状态、采集间隔，以及每条规则累计入库的书籍数与章节数；支持启用、停用与「立即采集」。立即采集为异步触发，采集服务未运行时不会阻塞后台，页面每 15 秒自动刷新一次。

#### 用户管理

- **用户管理 → 用户列表**：按账号或昵称搜索读者，可按状态筛选。列表展示收藏数、阅读历史条数与注册时间，并支持查看详情（收藏书籍与最近阅读记录）。
- **账号操作**：可启用/禁用、重置密码、注销账号。禁用后该账号无法登录；注销为软删除（`user.isActive=0`），账号从列表消失且无法登录，收藏与阅读历史仍保留在库中。
- **密码存储**：读者密码沿用 MD5 存储。重置时留空由后台随机生成，结果只在弹窗中显示一次，请自行记录。

#### 采集器（爬虫）

采集由 WebMagic 驱动，规则存于 MongoDB `crawlerRule`，实际抓取由 `time-novel-job` 模块执行；前后台与采集模块通过 Redis 的队列与远程服务通信，因此启用采集前必须先启动 job 模块。

- **新增采集器**：`采集管理 → 规则管理` 支持三种方式——工具栏「新增」逐项填写、行内「导出」拿到 JSON 后修改再由「导入采集器」粘贴导入、或直接粘贴一份完整配置导入。导入的采集器默认停用，需要手动启用。
- **规则字段**：列表规则负责从列表页取书籍地址（`getUrlListRule` / `getUrlRule`），信息规则负责书籍元数据与章节列表，内容规则负责章节正文；`sourceUrl` 中的 `[pageNo]` 是页码占位符。
- **执行流程**：启用规则后后台通过 Redisson 远程服务通知 job，job 依次抓取列表页 → 详情页 → 章节页，并把 `novel`、`chapter`、`content` 写入 MongoDB。
- **授权提醒**：请只采集你有权采集的来源。仓库自带的 `crawlerRuleInit.json` 仅作规则示例，其中示例站点可能已失效或未获授权，启用前请自行确认。

如需采集模块，先检查数据库和 `crawlerRuleInit.json` 中启用的规则，确认目标来源已授权再启动：

```shell
java "-Dloader.path=target/time-novel-lib" -jar time-novel-job/target/time-novel-job.jar
```

从旧版迁移时，更新启动脚本中的模块名、JAR 名和依赖目录名。改名不需要迁移已有的 MongoDB 数据或 Redis 键。


#### 催更邮箱

caobincoding@163.com


#### 赞赏支持

- 开源不易，且行且珍惜。
- 您的赞赏与鼓励，意见及建议是我最大的动力

![打赏码.png](https://s2.loli.net/2022/02/08/AxEF3LIK9vJrp7P.png)


#### 免责声明
本项目仅供学习，请勿用于商业盈利。
因使用本系统而引致的任何意外、疏忽、合约毁坏、诽谤、版权或知识产权侵犯及其所造成的任何损失，本人概不负责，亦概不承担任何民事或刑事法律责任。

