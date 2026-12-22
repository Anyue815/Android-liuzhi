# 榴知（Liuzhi）· Android 客户端

移动软件开发课程期末项目，面向四川凉山会理石榴种植户的 Android 原生客户端。

- 产品名称：**榴知**
- 包名：`com.liuzhi.android`
- 技术路线：Kotlin + XML 布局 / ViewBinding + MVVM + Repository
- 最低系统：Android 7.0（API 24）
- 后端：复用现有 `liuzhi` Node.js 服务，不在本仓库重写后端

## 仓库关系

| 仓库 | 作用 |
|---|---|
| **本仓库 `Android-liuzhi`** | Android 客户端源码、课程文档、客户端测试与交付材料 |
| [Anyue815/liuzhi](https://github.com/Anyue815/liuzhi) | 现有后端、MySQL、知识库、推荐与 RAG 服务（只读复用） |

后端接口、字段与业务口径以 `docs/requirements/榴知_Android客户端_需求规格说明书.docx` 和现有后端源码为准。客户端不重新实现推荐打分，不直接访问数据库与模型。

## 目录结构

```text
Android-liuzhi/
├─ app/
│  ├─ build.gradle.kts
│  └─ src/main/
│     ├─ AndroidManifest.xml
│     ├─ java/com/liuzhi/android/
│     │  ├─ MainActivity.kt
│     │  ├─ ui/common/          # 通用状态视图、主题组件（成员2）
│     │  ├─ ui/feature/         # 按模块分包的页面与 ViewModel（成员1–5）
│     │  ├─ data/remote/        # ApiService、拦截器、SSE、DTO（成员1维护公共层）
│     │  ├─ data/local/         # SessionStore（成员3）、地块摘要 Room（成员2）
│     │  ├─ domain/model/       # 领域模型
│     │  └─ util/               # 权限、格式化、图片处理
│     └─ res/                   # 布局、颜色、主题、图标、网络安全配置
├─ docs/
│  ├─ requirements/             # 需求规格说明书
│  ├─ presentation/             # 期末项目汇报 PPT
│  └─ 团队分工与协作规范.md
├─ gradle/wrapper/              # Gradle Wrapper
├─ build.gradle.kts
├─ settings.gradle.kts
└─ gradle.properties
```

## 快速开始

### 环境

- Android Studio（支持 AGP 9.4 / compileSdk 37）
- JDK 17 或 21
- Android SDK Platform 37、Build-Tools 36.0.0
- 本机首次打开时，Android Studio 会提示配置 SDK；也可手动创建 `local.properties`（已被 `.gitignore` 忽略）：

```properties
sdk.dir=D\:\\Android\\sdk
```

### 编译

```bash
./gradlew :app:assembleDebug
```

Windows 使用：

```powershell
.\gradlew.bat :app:assembleDebug
```

`app/build/outputs/apk/debug/app-debug.apk` 为调试安装包。

### 后端地址

| 环境 | 基础地址 | 说明 |
|---|---|---|
| debug（本机） | `http://127.0.0.1:3000` | 真机通过 USB 调试可执行 `adb reverse tcp:3000 tcp:3000` |
| debug（模拟器） | `http://10.0.2.2:3000` | Android 模拟器访问宿主机 |
| staging | `http://106.52.196.104` | 线上演示环境，HTTP 明文已加入 `network_security_config.xml` 白名单 |
| prod | `https://liuzhi815.cn` | 留待备案与 HTTPS 完成后启用 |

登录账号可使用 `demo / 123456`，或按需求文档的手机号 + 短信验证码流程注册。接口响应统一为 `{ code, message, data }`；登录态使用 `Authorization: Bearer <token>`。

## 当前状态

- 已建立可编译运行的 Android 工程底座（`assembleDebug` 通过）。
- 启动页为占位页，16 个页面按 `docs/团队分工与协作规范.md` 分工迁移开发。
- 课程交付基线文档：`docs/requirements/榴知_Android客户端_需求规格说明书.docx`、`docs/presentation/榴知_Android客户端_期末项目汇报.pptx`。
- 一周内交付时，按 [`docs/团队分工与协作规范.md`](docs/团队分工与协作规范.md) 第 10 节“一周冲刺版执行方案”执行。

## 协作约定

- 默认分支 `main`，不直接推送 `main`；每人使用 `feat/成员X-模块名` 分支，通过 Pull Request 合入。
- `ui/common`、`data/remote`、根目录 Gradle 配置由成员1统一维护；其他成员需要改动时先提 PR 说明。
- 后端字段或接口需要调整时，由成员1在 `Anyue815/liuzhi` 确认并同步，客户端不得用假数据掩盖接口缺口。
- 详细分工、交付物、里程碑与验收标准见 [`docs/团队分工与协作规范.md`](docs/团队分工与协作规范.md)。
- 敏感信息（`local.properties`、签名文件、`.env`）不入库。