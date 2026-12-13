# 趣生活探店

趣生活探店是一个基于 Spring Boot 的本地生活与探店主题学习项目。项目提供店铺浏览、探店笔记、点赞、关注、关注动态、优惠券秒杀、用户签到和图片上传等功能，并重点演示 Redis 缓存在实际业务中的使用方式。

代码中的包名 `com.hmdp`、项目名 `hm-dianping` 和部分页面标题沿用了原教学项目的命名，仓库展示名称为“趣生活探店”。

## 功能模块

| 模块 | 主要功能 |
| --- | --- |
| 用户与登录 | 手机号验证码登录、登录状态校验、用户资料查询、按月签到及连续签到统计 |
| 店铺浏览 | 店铺分类、按分类分页查询、按名称搜索、店铺详情、新增和修改店铺接口 |
| 探店笔记 | 热门笔记、笔记详情、发布图文笔记、个人笔记、指定用户笔记 |
| 点赞与关注 | 笔记点赞/取消点赞、点赞用户排行、关注/取关、关注状态查询、共同关注 |
| 关注动态 | 发布笔记后向粉丝推送 Feed，按时间游标滚动加载已关注用户的笔记 |
| 优惠券 | 查询店铺优惠券、普通券、秒杀券、下单资格校验和异步创建订单 |
| 图片管理 | 探店笔记图片上传与删除，按哈希目录保存文件 |

评论模块目前保留了实体、Mapper、Service 和数据表，但接口尚未实现；店铺详情页中的评论内容为前端静态示例。

## 技术栈

| 类别 | 技术 |
| --- | --- |
| 开发语言 | Java 8 |
| 后端框架 | Spring Boot 2.3.12、Spring MVC |
| 数据访问 | MyBatis-Plus 3.4.3、MySQL |
| 缓存与并发 | Redis、Spring Data Redis、Redisson 3.15.6、Lua |
| 工具库 | Lombok、Hutool、Jackson |
| 前端 | HTML、CSS、Vue、Element UI、Axios |
| Web 服务器 | Nginx 1.18.0 |
| 构建工具 | Maven |

## 系统结构

```text
浏览器
  │
  ├── 静态页面 :8080
  │      │
  │      └── Nginx
  │             └── /api/** ──转发──> Spring Boot :8081
  │
  └── API 请求
         │
         ├── MySQL：业务数据、用户、店铺、笔记和订单
         └── Redis：登录令牌、缓存、点赞、关注、Feed、签到和秒杀
```

后端提供统一的 `/api` 接口服务。前端公共配置将 Axios 的 `baseURL` 设置为 `/api`，Nginx 在转发时移除 `/api` 前缀，再请求本机的 `8081` 端口。

## 项目结构

```text
qushenghuo_tandian/
├── src/main/java/com/hmdp/
│   ├── config/              # MVC、Redis、Redisson、MyBatis-Plus 配置
│   ├── controller/          # 用户、店铺、笔记、关注、优惠券等接口
│   ├── dto/                 # 登录、分页滚动和统一返回对象
│   ├── entity/              # 数据实体
│   ├── mapper/              # MyBatis-Plus Mapper
│   ├── service/             # 业务服务及实现
│   └── utils/               # 登录拦截、缓存、分布式锁、ID 生成等工具
├── src/main/resources/
│   ├── db/hmdp.sql          # 数据库结构及示例数据
│   ├── mapper/              # XML SQL
│   ├── seckill.lua          # 秒杀库存与下单资格校验脚本
│   ├── unlock.lua           # 分布式锁释放脚本
│   └── application.yaml     # 数据源、Redis 和日志配置
├── *.html                   # 登录、首页、店铺、笔记和个人中心页面
├── css/                     # 页面样式
├── js/                      # Vue、Element UI、Axios 和公共脚本
├── imgs/                    # 静态图片及用户上传图片目录
├── nginx-1.18.0/            # 前端静态服务和 API 反向代理配置
├── pom.xml                  # Maven 构建配置
└── README.md
```

## 核心实现

- **登录状态**：登录成功后生成 UUID Token，将用户信息写入 Redis Hash；请求通过 `authorization` 请求头携带 Token，由拦截器恢复用户信息并刷新有效期。
- **店铺缓存**：店铺详情使用 Redis 逻辑过期缓存；更新店铺时先更新数据库，再删除对应缓存。
- **点赞排行**：使用 Redis ZSet 保存笔记点赞用户，以点赞时间作为分值，支持查询最近点赞用户。
- **关注与 Feed**：使用 Redis Set 保存关注关系，通过集合交集计算共同关注；发布笔记时将笔记 ID 写入粉丝的 ZSet Feed。
- **滚动分页**：Feed 使用 ZSet 分值作为游标，结合相同时间戳偏移量避免分页重复或遗漏。
- **优惠券秒杀**：使用 Lua 脚本原子完成库存判断、一人一单校验、库存扣减、用户记录和订单消息投递；订单由 Redis Stream 异步消费。
- **签到统计**：使用 Redis BitMap 按用户和月份记录每日签到，并通过位运算统计截至当天的连续签到天数。
- **异步订单**：订单 ID 由 Redis 自增序列与时间戳组合生成，消费端使用 Redisson 锁保证同一用户不会重复下单。

