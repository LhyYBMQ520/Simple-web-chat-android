# Simple-web-chat-android（Screen sharing）

这是 [Simple-web-chat](https://github.com/LhyYBMQ520/Simple-web-chat) 的 Android 伴侣应用，为 Android 浏览器提供本机屏幕共享源。

App 在手机本机启动一个只监听 `127.0.0.1:18765` 的媒体服务。网页通过本机 WebSocket 完成 WebRTC 协商，接收 Android 屏幕视频；系统播放音频在可用时通过同一 WebSocket 以 PCM 帧传输，再由网页端 AudioWorklet 转换为系统音频轨道。网页麦克风仍由浏览器单独申请和采集。

## 功能

- 使用 Android `MediaProjection` 采集屏幕；
- 通过 WebRTC 提供屏幕视频轨道；
- 通过 `AudioPlaybackCapture` 采集系统播放音频（48 kHz、16-bit、双声道）；
- 提供 MJPEG 本机预览接口，便于调试；
- 支持横竖屏切换时重新调整采集尺寸；
- 屏幕最长边限制为 1280 像素；
- 系统音频不可用时仍可继续共享屏幕；
- App 停止或权限撤销时通知网页结束本机屏幕源；
- 不采集手机麦克风；`RECORD_AUDIO` 权限仅用于系统播放音频捕获。

## 与 WebChat 主仓库的关系

本 Android App 和网页聊天服务是两个独立项目：

- WebChat 主仓库负责聊天、远端 WebRTC 通话和网页端媒体处理等众多功能；
- 本仓库负责 Android 本机屏幕采集和本地媒体服务；
- 两者仅通过本机媒体协议协作。

网页端会在 Android 浏览器中探测本机 App。App 不可用时，网页会尝试使用浏览器原生屏幕共享（但大概率不可用）；App 停止后，网页保留通话并将屏幕共享降级为语音。

主仓库：<https://github.com/LhyYBMQ520/Simple-web-chat>

## 运行要求

- Android Studio；
- Android SDK Platform 37；
- JDK 17 或更高版本，推荐使用 Java 25；
- Android 13（API 33）或更高版本的设备；

## 构建和安装

使用 Android Studio 打开项目文件夹，等待其导入完成后，可一键编译构建并推送 Debug apk。

正式发布 Release apk 前需要在 Android Studio 或 Gradle 中配置自己的签名信息。仓库不提交签名文件、`local.properties`、APK 和构建目录。

## 使用步骤

1. 在 Android 设备上打开 App。
2. 点击“授权并开始”。
3. 如需共享系统音频，请授予录音权限。拒绝后仍可共享屏幕，网页麦克风由浏览器单独授权。
4. 在 Android 系统弹窗中允许屏幕共享。
5. 在同一设备的 Android 浏览器中打开 WebChat，并进入通话菜单选择屏幕共享。
6. 网页连接本机媒体服务后，会接收屏幕视频；如果系统音频权限或浏览器能力不足，网页会提示系统音频不可用，但屏幕和网页麦克风仍可继续使用。

停止共享时，在 App 中点击“停止”，或者撤销系统屏幕共享权限。网页会移除 Android 屏幕源，但不会直接结束整场聊天通话。

## 本机媒体协议

App 在采集期间监听 `127.0.0.1:18765`。

| 接口 | 用途 |
| --- | --- |
| `GET http://127.0.0.1:18765/status` | 查询采集状态、视频尺寸、帧率和系统音频能力 |
| `ws://127.0.0.1:18765/webrtc` | 交换 WebRTC 信令并传输 PCM 系统音频 |
| `GET http://127.0.0.1:18765/mjpeg` | 在本机预览屏幕画面，用于调试 |

### 状态接口

`/status` 响应示例：

```json
{
  "running": true,
  "port": 18765,
  "transport": "webrtc",
  "video": true,
  "systemAudio": true,
  "systemAudioTransport": "pcm-websocket",
  "microphone": false,
  "width": 576,
  "height": 1280,
  "fps": 20,
  "audioSampleRate": 48000,
  "audioChannels": 2
}
```

网页在 `running` 和 `video` 都为 `true` 时连接屏幕源。`fps` 是采集端约一秒内测得的帧率。系统音频不可用时，`systemAudio` 为 `false`，`systemAudioTransport` 为 `none`，采样率和声道数均为 `0`。HTTP 服务响应 `OPTIONS`，并返回 CORS 和私有网络访问预检响应头。

### WebRTC 信令

`/webrtc` 的文本帧为 JSON。Android 发起 Offer，网页返回 Answer。本机 PeerConnection 不配置 STUN/TURN，WebChat 与远端的通话使用它自己的连接配置。

| 方向 | 消息 | 用途 |
| --- | --- | --- |
| App → 网页 | `{"type":"state","state":"ready"}` | 通知网页可以开始协商 |
| 网页 → App | `{"type":"ready"}` | 请求 Android 创建 Offer |
| App → 网页 | `{"type":"offer","sdp":"v=0..."}` | 发送 Offer SDP |
| 网页 → App | `{"type":"answer","sdp":"v=0..."}` | 设置远端描述后发送 Answer SDP |
| 双向 | `{"type":"ice","candidate":{"candidate":"candidate:...","sdpMid":"0","sdpMLineIndex":0}}` | 交换 ICE 候选。提前收到的候选在远端描述设置完成后添加 |
| App → 网页 | `{"type":"state","state":"connected"}` | 报告连接状态，`connected` 为示例 |
| App → 网页 | `{"type":"ended","reason":"permission_revoked"}` | 通知屏幕源结束，原因也可能是 `app_stopped` 或 `capture_failed` |
| App → 网页 | `{"type":"error","error":"INVALID_SIGNAL","message":"..."}` | 报告信令错误 |
| 网页 → App | `{"type":"close"}` | 关闭本机 WebRTC 会话 |

### 系统音频帧

`/webrtc` 的二进制帧由 20 字节头部和 PCM 负载组成。多字节字段按小端序编码。

| 偏移（字节） | 长度（字节） | 类型 | 含义 |
| ---: | ---: | --- | --- |
| 0 | 4 | ASCII | 固定标识 `APCM` |
| 4 | 1 | uint8 | 协议版本，目前为 `1` |
| 5 | 1 | uint8 | 声道数，目前为 `2` |
| 6 | 2 | uint16 | 位深，目前为 `16` |
| 8 | 4 | uint32 | 采样率，目前为 `48000` Hz |
| 12 | 8 | 64 位整数 | Android 单调时钟时间戳，单位为微秒 |
| 20 | 剩余 | PCM | 有符号 16 位采样，左右声道交错 |

`systemAudio: true` 表示系统音频录制已启动，实际能否收到声音取决于播放应用和 Android 的采集限制。当前配置匹配 `USAGE_MEDIA`、`USAGE_GAME` 和 `USAGE_UNKNOWN`。受保护媒体、通话音频、禁止被采集的应用以及其他用户或工作资料的音频可能无法获取。

### 预览和生命周期

MJPEG 预览和 WebRTC 视频共用同一个 `MediaProjection` 会话。横竖屏切换时，App 调整现有 `VirtualDisplay` 的尺寸并替换采集 Surface。App 停止后关闭本机服务，结束 MJPEG 流及 WebRTC 和 WebSocket 会话。

## 网页端接入

WebChat 主仓库的 `public/js/` 下已有对应实现。

| 文件 | 职责 |
| --- | --- |
| `android-screen-source-module.js` | 探测 `/status`，管理本机 WebSocket 和 PeerConnection，接收视频及 PCM，并通过 `acquire()` 返回 `MediaStream` |
| `android-pcm-worklet.js` | 缓冲 PCM 并通过 `AudioWorklet` 输出双声道音频。目前预缓冲为 80 ms，容量上限为 400 ms，溢出时丢弃最旧的采样帧 |
| `webrtc-module.js` | 在 Android 浏览器中优先使用本机屏幕源，采集网页麦克风，并把屏幕视频、麦克风和系统音频作为独立轨道加入远端通话 |

网页用 `socket.binaryType = 'arraybuffer'` 接收 PCM，校验帧头和负载后将 16 位采样转换为浮点数。`AudioWorklet` 连接到 `MediaStreamAudioDestinationNode` 生成系统音频轨道，避免在本机扬声器回放。系统音频不可用时，网页提示用户，同时继续使用屏幕视频和网页麦克风。

本机连接与聊天服务器的 WebSocket 及远端 PeerConnection 分别管理。App 未启动或未就绪时，网页尝试使用浏览器原生屏幕共享。协议或协商错误会在网页上显示。已建立的屏幕共享通话在本机屏幕源结束时降级为语音。网页通过 `close()` 释放本机连接、音频上下文、轨道及计时器。

从 HTTPS 页面调试本机连接时，请在目标 Android 浏览器中检查本地网络访问权限。

## 项目结构

```text
app/src/main/java/com/lcatapi/screensharing/
├── MainActivity.kt          # Compose 界面和权限请求
├── ScreenCaptureService.kt  # MediaProjection、视频帧和系统音频采集
├── LocalMediaServer.kt      # 127.0.0.1:18765 的 HTTP/WebSocket 服务
├── WebRtcPublisher.kt       # Android 作为 Offer 方的 WebRTC 发布器
└── ui/                      # Compose 组件和主题
```

## 许可证

本项目使用 MIT License，详见 [LICENSE](LICENSE)。第三方依赖仍受各自许可证约束。
