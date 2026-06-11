# AI 考研备考助手

> 基于微信小程序 + Spring Boot + AI 大模型的智能化考研备考系统

---

## 📋 项目简介

AI 考研备考助手是一款面向**考研备考人群**的轻量化微信小程序，以考生错题数据为核心驱动，结合大模型 API（DeepSeek + 千问视觉），实现**错题管理、知识缺陷诊断、个性化考研试题生成、在线答题与自动批改**全流程功能。系统无需自建题库、无需复杂算法，通过 AI 完成智能诊断与试题生成，为考研备考提供个性化、高效率、轻量化的刷题与测评工具。

---

## 🏗️ 技术栈

| 层级        | 技术                  | 版本  |
| ----------- | --------------------- | ----- |
| 后端框架    | Spring Boot           | 3.2.5 |
| JDK         | Java                  | 17    |
| 数据库      | MySQL                 | 8.0+  |
| ORM         | MyBatis Plus          | 3.5.7 |
| API 文档    | SpringDoc OpenAPI     | 2.5.0 |
| 前端框架    | 微信小程序原生        | -     |
| AI 文本模型 | DeepSeek Chat         | -     |
| AI 视觉模型 | 通义千问 Qwen-VL-Plus | -     |

---

## 📁 项目结构

```
Code/
├── backend/                          # 后端服务（Spring Boot）
│   ├── src/main/java/com/ai/postgraduate/
│   │   ├── common/                   # 通用组件
│   │   │   ├── Result.java           # 统一返回封装
│   │   │   └── GlobalExceptionHandler.java  # 全局异常处理
│   │   ├── config/                   # 配置类
│   │   │   ├── CorsConfig.java       # 跨域配置
│   │   │   ├── MyBatisPlusConfig.java # MyBatis Plus 配置
│   │   │   └── WebMvcConfig.java     # Web MVC 配置
│   │   ├── controller/               # REST API 控制层
│   │   │   ├── UserController.java           # 用户认证
│   │   │   ├── ErrorQuestionController.java  # 错题管理
│   │   │   ├── DiagnosisController.java      # AI 诊断
│   │   │   ├── ExamPaperController.java      # 试题生成
│   │   │   └── AnswerRecordController.java   # 答题记录
│   │   ├── service/                  # 业务逻辑层
│   │   │   ├── impl/
│   │   │   │   ├── DeepSeekAiServiceImpl.java  # AI 服务实现
│   │   │   │   ├── UserServiceImpl.java
│   │   │   │   ├── ErrorQuestionServiceImpl.java
│   │   │   │   ├── DiagnosisServiceImpl.java
│   │   │   │   ├── ExamPaperServiceImpl.java
│   │   │   │   ├── AnswerRecordServiceImpl.java
│   │   │   │   └── WeChatServiceImpl.java     # 微信登录服务
│   │   │   ├── AiService.java        # AI 服务接口
│   │   │   ├── WeChatService.java    # 微信服务接口
│   │   │   └── ...
│   │   ├── mapper/                   # 数据访问层
│   │   ├── entity/                   # 数据库实体
│   │   │   ├── User.java
│   │   │   ├── ErrorQuestion.java
│   │   │   ├── Diagnosis.java
│   │   │   ├── ExamPaper.java
│   │   │   └── AnswerRecord.java
│   │   └── AiPostgraduateApplication.java  # 启动类
│   ├── src/main/resources/
│   │   └── application.yml           # 应用配置文件
│   ├── uploads/                      # 上传文件存储（图片保存目录）
│   │   ├── avatars/                  # 用户头像
│   │   └── error_images/             # 错题图片
│   ├── pom.xml                       # Maven 构建配置
│   └── target/postgraduate-1.0.0.jar # 构建产物
│
├── frontend/                         # 前端（微信小程序）
│   ├── pages/                        # 页面组件
│   │   ├── login/                    # 登录页面（微信一键登录）
│   │   ├── index/                    # 首页
│   │   ├── errorQuestion/            # 错题管理页面
│   │   ├── diagnosis/                # AI 诊断页面
│   │   ├── examPaper/                # 试题生成与答题
│   │   │   ├── index                 # 试题生成（学科选择）
│   │   │   └── detail                # 答题页面
│   │   ├── answerRecord/             # 答题记录
│   │   │   ├── index                 # 记录列表
│   │   │   └── detail                # 记录详情
│   │   └── profile/                  # 个人中心
│   ├── utils/                        # 工具函数
│   │   ├── api.js                    # API 请求封装
│   │   ├── util.js                   # 通用工具
│   │   └── markdown.js               # Markdown 渲染
│   ├── images/                       # 图标资源
│   ├── app.js                        # 应用入口
│   ├── app.json                      # 页面路由与 TabBar 配置
│   ├── app.wxss                      # 全局样式
│   └── project.config.json           # 项目配置
│
├── 功能模块设计.md                    # 功能模块设计文档
├── 接口文档.md                        # API 接口文档
├── 需求分析文档.md                     # 需求分析文档
├── 数据库表设计.md                     # 数据库设计文档
└── 测试用例设计.md                     # 测试用例文档（45个用例）
```

