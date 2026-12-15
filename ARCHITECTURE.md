# EVCam 架构

| 模块 | 职责 |
| --- | --- |
| [app](app/src/main) | 主预览、设置、回放和车机服务入口，处理休眠、避让、权限、状态栏、反馈和更新 |
| [core/domain](core/domain/src/main) | 定义服务命令、录制策略、码率和设置数据 |
| [core/platform](core/platform/src/main) | 保存设置、选择存储路径并归集应用和原生日志 |
| [core/vehicle](core/vehicle/src/main) | 接收并解码车机转向灯和按键信号 |
| [core/media](core/media/src/main) | 管理相机、硬件图像导入、预览、编码、切段、恢复和回放 |
| [deploy](deploy) | 上传 APK、校验成品并更新应用读取的发布清单，也提供日志接收端 |

app 通过服务接口控制 core/media，订阅 core/vehicle 的信号。core/platform 以设置快照通知服务和页面，连续调整合并写入，最终用 AtomicFile 保存。所有模块共用 core/domain 的规则和数据。

相机硬件缓冲直接导入 GPU。原生预览、编码、写盘由各自线程处理。编码积压时允许丢弃录制帧，预览继续显示。录像分段从关键帧开始，校验成功后才发布成片。异常中断后使用可验证的录像样本恢复。

Mini 的主页面、回放和设置沿用原布局。设置和回放页面通过状态流接收 V2 的服务与媒体更新。
