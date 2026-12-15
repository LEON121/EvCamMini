# EVCam · 电车记录仪

EVCam 面向吉利银河车机，可同时预览前、后、左、右四路摄像头。每段录像保存为**一个带时间水印的无声 MP4**，上排是前、后画面，下排是左、右画面。可在车机上回看、截图、锁定录像，也可按转向灯信号显示侧方画面。

> **仅限车辆静止时学习和调试。** 画面可能延迟或中断，应用也可能与原厂全景、泊车等功能争用摄像头。请先阅读[免责声明](免责声明.md)，切勿依据画面做驾驶决策。

## 安装与首次录制

车机需运行 Android 11（API 30）或更高版本，支持 `arm64-v8a`，并向应用开放 Camera2 摄像头。录像还需要支持 Surface 输入的 H.264 或 H.265 编码器。车型预设只指定摄像头编号，实际可用的镜头、车辆信号和窗口功能取决于车机系统。

1. [构建并安装 APK](#build-apk)，打开「电车记录仪」，授予相机权限。若之前拒绝，可点录制按钮重新申请。
2. 点主界面左侧的「视频回看」→「设置」→「车型配置」，选好车型。返回「实时画面」，核对四个方向。
3. 点「循环录制」按钮。看到**「录制中」**才表示已有视频数据写入。点左下角的分辨率和帧率标签，可看各路相机 ID、帧率、实际写入位置和录制详情。
4. 再点录制按钮停止，进入「视频回看」→「循环录像」，打开刚保存的片段确认画面。进入回看本身不会停止录制。

**开机自启动默认开启，自动录制默认关闭。** 需要开机后自动录像时，先授予相机权限，再确认两个开关都已开启。车机的后台启动限制仍可能影响自启。

### 车型与摄像头

| 车型配置 | 前 | 后 | 左 | 右 |
| --- | --- | --- | --- | --- |
| 银河 A7（带智驾，默认） | 2 | 1 | 3 | 0 |
| 银河 E5 | 2 | 1 | 3 | 0 |
| 26 款星舰 7 | 3 | 2 | 4 | 1 |
| 自定义（初始值） | 0 | 1 | 2 | 3 |

26 款星舰 7 仅在系统列出恰好四个摄像头且缺少 ID `4` 时，用列表首个 ID 作为左摄像头。方向不对时，选「自定义」，填入四个 ID 后点「应用映射」。应用只重连编号发生变化的镜头。

### 按需授权

在「设置」→「权限设置」中查看授权状态。相机权限用于预览和录制，其他权限按所用功能开启。

| 功能 | 相关权限或条件 |
| --- | --- |
| 前台服务通知、后台运行 | Android 13 起可授予通知权限。自启受限时可检查「电池优化」和用于后台唤醒的「悬浮窗权限」 |
| 回看和存储 | 媒体文件权限用于读取视频和图片。选择「公共DCIM」前须授予所有文件访问权限 |
| 补盲悬浮窗、副屏叠加、鱼眼单镜头预览 | 需要悬浮窗权限 |
| 泊车和全景避让 | 使用情况访问或无障碍服务可帮助识别前台窗口。无障碍服务只在本机处理包名和页面名称 |

「ADB 一键获取权限」依赖车机本机 ADB（`127.0.0.1:5555`）。「银河E5（E245）系统白名单」仅适用于该车型，会修改系统分区配置，配置或恢复后都需要重启车机。亮屏时，已授权的本机 ADB 可以定期尝试补齐常规权限。「一键优化」调整车机当前运行期间的 G2D 调度，重启后恢复。

## 录制设置与状态

| 操作或情况 | 应用行为 |
| --- | --- |
| 手动开始或停止 | 本次开机内，手动选择优先于「自动录制」。在「启动中」「重试中」或「录制暂停」时再点录制按钮可取消录制请求 |
| 熄屏或亮屏 | 熄屏时暂停录制并释放摄像头。亮屏或避让结束后按原先的选择恢复，手动停止过的录像不会自动重启 |
| 主界面点「关闭」 | 停止后台服务，本次开机内不再自动拉起。手动重新打开应用可解除此限制 |
| 部分镜头断流 | 离线位置显示标记，单独重连。至少一路有画面即可录制，全部离线时结束当前分段，等待画面恢复 |
| 更改编码格式 | 先保存当前片段，再用所选格式开始新片段 |
| 更改分辨率 | 先结束当前分段，再按新尺寸重连摄像头。不支持该尺寸的镜头会显示离线 |
| 更改分段时长或首选存储位置 | 从下一段开始生效。默认每段 1 分钟，可选 1、3、5、10 分钟。按时钟对齐并等关键帧切段，首段可能较短 |

「录制设置」中的分辨率同时用于每路相机输入和整幅四宫格录像。例如选择 1920×1080，四路合成后的视频仍是 1920×1080。未手动设置时，应用优先选择支持镜头数最多的尺寸，再按像素数从大到小排序。读不到可用尺寸时使用 1280×720。

录像编码默认自动，也可手动选择 H.264 或 H.265。应用优先使用单硬件编码器，切段无法生成有效关键帧时可切换到支持的双编码器。各路摄像头按所选尺寸请求最高可用帧率。编码或写盘跟不上时，应用会丢弃部分录制帧，保留采集时间间隔和所选分辨率。主屏的预览帧率与详情中的「实录」帧率可能不同。

目标码率随编码和写盘负载调整。四路合成的目标下限为 16 Mbps，上限随分辨率变化，最多为 24 Mbps，并受编码器上限约束。静止画面的「实写」码率可能更低。没有满足所选尺寸和目标下限的编码器时，应用会提示失败并重试。

## 存储、回看与恢复

在「设置」→「录像存储与空间清理」选择首选位置。回看会合并扫描内部存储、公共 DCIM 和已连接 U 盘中可读取的录像目录。

| 首选位置 | 录像目录 |
| --- | --- |
| App内部（默认） | 应用专属目录下的 `Movies/EVCam_Video/recordings/` |
| App U盘 | U 盘根目录下的 `Android/data/io.github.hyird.evcam/files/Movies/EVCam_Video/recordings/` |
| 公共DCIM | 公共存储根目录下的 `DCIM/EVCam_Video/recordings/` |

- **U 盘切换**　U 盘不可用时，录像改存到内部存储。正在写入的 U 盘被拔出时，应用立即尝试切换。应用试写并验证 U 盘可保存成片后，在下一次切段时切回。同一目录发布失败后暂停使用 10 分钟。可用「U盘检测」查看挂载信息，手动设置时填写挂载根目录，留空恢复自动检测。
- **回看与截图**　「循环录像」和「图片」按日期分组，可下拉刷新。新录像优先使用录制过程中生成的缩略图。播放时可拖动进度条并截图。截图以 JPEG 保存到应用专属的 `Pictures/EVCam_Photo/`，与录像位置无关。
- **锁定与清理**　在播放器中锁定已保存的片段即可防止循环覆盖，手动删除前也要先解锁。默认预留 3 GiB，另计下一段用量。空间不足时只清理当前录像目录里最早的未锁定成片，跳过受保护的新片段和旧版录像。预留范围为 0–1024 GiB，设为 0 关闭自动清理，空间不足时会停止写入。
- **异常中断**　写入中的文件以 `.mp4.recording` 结尾，旁边的 `.mp4.recording.idx` 用于恢复。封装并校验成功后才发布为 `YYYYMMDD_HHmmss.mp4`，同秒重名追加 `_001` 等序号。服务启动或存储重新挂载时会尝试恢复完整、可验证的样本，无法保证找回中断前的全部画面。

**卸载前请备份重要录像和截图。** Android 卸载应用时可能一并清除应用专属目录，锁定录像也会受影响。若车机上另有不同包名的旧版，请先停用旧版录制和自启，避免争用摄像头。应用不会自动迁移旧版设置和录像。

## 车机联动与画面调整

| 设置 | 默认状态与用法 |
| --- | --- |
| 鱼眼矫正 | 默认关闭。主预览与录像共用一组参数，补盲单独设置。两组均可导入 AVM 960 内参 |
| 转向补盲 | 默认关闭。转向灯属性 ID 为 `557875254`，值 `1` 显示左侧，`2` 显示右侧，归零后延迟关闭。默认延迟 1 秒，可调 1–20 秒 |
| 补盲窗口和副屏 | 默认使用系统小窗，可改为悬浮窗。左右画面可分别缩放、平移、旋转和镜像。启用「副屏补盲」后可选屏幕、位置、尺寸和角度 |
| 定制键调出/隐藏 | 默认开启。按键属性 ID 为 `557872183`，值变为 `4` 时切换主界面显隐，录制状态保持不变 |
| 泊车/全景避让 | 预选全景全屏、全景小窗、泊车窗口和记忆泊车。三项行为默认都关闭，可组合「退出前台」「停止录制」「补盲避让」。只有「停止录制」会暂停录像 |

转向灯和定制键依赖车机提供的车辆信号（VHAL），两个属性 ID 均可在设置中修改。设置的日志工具支持保存和手动上传，上传成功后显示日志编号。支持 Flyme Auto 状态栏插件的车机还可从状态栏查看录制状态、切换录制或打开主界面。

## 常见问题

| 现象 | 先检查 |
| --- | --- |
| 只有部分方向有画面 | 展开主屏录制详情，对照各路 ID 和「不支持」提示，核对车型和分辨率 |
| 一直显示「启动中」或「重试中」 | 确认至少一路有画面，再看编码器提示、当前写入位置、可用空间和锁定录像占用 |
| 开机后没有录像 | 在「设置」刷新「保活状态」，确认相机已授权、两个启动开关已开启，且本次开机未手动停止或关闭应用 |
| 补盲未出现 | 检查转向灯属性 ID、窗口类型、悬浮窗权限和「补盲避让」设置。补盲显示期间会暂停鱼眼单镜头预览 |

「设置」→「保存日志」会将本次运行日志导出到应用专属的 `Download/EVCam_Log/`。已连接 ADB 时也可在电脑上查看摄像头和实时日志。

```sh
adb shell dumpsys media.camera
adb logcat -v time -s CameraEngine CameraSlot CameraRecording EVCamMedia CameraService AndroidRuntime
```

<a id="build-apk"></a>

## 构建与安装 APK

应用包名为 `io.github.hyird.evcam`。当前源码版本为 `1.0.2`（`versionCode = 3`），目标 API 36，见 [app/build.gradle.kts](app/build.gradle.kts)。以下命令均从仓库根目录执行，开发工具只需安装在电脑上。

### 准备环境

项目使用 JDK 17 和 [Gradle Wrapper 9.8.1](gradle/wrapper/gradle-wrapper.properties)。[版本目录](gradle/libs.versions.toml)指定了 Android Gradle Plugin 9.4.1 和 Kotlin JVM 插件 2.5.0。手动配置时需安装 Android SDK Platform 37.2、Build Tools 37.0.0、Platform Tools、NDK `30.0.16248370` 和 CMake `4.1.2`。通过 `ANDROID_HOME` 或 `local.properties` 中的 `sdk.dir` 指向 SDK。

也可按 [mise.toml](mise.toml) 安装工具和 SDK 组件。已有 SDK 时先设置 `ANDROID_HOME`。首次安装按提示确认 SDK 许可。

```sh
mise trust
mise install
mise run deps
```

### 编译与运行

已配置 JDK 和 SDK 的 Windows 环境可在 PowerShell 中执行以下命令。安装和启动前需连接已授权的车机。

```powershell
.\gradlew.bat :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n io.github.hyird.evcam/.ui.main.MainActivity
```

Linux 和 macOS 使用 `sh ./gradlew`，Windows PowerShell 使用 `.\gradlew.bat`。下文的测试命令采用前一种写法。用 mise 管理环境时，在命令前加 `mise exec --`。

构建 Release 包时运行 `.\gradlew.bat :app:assembleRelease` 或 `sh ./gradlew :app:assembleRelease`，产物为 `app/build/outputs/apk/release/app-release.apk`。

Release 使用公开测试签名，不能作为生产发布的信任凭据。同包名但签名不同的 APK 无法直接覆盖安装。

### 构建产物与应用更新

| 入口 | 实际来源与限制 |
| --- | --- |
| [GitHub Actions 工作流](.github/workflows/apk.yml) | 推送到 `V2`、向 `V2` 提交拉取请求或手动触发时运行。成功后可在运行记录的 Artifacts 下载 `EVCam-arm64-v8a.apk`，保留 14 天 |
| 「设置」→「版本信息」→「检查」 | 应用读取 [V2 更新站](https://evcam.a-z.xin/update/latest.json)，支持下载续传。安装前核对文件大小、SHA-256、包名、版本名、递增的版本编码和签名 |
| [release.bat](release.bat) 和 [deploy/release.py](deploy/release.py) | V2 的发布入口需要更新站的 SSH 权限。本地 APK 用 Gradle 构建 |

## 代码结构

| 模块 | 职责 |
| --- | --- |
| [`:app`](app/src/main) | Android 界面和前台服务，协调录制、休眠、避让、权限、车机插件和更新 |
| [`:core:domain`](core/domain/src/main) | 纯 Kotlin 规则，包括录制意愿、服务命令、码率计算和设置数据 |
| [`:core:platform`](core/platform/src/main) | 保存设置、解析车型和存储路径、归集运行日志 |
| [`:core:vehicle`](core/vehicle/src/main) | 接收、解码和分发车辆信号 |
| [`:core:media`](core/media/src/main) | 管理相机、预览、编码、分段、恢复和回放，通过 JNI 调用 C++20 媒体代码 |

`CameraForegroundService` 创建 `CameraServiceRuntime`，结合手动选择、屏幕状态与避让条件决定何时录制。`CameraEngine` 管理各路输入，[原生媒体代码](core/media/src/main/cpp)将预览、编码和写盘分开，避免预览等待编码器或磁盘。

```mermaid
flowchart TD
    Camera[Camera2 四路输入] --> Render[EVCamRender 采集与预览]
    Render --> Display[主预览、补盲与副屏]
    Render -->|纹理和采集时间戳| Encode[EVCamEncode 合成四宫格与时间水印]
    Encode --> Codec[MediaCodec 编码]
    Codec --> Mux[EVCamMux 分段封装与写盘]
    Mux -->|校验通过| Playback[MP4 回放与缩略图]
```

模块关系和设计决定见 [ARCHITECTURE.md](ARCHITECTURE.md)，工程规则见 [AGENTS.md](AGENTS.md)。

## 测试与待办

在已配置开发环境的电脑上运行各模块单元测试并构建调试包。

```sh
sh ./gradlew :core:domain:test :core:platform:testDebugUnitTest :core:vehicle:testDebugUnitTest :core:media:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug
```

在具备 C++20 编译器、CMake 和 Ninja 的 Linux 主机上验证帧交接、画面布局、分段和存储逻辑。

```sh
cmake -S core/media/src/main/cpp -B build/native-tests -G Ninja
cmake --build build/native-tests
ctest --test-dir build/native-tests --output-on-failure --no-tests=error
```

连接符合运行要求的 Android 设备后，运行 `sh ./gradlew :core:media:connectedDebugAndroidTest`。设备测试使用合成画面检查预览、编码、时间戳、切段和中断恢复。

| 待办 | 验证内容 |
| --- | --- |
| 自动构建 | Git 中的 `gradlew` 当前没有执行权限（`100644`），Ubuntu 工作流直接调用 `./gradlew` 会遇到权限错误。本地 Linux 命令使用 `sh ./gradlew` |
| 实车验证 | 分车型核对四路并发采集和画面方向、休眠唤醒与手动停止、补盲和副屏、硬件编码、低空间清理及 U 盘拔插后的录像播放 |

### 搜索记录

车型和默认值见[设置实现](core/platform/src/main/kotlin/io/github/hyird/evcam/platform/settings)，录制与回放行为见[媒体测试](core/media/src/test)。仓库暂无 skills.sh 或 GitHub 的外部方案检索记录。

## 许可证

本项目采用 [GPL-3.0](LICENSE)。