---

## 🧩 核心功能模块

### 1. ✅ 用户认证模块

- **微信一键登录**：基于微信官方登录 API，使用 `openid` 实现用户唯一标识
- **登录状态持久化**：Token 存储，未登录自动跳转登录页
- **数据横向隔离**：用户只能访问自己的数据

### 2. 📝 错题管理模块

- **拍照识别**：上传图片，调用千问视觉 AI 自动识别题目内容（支持多题同时识别）
- **手动录入**：支持填写题干、错误答案、正确答案、做题备注
- **学科分类**：支持数学、计算机网络、数据结构、操作系统、计算机组成原理等多学科
- **列表管理**：展示错题历史列表，支持单条删除

### 3. 🔍 AI 知识诊断模块

- **综合分析**：结合错题（含错误答案）和答题记录进行深度分析
- **学科隔离**：按学科分类进行针对性诊断，避免跨学科数据污染
- **智能诊断报告**：返回薄弱知识点和详细的 AI 分析报告
- **历史诊断记录**：支持查询历史诊断记录

### 4. 📄 个性化试题生成模块

- **智能薄弱点提取**：优先使用诊断记录，其次分析错题数据，最后使用默认薄弱点
- **学科隔离**：严格按所选学科生成试题，不会出现跨学科污染问题
- **题型配置**：支持**选择题、填空题、解答题**三种题型，每种题型可独立配置题量
- **卡片式呈现**：试题以卡片形式呈现，选择题目选项为可点击按钮

### 5. ✍️ 答题与自动批改模块

- **多种答题方式**：选择题点击选项作答，填空/解答题文本输入
- **AI 自动批改**：智能评分，返回逐题详细解析
- **结果持久化**：答题结果同步保存至答题记录
- **记录管理**：支持答题记录删除

### 6. 👤 个人中心模块

- **个人信息展示**：头像、昵称展示与修改
- **入口导航**：历史试题、答题记录、诊断记录查询入口
- **退出登录**：清除登录状态

---

## 🗄️ 数据库设计

系统共 5 张表，最简设计原则：

| 表名             | 实体类        | 说明     | 核心字段                                                                                      |
| ---------------- | ------------- | -------- | --------------------------------------------------------------------------------------------- |
| `user`           | User          | 用户信息 | id, openid, nickname, avatar                                                                  |
| `error_question` | ErrorQuestion | 错题记录 | id, user_id, content, subject, question_type, wrong_answer, correct_answer, remark, image_url |
| `diagnosis`      | Diagnosis     | 诊断记录 | id, user_id, **subject**, weak_points, analysis                                               |
| `exam_paper`     | ExamPaper     | 试卷记录 | id, user_id, title, content                                                                   |
| `answer_record`  | AnswerRecord  | 答题记录 | id, user_id, paper_id, score, correct_count, wrong_count, ref_count, details                  |

> **更新说明**：`diagnosis` 表新增 `subject` 字段，支持按学科隔离诊断记录，避免跨学科数据污染。

---

## 🚀 快速启动

### 1. 环境准备

- JDK 17+
- Maven 3.8+
- MySQL 8.0+
- 微信开发者工具

### 2. 后端启动

```bash
# 1. 创建数据库
mysql -u root -p
CREATE DATABASE IF NOT EXISTS ai_postgraduate DEFAULT CHARSET utf8mb4;
USE ai_postgraduate;

# 2. 执行建表语句（详见 数据库表设计.md）

# 3. 修改配置（application.yml）
#    - 修改 MySQL 账号密码
#    - 配置 AI API Key
#    - 配置微信小程序 AppID 和 AppSecret

# 4. 构建并启动
cd backend
mvn clean package
java -jar target/postgraduate-1.0.0.jar

# 或使用 IDEA 直接运行 AiPostgraduateApplication.java
```

### 3. 前端启动

```bash
# 1. 打开微信开发者工具
# 2. 导入 frontend 目录
# 3. 修改 utils/api.js 中的 BASE_URL 为后端地址
#    - 开发者工具调试: http://localhost:8080
#    - 真机调试: http://电脑局域网IP:8080
# 4. 点击编译预览
```

### 4. AI API 配置

在 `application.yml` 中配置：

```yaml
ai:
  deepseek:
    api-key: sk-your-deepseek-api-key # DeepSeek API Key
    model: deepseek-chat
    base-url: https://api.deepseek.com
  vision:
    enabled: true
    api-key: sk-your-qwen-api-key # 千问视觉 API Key
    base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
    model: qwen-vl-plus
```

