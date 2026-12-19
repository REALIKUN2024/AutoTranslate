# Auto Translate

作者：[REALIKUN2024](https://github.com/REALIKUN2024) · 仓库：[REALIKUN2024/AutoTranslate](https://github.com/REALIKUN2024/AutoTranslate)

让 Minecraft 里的英文和语言文本自动显示为简体中文的客户端模组。

Auto Translate 在渲染文字时接入 DeepSeek（OpenAI 兼容 Chat Completions）翻译，译文会写入本地缓存，同样的文本下次直接显示中文。支持 **Forge、Fabric、NeoForge**，覆盖 **Minecraft 1.20.1 – 26.4**。

> 纯客户端模组：只需要安装在客户端，不需要安装到服务器。

## 支持的版本

请下载与你的 Minecraft 版本和模组加载器一致的那个 JAR，**每次只放一个**。

| Minecraft | Forge | Fabric | NeoForge | Java |
|---|---|---|---|---|
| 1.20.1 | 1.20.1-47.x | Fabric API 0.92.2+1.20.1 | — | 17 |
| 1.21.1 | — | Fabric API 0.102.0+1.21.1 | 21.1.172 | 21 |
| 26.1.2 | — | Fabric API 0.155.3+26.1.2 | 26.1.2.124 | 25 |
| 26.2 | — | Fabric API 0.161.0+26.2 | 26.2.0.93 | 25 |
| 26.3 | — | Fabric API 0.164.0+26.3 | 26.3.0.95 | 25 |
| 26.4 | — | Fabric API 0.170.0+26.4.1 | 26.4.0.34-beta | 25 |

- Fabric 目标的最低 Fabric Loader 要求（同时满足对应 Fabric API）：1.20.1 需要 `>=0.15.6`；1.21.1 需要 `>=0.15.11`；26.1.2 / 26.2 需要 `>=0.18.4`；26.3 需要 `>=0.19.3`；26.4 需要 `>=0.20.0`。每个 JAR 的 `fabric.mod.json` 已按自己的目标写入对应的最低版本。
- 26.4 的 NeoForge 版本线目前为 beta。
- 26.2 Fabric 客户端可以同时安装 ModernUI，模组已接入其文字引擎。
- 文件名中的版本就是目标版本，例如 `autotranslate-0.2.0-26.3-fabric.jar`。

## 安装

1. 打开本仓库的 **Releases** 页面，下载与你的版本/加载器匹配的 JAR。
2. 把 JAR 放进对应游戏实例的 `mods` 文件夹（例如 `.minecraft/mods`）。
3. Fabric 实例需要安装 Fabric API；NeoForge/Forge 实例使用对应的加载器即可。
4. 启动游戏。

## 打开设置

- **Forge 1.20.1**：主菜单 **Mods → Auto Translate → Config**。
- **其他所有版本（Fabric / NeoForge）**：
  - 主菜单 **Minecraft Realms 按钮右侧** 的 20×20 小图标按钮；或
  - 按 **K** 键（键位可以在 **Controls / 按键绑定** 中修改，分类名为 Auto Translate）。

## 配置

在配置页填写：

- **API Key**：你的 DeepSeek API Key。默认用 `*` 遮罩，可点“显示 Key”查看。
  也可以把 Key 写到环境变量 `DEEPSEEK_API_KEY` 或 `AUTOTRANSLATE_API_KEY`，让输入框留空。
- **API 地址**：默认 `https://api.deepseek.com/chat/completions`。
- **模型**：默认 `deepseek-chat`。

配置页按钮：

- **自动翻译：开/关**：临时开关自动翻译。
- **测试连接**：用当前表单内容发送一次测试翻译，不会保存配置或改写缓存。
- **保存并应用**：保存到磁盘并立即重启翻译后台线程，无需重启游戏。
- **清除缓存**：清空内存和磁盘缓存；已经发出的旧请求结果不会把缓存重新填回来。
- **取消**：关闭页面并放弃未保存的更改。

> [!WARNING]
> API Key 默认以明文保存在本地的 `config/autotranslate/config.json`。不要把这个文件或包含 Key 的日志上传、分享或提交到公开仓库。

配置与缓存位置：游戏实例目录下的 `config/autotranslate/`（Forge 开发环境等运行目录中对应 `run/config/autotranslate/`）。其中的 `cache_zh-CN.json` 是翻译缓存。

## 功能与翻译范围

- 自动把游戏内出现的外文文本翻译为简体中文，覆盖主菜单、按钮、标签、提示、聊天和世界内文字。
- 翻译在后台线程请求；渲染线程只读内存缓存，不阻塞游戏画面。
- 译文缓存会持久化到磁盘，重启游戏后继续使用。
- 修改 API 地址、模型或 Key 并保存后会立即热重载，不需要重启游戏。
- 防止循环翻译：译文中的拉丁字母/专有名词不会反复送给自己翻译。

以下内容**保持原文**：

- 所有 `EditBox` 输入框内的文字及其布局计算：聊天输入、世界名称、搜索、铁砧命名、告示牌编辑和配置页输入框。
- 玩家聊天消息的每一行，以及本地玩家发出的聊天（包括服务器给它加装饰后的回显）。
- 命令自动补全候选、用法提示和补全弹层中的命令文本。
- 命令解析错误的**命令上下文行**（如 `waypoint<--[HERE]`、`waypoint move 10<--[HERE]`）。它上方的自然语言错误说明仍会正常翻译。
- 书与笔、成书阅读界面和告示牌中的玩家创作文本。
- 配置页面本身和翻译后台线程自己的测试文本。

## 从源码构建

需要 JDK 17（Forge 1.20.1）、JDK 21（1.20.1 Fabric、1.21.1）和 JDK 25（26.x）。各 Gradle 项目通过 `gradle.properties` 中的 `org.gradle.java.home` 指定本机 JDK 路径，可按你的安装位置修改。

```powershell
# 一次构建全部目标
.\build-all.ps1

# 只构建某一部分：core、forge、legacy、modern26
.\build-all.ps1 -Targets modern26
```

也可以分别运行：

```powershell
.\gradlew.bat -p core test        # 公共核心测试
.\gradlew.bat build               # Forge 1.20.1
.\legacy\gradlew.bat buildAll     # 1.20.1 Fabric + 1.21.1 Fabric/NeoForge
.\modern26\gradlew.bat buildAll   # 26.1.2–26.4 Fabric/NeoForge
```

产物位置：

- Forge 1.20.1：`build/libs/autotranslate-forge-0.2.0.jar`
- Fabric/NeoForge：`legacy/versions/<目标>/build/libs/` 与 `modern26/versions/<目标>/build/libs/`

## 项目结构

- `core/`：公共翻译核心（纯 Java）：DeepSeek Provider、缓存、排队、配置模型和内容过滤规则。
- `src/`：Forge 1.20.1 适配器。
- `legacy/`：1.20.1 Fabric、1.21.1 Fabric/NeoForge 共享构建。
- `modern26/`：26.1.2、26.2、26.3、26.4 的 Fabric/NeoForge 共享构建。
- `gradle/versions.toml`：版本与加载器矩阵。

## 许可

本项目未附带开源许可证；除非另有说明，保留所有权利。
