<img src="docs/icon.png" width="88" alt="001 补盲应用图标">

# 001 补盲

适用于 2024 款极氪 001 的非官方 Android 驻车研究应用。支持转向灯联动、左右侧影像、悬浮窗和 HUD 校准。本地运行，不写入车控属性。

**v3.6.1 预发行版**　[下载 APK](https://github.com/RIKUASA318/zeekr001-2024-blindspot/raw/06016203624eec6888507f0a2bcc13e5841aca69/zeekr001-2024-blindspot-3.6.1.apk) · [离线演示](https://github.com/RIKUASA318/zeekr001-2024-blindspot/raw/06016203624eec6888507f0a2bcc13e5841aca69/001-preview-3.6.1.html) · [发布说明与校验](https://github.com/RIKUASA318/zeekr001-2024-blindspot/releases/tag/v3.6.1)

> 部分车机无法加载车辆接口，打灯联动和 8 号相机仍待实车验证。仅限安全驻车测试，请勿在行驶中使用或依赖它判断盲区。使用原厂环视前，请先点「紧急停止」。

![转向演示，橙色扇区仅表示方向](docs/signal.png)

首次使用请挂 P 挡，在「设置 → 设备与权限 → 设备检测」核对权限并运行自检。升级前请备份配置，车机 OTA 后重新核对影像方向与 HUD 位置。

[使用与构建指南](docs/guide.md) · [驻车检查表](docs/parked-check.md) · [反馈问题](https://github.com/RIKUASA318/zeekr001-2024-blindspot/issues/new/choose) · [性能对照](docs/performance.md) · [更新日志](CHANGELOG.md)

基于 [@姚菊长的开源项目](UPSTREAM.md) 修改，遵循 [MIT 许可](LICENSE)。