### 5. 微信小程序配置

在 `application.yml` 中配置：

```yaml
wechat:
  app-id: wx-your-app-id # 微信小程序 AppID
  app-secret: your-app-secret # 微信小程序 AppSecret
  code2session-url: https://api.weixin.qq.com/sns/jscode2session
```

> **获取方式**：登录 [微信公众平台](https://mp.weixin.qq.com/) → 开发 → 开发设置

---

## 🔗 API 接口一览

| 模块 | 接口                        | 方法 | 说明         |
| ---- | --------------------------- | ---- | ------------ |
| 用户 | `/api/user/login`           | POST | 微信登录     |
| 用户 | `/api/user/info`            | GET  | 获取用户信息 |
| 用户 | `/api/user/logout`          | POST | 登出         |
| 用户 | `/api/user/uploadAvatar`    | POST | 上传头像     |
| 错题 | `/api/error/extract`        | POST | 图片识别题目 |
| 错题 | `/api/error/add`            | POST | 添加错题     |
| 错题 | `/api/error/list`           | GET  | 获取错题列表 |
| 错题 | `/api/error/delete`         | POST | 删除错题     |
| 诊断 | `/api/ai/diagnose`          | POST | AI 知识诊断  |
| 诊断 | `/api/ai/diagnosis/history` | GET  | 诊断历史     |
| 试题 | `/api/ai/paper/generate`    | POST | 生成试题     |
| 试题 | `/api/ai/paper/list`        | GET  | 试卷列表     |
| 答题 | `/api/answer/submit`        | POST | 提交批改     |
| 答题 | `/api/answer/saveRecord`    | POST | 保存答题记录 |
| 答题 | `/api/answer/history`       | GET  | 答题历史     |
| 答题 | `/api/answer/delete`        | POST | 删除记录     |

---

## 📊 核心业务流程

```
用户登录（微信一键登录，openid 唯一标识）
    ↓
上传错题图片 → AI识别题目 → 保存错题（按学科分类）
    ↓
AI知识诊断（按学科隔离分析错题+答题记录）
    ↓
生成个性化试题（智能薄弱点提取：诊断→错题→默认）
    ↓
在线答题（选择题点击/填空解答题输入）
    ↓
提交答案 → AI自动批改 → 显示得分与解析
    ↓
答题结果同步至答题记录 → 反馈到下次诊断
```

---

## 🔧 关键技术实现

### 1. 微信登录流程

```
前端 wx.login() 获取临时 code
        ↓
后端调用微信 jscode2session API 获取 openid
        ↓
用 openid 查询/创建用户（同一微信号 openid 不变）
        ↓
返回登录成功（Token）
```

### 2. 学科隔离机制

```
用户选择学科 → 查询该学科的诊断记录/错题 → 生成针对性试题
                          ↓
                     数据完全隔离
                          ↓
                 数学试题只看数学数据
                 408试题只看408数据
```

### 3. 智能薄弱点提取优先级

```
1. 查询该学科最新诊断记录 → 使用诊断薄弱点
        ↓
2. 查询该学科错题 → AI分析错题提取薄弱点
        ↓
3. 使用默认薄弱点（如"数学基础知识"）
```

---

## 📐 测试情况

系统已设计 **45 个测试用例**，覆盖：

| 测试类型   | 数量 | 覆盖范围                                       |
| ---------- | ---- | ---------------------------------------------- |
| 功能测试   | 15   | 用户认证、错题管理、AI诊断、试题生成、答题记录 |
| 性能测试   | 5    | AI识别响应、并发处理、大数据量                 |
| 兼容性测试 | 5    | 微信版本、设备类型、网络环境                   |
| 易用性测试 | 5    | 界面布局、操作流程、错误提示                   |
| Web测试    | 3    | API文档、静态资源、跨域                        |
| 接口测试   | 10   | 所有核心API                                    |
| 安装测试   | 2    | 后端部署、前端配置                             |

---

## 📝 开发说明

- **后端启动类**：`AiPostgraduateApplication.java`
- **API 文档**：启动后端后访问 `http://localhost:8080/swagger-ui.html`
- **前端入口**：`frontend/app.js`
- **图片上传路径**：`backend/uploads/`（头像：`avatars/`，错题图片：`error_images/`）

---

## 📄 配套文档

| 文档                              | 说明                       |
| --------------------------------- | -------------------------- |
| [需求分析文档](./需求分析文档.md) | 项目背景、功能与非功能需求 |
| [功能模块设计](./功能模块设计.md) | 系统功能架构与模块间关系   |
| [数据库表设计](./数据库表设计.md) | 数据表结构、关系、建表SQL  |
| [接口文档](./接口文档.md)         | API 接口规范与详细说明     |

---

## 📃 许可证

本项目仅供学习交流使用。
