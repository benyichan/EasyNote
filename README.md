# EasyNote

flomo 风格的本地 Markdown 卡片笔记（Android）。

[![Download](https://img.shields.io/badge/下载-Releases-blue)](../../releases)

## 特性

- **快速记录**：底部输入栏常驻，回车换行、纸飞机一键保存，多行 Markdown 随手写
- **完整 Markdown**：标题 / 粗斜体 / 删除线 / 行内代码 / 代码块 / 列表 / 任务清单 / 表格 / 引用 / 链接，单回车即换行（随手记友好）
- **标签**：`#标签` 自动解析，胶囊彩色展示，抽屉列表点击即筛选
- **双链**：`[[笔记名]]` 引用，详情页显示「被引用于 N 篇」反向链接
- **搜索**：常驻搜索框实时全文检索（300ms 防抖）
- **数据统计**：GitHub 风格热力图（含月份轴/星期轴/Less-More 图例）、总笔记数、总字符数、标签数、连续记录天数、最常访问 Top10
- **随机回顾**：久未访问的笔记优先被抽到，查看自动累积访问计数
- **分享图**：任意笔记一键生成精美长图分享
- **数据 100% 本地**：独立文件夹管理，可选存储路径；Markdown 一键全量导出；JSON 全量备份；回收站防误删

## 下载

前往 [Releases](../../releases) 下载最新 `app-release.apk` 安装（Android 8.0+）。

## 隐私

- 所有数据仅存储在您的设备上，无网络请求、无账号、无追踪
- 卸载应用不影响 `/sdcard/EasyNote/` 中已导出的文件

## 技术栈

Kotlin + Jetpack Compose + Room + Markwon + Glance（Material3）

## 构建

```bash
./gradlew assembleDebug        # Debug APK
./gradlew assembleRelease      # Release APK（需 keystore.properties）
./gradlew testDebugUnitTest    # JVM 单测
./gradlew connectedDebugAndroidTest  # 渲染矩阵回归（需设备/模拟器）
```

## License

MIT
