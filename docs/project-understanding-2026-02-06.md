# 项目理解沉淀（2026-02-06）

本文用于沉淀本次对 `assistantWithVideo` 的业务与工程梳理，方便后续开发、联调与交接。

## 1. 服务定位

- 应用类型：JHipster Microservice
- 领域目标：面向“视频学习助手”场景，提供上传、字幕、讲稿、问答、个人文件树能力。
- 与网关关系：通过 Consul 注册为 `assistantwithvideo`，由网关以 `/services/assistantwithvideo/**` 代理。

## 2. 核心业务流程

### 2.1 上传与自动处理

1. 客户端调用 `/api/videos/upload`
2. 服务保存视频记录并置状态 `PROCESSING`
3. 异步任务开始：
   - 视频转音频
   - 调用 STT 提取字幕并落库
   - 调用 LLM 生成讲稿并落库（版本化）
4. 成功状态：`COMPLETED`

### 2.2 失败与重试

- 失败状态：`SUBTITLE_FAILED` / `LECTURE_FAILED`
- 重试入口：`/api/videos/{id}/retry-process`
- 若字幕失败且缺少可恢复素材，流程会进入 `NEED_REUPLOAD`。

### 2.3 问答与讲稿迭代

- 提问入口：`/api/video-qas/ask`
- 回答生成依据：字幕 + 最新讲稿
- 讲稿更新入口：`/api/videos/{id}/ai-explain`
  - 当 prompt 包含“问答/更新讲稿/补充”等关键词时，进入 `QA_UPDATE` 模式
  - 否则默认按 `SUBTITLE` 模式生成。

## 3. 主要模块

- `VideoResource`：视频上传、查询、重试、AI 讲解生成
- `VideoAudioExtractService`：异步处理编排（状态机核心）
- `VideoQAService`：问答 prompt 构建与答案保存
- `LectureService`：讲稿版本管理（`isLatest` + version 递增）
- `FileNodeService`：个人文件树与目录操作

## 4. 数据模型概览

- `Video`：视频元信息与处理状态
- `Subtitle`：视频字幕文本
- `Lecture`：讲稿版本（来源类型：`SUBTITLE` / `QA_UPDATE` / `MANUAL`）
- `VideoQA`：问答记录
- `FileNode`：用户目录树节点（`FOLDER` / `FILE`）

## 5. 前端学习页协同

- 学习页由该服务远程暴露给网关。
- 页面结构：
  - 左：文件树
  - 中：讲稿与处理状态
  - 右：问答区
- 讲稿区会轮询处理状态并提供失败重试入口。

## 6. 本地运行建议

> 日期基准：本文编写于 **2026-02-06**。

1. 基础中间件建议由 `assistantGateway` 一侧统一启动，避免端口冲突（尤其 MySQL/Redis）。
2. 启动本服务：`run-dev.cmd`
   - 前端：`9061`
   - 后端：`8081`
3. 再启动网关并从 `9060` 访问。

## 7. 配置与安全建议

- 当前开发配置中存在敏感凭据直写（R2/STT/LLM）。
- 建议：
  - 全量迁移到环境变量或密钥管理
  - 立即轮换已暴露密钥
  - 补充 `.env.example` 与启动文档。

## 8. 后续优化方向

- 对异步处理链路增加统一任务 ID 与可观察性埋点。
- 对失败场景定义稳定错误码，前端按错误码引导用户重试/重传。
- 增加 E2E 回归场景：上传→生成→提问→更新讲稿。
