# TodayHistory Spring Boot 3 Backend

自研轻量级 Spring Boot 3.3.5（Java 17）后端，**100% 兼容原有 Android 4 个聚合数据接口结构**，针对 **Serverless 冷启动、GC 停顿与字节码加载** 做了全链路优化，支持直接部署到 **阿里云函数计算 FC 3.0 / 腾讯云云托管 / SealOS / Docker** 等国内直连平台。

## 核心优化点

| 维度 | 方案 | 效果 |
| :--- | :--- | :--- |
| **Web 容器** | 移除 Tomcat，改用 **Undertow**（`io=2, worker=16`） | 内存与线程开销更低，冷启动更快 |
| **启动优化** | `lazy-initialization: true` + 关闭 JMX & Banner + 精简 JDK 17 `HttpClient` | 减少启动阶段 Bean 初始化与类加载 |
| **字节码优化** | 编译参数 `-parameters` + Docker 构建期 **AppCDS 字节码归档（`application.jsa`）** | 跳过重复字节码解析与验证，显著降低冷启动耗时 |
| **GC & JIT 优化** | `JVM_PROFILE=serverless` 默认启用 **SerialGC + `TieredStopAtLevel=1`（C1）+ 限制 Metaspace/CodeCache** | 小内存容器（512MB）低开销、无 C2 编译尖峰 |
| **数据与缓存** | 老黄历/十二时辰使用 `cn.6tail:lunar` 本地秒算；历史事件优先百度百科静态 JSON（维基兜底）+ Caffeine LRU & `/tmp` 缓存 | 零第三方 Key 成本，国内直连稳定 |

## 接口列表

- `GET /health`
- `GET /laohuangli/d?date=yyyy-MM-dd`
- `GET /laohuangli/h?date=yyyy-MM-dd`
- `GET /todayOnhistory/queryEvent?date=M/d`
- `GET /todayOnhistory/queryDetail?e_id=...`

## 本地构建与测试

```bash
cd backend
./gradlew test bootJar
java -jar build/libs/app.jar
```

## 部署到国内平台（阿里云 FC 3.0 示例）

1. 构建镜像并推送至阿里云容器镜像服务（ACR 个人版免费）：
   ```bash
   docker build --platform linux/amd64 -t <your-acr-registry>/todayhistory-api:v1 .
   docker push <your-acr-registry>/todayhistory-api:v1
   ```
2. 使用 Serverless Devs 部署 `s.yaml`：
   ```bash
   export FC_IMAGE_URI=<your-acr-registry>/todayhistory-api:v1
   s deploy
   ```
3. 将生成的公网 HTTPS 地址填入 Android 工程 `history_today-master/local.properties`：
   ```properties
   API_BASE_URL=https://<your-fc-domain>
   ```
   重新构建 APK 即可无缝从聚合数据切换至自研后端。

> 如需长期高并发常驻节点，可将环境变量改为 `JVM_PROFILE=throughput`（自动切换为 G1GC + 完整 C2 优化）。
