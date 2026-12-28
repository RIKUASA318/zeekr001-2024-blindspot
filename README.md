# 2024款极氪001补盲 · 0.2.0

应用名称为 **001补盲**。
面向 2024 款极氪 001 的非官方 Android 驻车研究项目。以四页入口替代密集控制面板，保留原项目高级调节。独立应用 ID 为 `io.github.rikuasa318.zeekr001blindspot`。

![首页示意](docs/page0.png)

下载后用浏览器打开 [四页演示](docs/index.html)。演示仅模拟导航和选侧，不连接车辆。以下图片来自网页演示。

| [影像](docs/page1.png) | [HUD](docs/page2.png) | [设置](docs/page3.png) |
| --- | --- | --- |
| 左右侧测试与全屏后视 | 选择副屏与投影校准 | 相机、悬浮窗与诊断 |

## 适配范围

上游报告在 8295、OS 7.2.5 实车验证。本版本尚未实车验证，不保证车机允许安装、悬浮显示、读取灯光或访问相机。首页车辆图仅标示方向，不检测障碍物。诊断会停止当前影像。请勿在行驶中使用或依赖本应用判断盲区。

OTA 后请驻车检查权限、摄像头左右方向、延迟、断流、HUD 遮挡和原厂环视是否正常。异常时停止使用。请勿同时运行多个占用环视的应用。反馈时请提供年款、系统版本、操作步骤和现象，隐去车牌、VIN、位置、人脸和账号信息。

## 本地开发

准备 JDK 17、Python 3、Android SDK Platform 34、Build Tools 34.0.0、zip 和 shasum。配置 ANDROID_HOME。签名材料放在仓库外。

```sh
bash tests/test.sh
KEY=/absolute/path/local.pk8 CERT=/absolute/path/local.x509.pem bash build.sh
```

输出在 ../artifacts/zeekr001-2024-blindspot-0.2.0.apk。请妥善保管个人签名密钥。不同签名无法直接覆盖更新。JVM 测试涵盖导航、显示路由、灯光逻辑和模拟服务，无法验证实车权限和影像可靠性。

## 来源与许可

基于 [@姚菊长的极氪 001 打灯补盲项目](https://github.com/yaojuzhang/zeekr001-24-blindspot-hud/tree/40b8b06) v3.10.11 修改。原版权及 MIT 条款见 [LICENSE](LICENSE)。[上游说明](UPSTREAM.md) 和 CHANGELOG.md 记录原项目历史。感谢原作者及贡献者。请尊重上游关于个人驻车研究和避免有偿代装的提示。

## 0.2.0

主界面支持手动切换日夜并保存偏好，高级调节页沿用原深色主题。首页车辆为 AI 生成示意图。影像页选侧后需启动测试。HUD 蓝框按已保存参数在 16∶9 画布示意，实际投影以车辆为准。设置页显示相机与悬浮权限，不能证明系统开放了灯光和影像接口。

参考 [2024 款内饰实拍](https://auto.qingdaonews.com/ev/wap/2023-12/11/content_23518618.htm) 和 [OTA 7.2 功能演示](https://news.qq.com/rain/a/20260702A041ZA00)。页面截图为浏览器演示。下载源码后请保留 res 目录以显示车辆。
