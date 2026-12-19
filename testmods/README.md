# 开发端英文测试模组

- 模组：Custom Waypoints 1.0.6（Forge 1.20.1）
- 文件：`custom_waypoints-1.0.6.jar`
- 来源：https://modrinth.com/mod/customwaypoints （Modrinth 项目 `customwaypoints`，版本 `1.0.6`）
- 下载文件：`https://cdn.modrinth.com/data/NFyDgHvU/versions/Knw8Y66D/custom_waypoints-forge-1.20.1-1.0.6.jar`
- SHA-1：`cbc1930d29297d78e1289874f935006292ad2504`
- 作者：Cotii_；许可证：CC0-1.0（以 jar 内 `META-INF/mods.toml` 为准）
- 语言文件：`en_us.json` 与 `es_es.json`；在英文客户端（`lang:en_us`）下界面和命令反馈均显示英文
- 依赖：Forge `[47,)`，Minecraft `[1.20.1,1.20.2)`；无强制额外依赖

## 为什么通过 Gradle 依赖而不是放进 run/mods

该文件是生产构建（类里引用的是 SRG 名）。在 ForgeGradle 的 official-mapped 开发端中，
直接放进 `run/mods` 会出现 `NoSuchMethodError`。因此 `build.gradle` 把它作为
`runtimeOnly fg.deobf('testmods:custom_waypoints:1.0.6')` 依赖，由 ForgeGradle 先做
SRG → official 重映射再加载到 `runClient` 的运行时类路径中。

## 测试入口（英文客户端）

- **M**：Open waypoint editor（waypoint editor，含 Type / Position / Text / Animations 等大量英文标签）
- **N**：Open active waypoints (Displays)
- 聊天命令：`/waypoint`（英文命令反馈）