## 运行环境

- JDK 8
- Maven 3.x
- MySQL 5.7 或与当前 `mysql-connector-java 5.1.47` 兼容的版本
- Redis 5.0 或更高版本（秒杀模块依赖 Redis Stream）
- Nginx（优先使用仓库内提供的 Windows 版本）

## 快速启动

### 1. 初始化数据库

先创建数据库：

```sql
CREATE DATABASE hmdianping
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;
```

再使用 UTF-8 编码导入 [hmdp.sql](src/main/resources/db/hmdp.sql)。

### 2. 修改后端配置

编辑 [application.yaml](src/main/resources/application.yaml)，将 MySQL 和 Redis 地址改为本机环境：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/hmdianping?useSSL=false&serverTimezone=UTC
    username: <你的数据库用户名>
    password: <你的数据库密码>
  redis:
    host: localhost
    port: 6379
```

图片上传目录在 [SystemConstants.java](src/main/java/com/hmdp/utils/SystemConstants.java) 中配置。当前值为原开发环境的绝对路径，运行前必须改成自己电脑上的静态资源 `imgs` 目录，例如：

```java
public static final String IMAGE_UPLOAD_DIR =
        "D:\\Java Project\\qushenghuo_tandian\\nginx-1.18.0\\html\\hmdp\\imgs\\";
```

### 3. 初始化秒杀消息流

首次测试优惠券秒杀功能前，需要创建 Redis Stream 消费组：

```bash
redis-cli XGROUP CREATE stream.orders g1 0 MKSTREAM
```

如果提示消费组已存在，可以跳过该命令。

### 4. 启动后端

确保 MySQL 和 Redis 已启动，在项目根目录执行：

```bash
mvn spring-boot:run
```

也可以先构建后再运行：

```bash
mvn clean package
java -jar target/hm-dianping-0.0.1-SNAPSHOT.jar
```

后端默认监听 `http://localhost:8081`。

### 5. 部署前端并启动 Nginx

将根目录中的 HTML、`css`、`js`、`imgs` 和 `favicon.ico` 复制到：

```text
nginx-1.18.0/html/hmdp/
```

然后启动 Nginx：

```powershell
cd .\nginx-1.18.0
.\nginx.exe
```

浏览器访问 `http://localhost:8080`。修改前端文件后通常只需刷新页面；修改 `nginx.conf` 后需要重启 Nginx。

停止 Nginx：

```powershell
.\nginx.exe -s stop
```

前端必须通过 Nginx 的 `/api` 反向代理访问后端，直接双击 HTML 文件无法正常调用接口。

## 默认接口模块

| 前缀 | 说明 |
| --- | --- |
| `/user` | 验证码、登录、当前用户、用户资料、签到 |
| `/shop` | 店铺详情、分类查询、名称搜索和店铺维护 |
| `/shop-type` | 店铺分类列表 |
| `/blog` | 笔记发布、详情、热门列表、点赞和个人动态 |
| `/follow` | 关注、取关、关注状态和共同关注 |
| `/voucher` | 优惠券与秒杀券查询、添加 |
| `/voucher-order` | 秒杀下单 |
| `/upload` | 笔记图片上传和删除 |

## 已知限制

- 手机验证码目前只输出到后端日志，没有接入真实短信服务。
- 退出登录接口尚未完成，评论接口也尚未实现。
- 秒杀消费者发送和读取使用的消息流是 `stream.orders`，但当前确认消息时使用了 `s1`；同时消费组不会随应用自动创建。完整测试秒杀订单消费前，需要先修正消息流名称并初始化消费组。
- 图片上传目录和数据库连接配置需要按本地环境修改。
- 这是一套学习示例，不适合直接部署为生产系统。

## 项目说明

本项目仅用于学习、研究和技术交流，**不可用于任何商业用途**。未经项目维护者书面授权，不得将本项目或其修改版本用于销售、收费服务、商业运营及以营利为目的的产品或服务。项目按“现状”提供，不保证其完整性、准确性或适用于特定用途；第三方框架、依赖、素材和服务仍分别遵守其各自的许可证或使用条款。源码使用许可详见 [LICENSE](LICENSE)。
