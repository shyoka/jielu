<div align="center">

<img src="docs/icon.png" alt="节律" width="96" />

# 节律 · Jielu

**为小屏与手表重排的课程表。进入即课表，少一点翻找，多一点从容。**

[![License](https://img.shields.io/badge/license-MIT-8A4B3B.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-7.0%2B-3A6B4A.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-4A4A8A.svg)](https://kotlinlang.org)
[![Material 3 Expressive](https://img.shields.io/badge/Material-3%20Expressive-9B2362.svg)](https://m3.material.io)
[![Offline](https://img.shields.io/badge/network-none-8A4A5A.svg)](#隐私)

[功能](#功能) · [界面参考](#界面参考) · [快速开始](#快速开始) · [构建-apk](#构建-apk) · [目录结构](#目录结构) · [许可证](#许可证)

</div>

---

## 这是什么

节律是一套完全离线的课程表应用，由两个原生 Android 应用组成：

- **手机端** —— Kotlin + Jetpack Compose + Material 3 Expressive（MD3E），`android/app/`，包名 `com.jielu.timetable`；
- **手表端** —— 独立的 Wear OS 应用，Kotlin + **Wear Material 3**，`android/wear/`，包名 `com.jielu.timetable.wear`。

没有账号、没有服务端、没有埋点，也不申请网络权限。课程与偏好只写在本机的 `SharedPreferences` 里，卸载即清除。

手机与手表分别按 360–430 dp 与 192 dp 圆屏排版，不是简单的缩放。

## 功能

### 手机端

- **进入即课表**：打开就是今天的日期、第几周、当前或下一节课的进度卡，下面是当天全部课程。
- **按系统时间切换**：分钟对齐的刷新，到点自动把「正在上课」推到当前课程。
- **底部导航胶囊**：课表 / 日历 / 设置三页收进一个圆角胶囊里；指示块可以按住拖动，拖动时只移动指示块、松手才切到最近的页面，页面切换不做横向平移动画；选中项图标外圈描边淡入并轻微放大。
- **MD3E 语言**：有机几何形状（九瓣曲奇 / 四叶草 / 六瓣花）的日期戳与主题色块、标题下的波浪分隔线、连接式按钮组、形状连续变形的加载指示器、主色导读卡。
- **跟随壁纸取色**：Android 12+ 可开启系统 Material You 动态配色，也可以从五套高饱和种子色里选。
- **最后一分钟显示秒**：可开关。开启后课程结束前 60 秒倒计时改按秒刷新（如「还有 45 秒」），关闭则只显示分钟。
- **新手引导**：初次启动或更新后走一次四步引导（欢迎 → 颜色 → 进度条样式 → 不显示已上完的课程），点完成才进主界面；之后不再出现，调试中心可以重看。
- **不显示已上完的课程**：打开后今日列表收起已经下课的课，只留在上 / 待上的；在引导里或「设置 → 外观」随时切换。
- **课程增删改**：名称、教师、地点、备注、学分、课程类型、颜色、星期、起止时间。
- **单双周**：每门课可以设置起止周 + 单周 / 双周 / 每周，课表与日历按当前周自动过滤。
- **作息时间**：每一节的上下课时间可以整体改写；按节次绑定的课程会跟着改时间。
- **学期设置**：设置开学日期与总周数。把学期改长，原本上到学期末的课程会跟着延长；改短则把超出新学期的周次夹回来。
- **冲突检测**：同一时段重复排课时提示，二次确认后才写入。
- **调休与临时调课**：把某天的课临时挪到另一天，或标记某天放假；只影响选中的日期，随时可以重置；过了最后涉及的那一天会自动删除（手表端同样）。
- **左滑操作（Typecho M3E 风格）**：课程管理和调休列表左滑露出两颗药丸形操作按钮（tonal 更改 / error 删除），松手用带回弹的 M3E 空间曲线收尾，拖动时圆角收紧、内容轻微缩小；点删除先弹圆角确认框（带波浪分隔线），确认后才会删除；不再需要点两次。
- **M3E 动效（Typecho 风格）**：底部导航选中项图标外圈描边淡入并轻微放大，颜色 160ms effects 曲线；周条 / 日历日期戳与设置色板选中时 rotate 10° 并放大；深浅模式与进度条样式按钮组选中 1.03 缩放 + 背景色渐变；设置行按下时图标缩到 0.88 并轻转 8°；页面切换是 0.96→1 缩放淡入（不做平移）。
- **时间 / 日期选择**：课程、作息、调休、学期里的时间改为小时 / 分钟双列滚轮弹窗（左小时右分钟，上下滑动选择），日期改为年 / 月 / 日三列滚轮弹窗，不再弹键盘输入。
- **从文件管理器导入**：注册 `ACTION_VIEW` / `ACTION_SEND`（`application/json`、`text/plain`），在文件管理器或分享面板里「用节律打开」课表 JSON 即可直接读取并导入，并提示导入的课程数。
- **备份与恢复**：导出为文件 / 从文件导入（系统文件选择器）、复制课表 JSON / 从剪贴板导入、恢复示例课表、清空课程。
- **发送课表到手表**：通过 Wearable Data Layer 把整份课表直接推到手表。

### 手表端（独立 Wear OS 应用）

- 基于 **Wear Material 3**：`AppScaffold` + `ScreenScaffold`、`TransformingLazyColumn` 鱼眼列表、`Button` / `FilledTonalButton` / `SwitchButton` 等 M3 组件、`MotionScheme.expressive()` 动效；顶部弧形 `TimeText`。
- **翻页导航**：`HorizontalPagerScaffold` 自带的 M3 `HorizontalPageIndicator`，翻页时底边浮出、停稳后淡出；翻页吸附用 `PagerScaffoldDefaults.snapWithSpringFlingBehavior`；左右滑页时两侧页面按 smoothstep 缩小淡出，带鱼眼推近感。
- **滚动指示条**：Wear M3 的 `ScrollIndicator`（`ScreenScaffold` 默认），右侧细轨道配圆头拇指，跟随滚动出现、停稳后淡出。
- 四页：**此刻**（课程名、地点、剩余分钟 + 贴表盘边缘的进度环；上课中时间显示在圆环正中）／**今日**（今日课程列表，当天没课时显示「今日无课」）／**日历**（月历；点任意一天先看那一周的周一到周日，再点一天看当天课表）／**设置**。
- **进度环**：进入「此刻」时从 0 平滑转到当前进度；上课中把顶部时间收进环心，避免压住弧线；设置 → 进度条样式（独立二级页，带实时预览圆环）里可选圆弧 / 波浪环 / 波浪动效 / 液面四档样式。
- **连续鱼眼**：列表条目在屏幕中线放大到 1.08×，越往上下缩到 0.72× 并淡出；按条目中心到中线的距离连续计算，圆表方表都生效。方屏默认关闭、圆屏默认开启，在「设置 → 显示 → 列表鱼眼」随时切换。
- **三步新手引导**：第一次打开、以及每次版本更新后，先走一遍独立的引导页：欢迎（说明首次运行会卡顿）→ 是否开启列表鱼眼 → 选择进度条样式；选完才进主界面，之后不再出现，调试中心可以重新显示。
- **滚轮时间选择**：作息编辑与自定义课程时间都用「左小时、右分钟」双列滚轮界面，上下滑动选择，不再用文本输入。
- **添加课程不再强制绑定作息**：选时间时除了各节课，还多一项「自定义时间」，可分别选上课 / 下课时间；编辑课程同样可切换。
- **最后一分钟显示秒**：设置 → 显示里新增开关，开启后课程结束前 60 秒「此刻」页改按秒倒计时。
- **调试中心**：不再是开关，设置里直接点「调试中心」进去；可以重播进度环、进入常驻二级页一直看加载动画、覆盖层转场、滚动条、重看新手引导，还有一个实验选项「启动时预热所有页面」——进入时把四个主页面一次性渲染，期间用加载动画覆盖，全部组合并绘制完再露出。
- **二级页是独立的一层**：调休、学期、作息、课程、导入，以及「日历 → 某一周 → 某一天 → 某节课」，都铺在 Pager 之上；推入时按 Wraive（Wear 导航 `SwipeDismissableNavHost`）同款从 0.75× 放大到 1×、0.1→1 淡入并在页面上叠一层 7% 白色闪光（400ms standard 曲线），背景 Pager 保持不动；向右拖是 Wear `SwipeToDismissBox` 同款的预测式返回——当前页缩到 0.7× 并往右挤、圆屏收成圆形、叠最多 30% 黑色遮罩，背景从 50% 压暗随滑动变亮，划过一半即返回，否则 200ms `LinearOutSlowInEasing` 弹回；Android 14+ 接入 `PredictiveBackHandler`，系统手势进度直接驱动同一套效果。
- **左滑操作（Wraive 同款）**：某天课程列表和调休列表用 Wear M3 的 `SwipeToReveal`，向左滑露出「更改」和「删除」；滑到底或点删除都会先弹 Wraive 同款 `AlertDialog` 二次确认，确认后真正删除（覆盖层里的本地课程与旧数据、基线里手机推来的课程都会一起清掉），取消会让滑开的行平滑收回，列表滚动时也会自动收起；列表按课程 id 显式标记每一项，删除后当前行连同滑开状态一起移除、下面的课自动补位；点按条目可进入更改：课程能改星期、节次、名称、地点、老师、颜色、单双周，调休能改类型和日期；编辑页点返回直接回到上一页，不会误入新增流程。
- **页面栈保活**：二级页栈的所有页面按索引留在组合里（更深层透明隐藏），推入 / 返回时列表滚动位置和输入状态保持不变，不会跳回顶部。
- **手表上也能自定义**：四套配色、折叠已结束的课、关掉进度环只留文字；作息可以逐节改时间、添加或删除一节（至少保留一节），改完绑定节次的课程跟着改时间；改学期总周数会把课程周次收回新学期——规则与手机端一致。加课时能填地点和老师、选颜色、设置每周 / 单周 / 双周。
- **数据来源**：手机直推（Wearable Data Layer）、文本导入、从文件导入（应用内文件浏览 + 系统文件选择器 + 应用自己的文件夹列表）、或在表上直接建课。手表本机有一层覆盖数据（`LocalOverrides`），手机再推送也不会冲掉表上的改动，设置页会标注「本机已改」，可一键清除。
- 纯黑背景，时间与进度只在分钟变化时更新。

### 外观

- 手机五套配色：**莓果红**、**电光紫**、**青苔绿**、**日光橘**、**钴海蓝**（或跟随壁纸动态取色）；手表四套：**陶土**、**苔绿**、**鸢尾**、**潮汐**。明暗模式：跟随系统 / 浅色 / 深色。
- **调试中心**：设置 → 调试 → 调试中心（不再是开关），可以看弹窗动画、加载动画、页面转场、提示条，也可以重看新手引导。

## 界面参考

界面的配色种子、形状语言与组件用法参考了下面两个开源项目，在此致谢：

- **[Wraive](https://github.com/youshen2/Wraive)** —— 手表端的界面参考：Wear Material 3 的三层深色表面、`TransformingLazyColumn` 鱼眼列表、`EdgeButton`、`MotionScheme.expressive()` 动效，以及 `HorizontalPagerScaffold` 的用法。
- **[Material3Expressive--Typecho](https://github.com/youshen2/Material3Expressive--Typecho)** —— 手机端的界面参考：MD3E 的五套高饱和种子配色、九瓣曲奇等有机几何日期戳、波浪分隔线、连接式按钮组与底部悬浮 Dock。

应用内「设置 → 关于 → 开源项目使用说明」里也有这两个项目的入口，点一下即可跳转到 GitHub。

## 快速开始

不需要任何依赖，直接装包：

1. 到 [Releases](https://github.com/shyoka/jielu/releases) 下载最新的 `Jielu-x.y.z.apk`（手机）与 `Jielu-Wear-x.y.z.apk`（手表）；
2. 手机与手表同证书签名，可直接覆盖安装。

想自己编译看下一节。

## 构建 APK

需要 JDK 17 与 Android SDK 35（Kotlin 2.0 / Compose 1.8 / Wear Compose 1.5）。

```bash
cd android
echo "sdk.dir=/path/to/Android/Sdk" > local.properties

./gradlew :app:assembleRelease    # 手机：app/build/outputs/apk/release/app-release.apk
./gradlew :wear:assembleRelease  # 手表：wear/build/outputs/apk/release/wear-release.apk
```

两个包共用同一份签名配置，`applicationId` 分别是 `com.jielu.timetable` 与 `com.jielu.timetable.wear`，可以同时装在配对的手机和手表上。

**关于签名**：仓库里不包含签名密钥。要签出正式包，在 `android/` 下新建 `keystore.properties`：

```properties
storeFile=keystore/release.jks
storePassword=******
keyAlias=******
keyPassword=******
```

没有这个文件时，`assembleRelease` 会跳过签名，仍然可以正常构建和安装。

单元测试（含 Robolectric 渲染测试）：

```bash
./gradlew :app:testDebugUnitTest :wear:testDebugUnitTest
```

## 目录结构

```
.
├── android/
│   ├── app/                    # 手机：Kotlin + Jetpack Compose + Material 3 Expressive
│   │   └── src/main/java/com/jielu/timetable/
│   │       ├── MainActivity.kt
│   │       ├── data/           # 课表模型、ScheduleStore、CourseSync、AppPrefs、WatchSender
│   │       └── ui/             # 主题、导航胶囊、有机形状与波浪线、加载动画、今日/日历/设置、各编辑面板
│   └── wear/                   # 手表：Kotlin + Compose for Wear OS（Wear Material 3）
│       ├── src/main/java/com/jielu/timetable/wear/
│       │   ├── WearApp.kt      # 入口：四页 Pager、M3 页指示器、二级页栈
│       │   ├── ui/             # 此刻/今日/日历、设置与编辑页、覆盖层栈
│       │   └── data/           # 课表模型、本地覆盖层、设置存储、Data Layer 接收
│       └── src/test/           # 数据层单测 + Robolectric 渲染测试
├── docs/avatar.jpg             # README 头像
├── CHANGELOG.md
├── LICENSE
└── README.md
```

## 数据模型

手机端把整份课表以 JSON 存在 `SharedPreferences` 的 `jielu.schedule` → `json` 键里，格式与导出文件一致：

```jsonc
{
  "term": { "start": "2026-08-31", "weeks": 18 },
  "periods": [{ "start": "08:00", "end": "08:45" }],
  "courses": [
    {
      "id": "mon-math",
      "name": "高等数学 A",
      "day": 1,                    // 0 = 周日
      "start": "08:00",
      "end": "09:40",
      "room": "求真楼 201",
      "teacher": "王建国",
      "kind": "公共基础",
      "credits": 4,
      "tone": "iris",              // 课程色
      "weekStart": 1,
      "weekEnd": 16,
      "parity": "all",             // all | odd | even
      "periodStart": 1,
      "periodEnd": 2,              // 与作息表联动，可为 null
      "note": "本周：定积分的换元法与分部积分。"
    }
  ],
  "adjustments": []
}
```

周次由 `term.start` 与实际日期算出，所以改开学日期，全学期的单双周都会跟着重排。

## 技术说明

- **手机端**：单 Activity + Compose；`ScheduleStore` 用 `StateFlow` 推送课表，修改都是「拷贝数据 → 写入 SharedPreferences → 推送」。数据层与手表端同源（`ScheduleData`），作息/学期的联动规则由 `CourseSync` 这个纯函数实现。
- **底部导航**：自绘胶囊容器 + `Animatable<Float>` 指示位置；`pointerInput` 监听横向拖动，拖动时只移动指示块、松手才切到最近的页面并用弹簧吸附；点击不显示方形水波纹、不触发触觉反馈；选中图标外圈描边淡入。
- **M3E 形状与波浪**：`OrganicShape` 在极坐标下按 `1 - depth + depth·cos(nθ)` 生成轮廓，用作日期戳、周条与色块；`WavyDivider` 用 `Canvas` 画正弦线，压在标题、主卡与分组下面。
- **M3E 加载动画**：空心描边在圆、圆角方形（超椭圆）、三角形、五边形、六边形之间切换，每次切换单独使用一条「慢到快」曲线；边框上有一段高亮加载线沿轮廓循环奔跑，整体缓慢旋转。调试中心里的加载动画演示是常驻二级页，会一直显示。
- **手表端**：Wear Material 3 1.5；`AppScaffold` + `ScreenScaffold` 管理 `TimeText`、`ScrollIndicator`；`TransformingLazyColumn` + 自绘 `FisheyeSpec` 做鱼眼缩放（可在设置里开关）；`JieluListScope` 保留原 `item {}` / `items()` 的写法并在内部套变换；`HorizontalPagerScaffold` + Wear Foundation `HorizontalPager` 负责翻页；`StackLayer` 按 Wraive 的 Wear 导航转场做 0.75→1 缩放淡入、7% 白色闪光与 SwipeToDismissBox 式预测返回。
- **手表数据层**：手机用 `Wearable.getDataClient().putDataItem()` 发 `/jielu/data`，手表由 `WearableListenerService` 接收；基线 + `LocalOverrides` 对象级合并，避免每次重新解析 JSON。
- **新手引导**：手表用 `SettingsStore.hintVersion`、手机用 `AppPrefs.onboardingVersion` 记录上次走完引导时的 `VERSION_CODE`，版本变了再出现一次；调试中心可以重置。

## 隐私

没有网络请求，APK 不申请 `INTERNET` 权限。课程、偏好、主题只存在本机；只有你主动点击「在 GitHub 打开」「下载手表版」「意见反馈」时才会打开系统浏览器。导出文件和发送到手表都由你主动触发。

## 已知限制

- 没有课程提醒：应用不发通知，也不做后台提醒，课表只在你打开时呈现。
- 没有云同步与多设备合并，换设备请用「备份与恢复」导出 JSON。
- **手表同步依赖 Google Play 服务**：手机端用 Wearable Data Layer 推送，国产无 GMS 的手机会提示「缺少 Google Play 服务」；这种情况下请在手表端用「从文件导入」或「粘贴课表文本」。
- **Wear OS 的系统文件选择器可能选不了 JSON**：不少手表的 DocumentsUI 只列媒体文件，或只认特定 MIME 导致课表 JSON 变灰。现在「从文件导入」需要先授权再浏览，提供多条路：①「授权并浏览 Download 目录」（免应用存储权限）——用 SAF 目录授权选一次 Download（或任意目录），应用内直接列目录、点 JSON 导入，不受系统选择器 MIME 过滤影响，授权会持久记住；②「授权并浏览手表文件」——授权「所有文件访问」（Android 11+；旧系统请求读存储权限）后在应用内浏览任意目录，系统没有授权页时会改为引导先授权 Download 目录；③系统选择器同时声明 json / 纯文本 / 二进制与 `*/*` 并带 `ACTION_GET_CONTENT` 兜底；④文件管理器 / 分享面板里「用节律打开」JSON（`ACTION_VIEW` / `ACTION_SEND`）直接导入（手机端同样支持）；⑤应用专属文件夹列表不需要任何权限。
- **调课只按日期生效**：把 A 日的课挪到 B 日时，B 日原有的课程会被临时替换，不会自动合并两套课表。
- 手表端可以建课、删课、调休、改学期与作息，但**不能编辑已有的课程字段**（改名、换教室、改周次仍需在手机端做）。
- 首次安装后的头几十秒可能有 ART 编译带来的卡顿，属于系统行为。应用已内置 `baseline-prof.txt` 引导安装 / 更新后的 dexopt；想立刻完成完整编译，可连电脑执行 `adb shell cmd package compile -m speed -f com.jielu.timetable.wear`。

## 关于作者

<table>
  <tr>
    <td width="72"><img src="docs/avatar.jpg" width="60" alt="shyoka" style="border-radius:50%" /></td>
    <td><b>shyoka</b> · <a href="https://github.com/shyoka">github.com/shyoka</a><br/>
    提出这个项目要解决的问题：进入即课表、小屏省电、能在手腕上用。需求、取舍与验收都由他决定。</td>
  </tr>
  <tr>
    <td align="center"><b>WB</b></td>
    <td><b>WorkBuddy</b><br/>由 DeepSeek 和 MiniMax 编译。</td>
  </tr>
</table>

应用内也有署名（shyoka 与 WorkBuddy）：手机「设置 → 关于」，手表「设置 → 关于」。头像圆形裁切，点名字打开 GitHub 主页。

## 许可证

[MIT](LICENSE) © 2026 shyoka
