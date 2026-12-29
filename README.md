# 001 补盲

适用于 2024 款极氪 001 的非官方 Android 驻车研究应用。支持转向灯联动、左右侧影像、悬浮窗和 HUD 校准。本地运行，不写入车控属性。

当前源码为 v3.2.0 性能候选版，详见 [模拟测试](docs/performance.md)。

**GitHub 已发布 v3.0.0 预发行版**　[下载 APK](https://github.com/RIKUASA318/zeekr001-2024-blindspot/raw/e8a98563db63fb8a6f5a541926f604a535605b87/zeekr001-2024-blindspot-3.0.0.apk) · [离线演示](https://github.com/RIKUASA318/zeekr001-2024-blindspot/raw/e8a98563db63fb8a6f5a541926f604a535605b87/001-preview-3.0.0.html) · [发布说明与校验](https://github.com/RIKUASA318/zeekr001-2024-blindspot/releases/tag/v3.0.0)

> 尚未通过实车验收。仅限安全驻车测试，请勿在行驶中使用或依赖它判断盲区。使用原厂环视前，请先点「紧急停止」。

![转向演示，橙色扇区仅表示方向](docs/signal.png)

首次使用请挂 P 挡，在「设置 → 设备检测」核对权限并运行自检。升级前请备份配置，车机 OTA 后重新核对影像方向与 HUD 位置。

[使用与构建指南](docs/guide.md) · [驻车检查表](docs/parked-check.md) · [反馈问题](https://github.com/RIKUASA318/zeekr001-2024-blindspot/issues/new/choose) · [更新日志](CHANGELOG.md)

基于 [@姚菊长的开源项目](UPSTREAM.md) 修改，遵循 [MIT 许可](LICENSE)。
