# Android Intent 实验报告

## 一、实验目的

1. 理解 Intent（意图）作为 Android 组件之间传递请求与信息的消息对象的基本概念，区分显式 Intent 与隐式 Intent。
2. 理解跨应用 Activity 的启动与交互方式，掌握系统图片选择器与隐式 Intent 之间的关联。
3. 掌握 Activity 返回结果的基本机制，学会使用 Activity Result API 处理跨应用调用的返回值。
4. 理解 URI 与媒体资源访问的关系，了解 Android 的媒体访问隐私保护机制。
5. 理解隐式 Intent 的匹配机制，掌握 Action、Data、Category 和 MIME Type 在 Intent 匹配中的作用。
6. 掌握应用间交互的基本方式，理解目标应用缺失时的异常处理。
7. 学习 Jetpack Compose 声明式界面开发，理解状态变化驱动界面更新的机制。

## 二、实验环境

| 项目 | 实验环境 |
|---|---|
| 开发工具 | Android Studio |
| 开发语言 | Kotlin |
| 操作系统 | Windows |
| 测试设备 | Pixel 6 模拟器 |
| 模拟器系统 | Android 14（API 34） |
| UI 开发技术 | Jetpack Compose、Material 3 |
| 构建工具 | Gradle（AGP 9.1.1、Kotlin 2.2.10） |
| SDK 配置 | compileSdk 37、targetSdk 36、minSdk 24 |
| 版本管理 | Git |

## 三、实验内容与实现过程

### 3.0 实验整体结构

两个实验放在同一个工程中，使用单 Activity + 多 Composable 页面的方式组织，通过枚举记录当前页面，并在 `MainActivity` 中完成切换；在实验页面内按系统返回键时回到首页。

```kotlin
private enum class Screen { Home, PhotoPicker, IntentToolbox }

var currentScreen by rememberSaveable { mutableStateOf(Screen.Home.name) }

BackHandler(enabled = currentScreen != Screen.Home.name) {
    currentScreen = Screen.Home.name
}
```

工程中的关键文件如下：

| 文件 | 作用 |
|---|---|
| `MainActivity.kt` | 应用入口，负责三个页面之间的切换与返回逻辑 |
| `ui/screen/HomeScreen.kt` | 首页，提供两个实验的入口卡片 |
| `ui/screen/PhotoPickerScreen.kt` | 实验一：图片选择与预览 |
| `ui/screen/IntentToolboxScreen.kt` | 实验二：隐式 Intent 工具箱 |
| `res/values/strings.xml` | 界面文案资源 |

### 3.1 实验一：Photo Picker 图片选择与预览

**实验要求：**

开发一个简单的图片选择应用。用户点击按钮后进入系统照片选择器，选择一张图片并返回原页面，应用显示选中的图片；再次选择图片时更新预览内容。

**实现过程：**

界面使用 `Scaffold` 与顶部标题栏组织，主体区域为 `Column`。

1. 未选择图片的状态：显示一个圆角占位卡片，卡片内居中显示“暂无图片”及操作提示，底部放置“选择图片”按钮。
2. 已选择图片的状态：显示“已选图片”标题、图片预览卡片和“重新选择”按钮。
3. 两种状态共用一个按钮事件，按钮始终拉起系统照片选择器。

图片选择通过 Activity Result API 的 `PickVisualMedia` 契约完成。选中结果在回调中以 `Uri` 形式返回，用户取消选择时回调参数为 `null`，因此代码中做了判空处理，保证取消选择时保留原有的预览内容。`Uri` 状态使用 `rememberSaveable` 保存，屏幕旋转等配置变更后不会丢失。

```kotlin
var imageUri by rememberSaveable { mutableStateOf<Uri?>(null) }

val pickImageLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
) { uri ->
    // 用户取消选择时回调为 null，此时保留原有预览内容
    if (uri != null) imageUri = uri
}

pickImageLauncher.launch(
    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
)
```

需要说明的是，`PickVisualMedia` 内部使用的就是隐式 Intent：应用只声明“我要选一张图片”这一请求，由系统匹配并启动照片选择器（Photo Picker），选择器运行在系统进程中，因此本应用不需要申请任何读取媒体或存储权限，这正体现了 Android 的媒体访问隐私保护机制。

拿到 `Uri` 后，应用并不直接读取文件路径，而是通过 `ContentResolver` 打开输入流读取图片数据。为避免高分辨率照片整幅解码造成内存占用过高，解码时先读取图片尺寸，再按 2 的幂设置 `inSampleSize` 进行降采样，最终把上限控制在 1600 像素。解码放在 IO 线程执行，通过 `produceState` 把结果转换为 Compose 的状态，解码完成后界面自动刷新。

```kotlin
val bitmap by produceState<Bitmap?>(initialValue = null, uri) {
    value = withContext(Dispatchers.IO) { decodeSampledBitmap(context, uri) }
}

var sampleSize = 1
while (bounds.outWidth / sampleSize > MAX_PREVIEW_SIZE ||
    bounds.outHeight / sampleSize > MAX_PREVIEW_SIZE
) {
    sampleSize *= 2
}
```

图片显示使用 `Image` 组件，配合 `ContentScale.Fit` 等比完整显示，保证不同比例的图片都不会被裁切。

**实验结果：**

应用启动后显示“暂无图片”空状态；点击“选择图片”后进入系统照片选择器，选中一张图片即返回本页，界面切换为“已选图片”并显示图片；再次点击“重新选择”可更换图片并更新预览，取消选择时原图片保留。通过本实验，理解了跨应用 Activity 的启动与结果回传机制、URI 与媒体资源的关系，以及照片选择器的权限保护方式。

### 3.2 实验二：使用隐式 Intent 调用系统应用

**实验要求：**

开发一个“Intent 工具箱”应用，通过不同按钮调用设备上的浏览器、拨号、短信、地图、邮件、分享和系统设置等功能。

**实现过程：**

页面由标题栏和一个可滚动的按钮列表组成，每个按钮由 `FilledTonalButton` 实现，按钮内分为主标题和功能说明两行。七个按钮分别构造不同的隐式 Intent，具体组成如下：

| 功能 | Action | Data / MIME Type | 额外信息 |
|---|---|---|---|
| 打开网页 | `ACTION_VIEW` | `https://developer.android.com/` | — |
| 打开拨号界面 | `ACTION_DIAL` | `tel:10086` | — |
| 编辑短信 | `ACTION_SENDTO` | `smsto:10086` | `sms_body` |
| 打开地图 | `ACTION_VIEW` | `geo:0,0?q=北京天安门广场` | — |
| 编辑邮件 | `ACTION_SENDTO` | `mailto:service@example.com?subject=…&body=…` | 主题与正文写在 URI 查询参数中 |
| 分享文本 | `ACTION_SEND` | `type = "text/plain"` | `EXTRA_TEXT` |
| 打开系统设置 | `Settings.ACTION_SETTINGS` | — | — |

其中，`ACTION_DIAL` 只打开拨号盘并填入号码，不会直接拨出；`ACTION_SENDTO` 配合 `smsto:`、`mailto:` 协议预填短信与邮件内容，但不会直接发送。这与 `ACTION_CALL`、`ACTION_SEND` 等会立即执行动作的 Intent 有本质区别，也是实验要求的“预填而不执行”。

```kotlin
// 编辑短信：Action + Data（URI）+ 额外数据
Intent(Intent.ACTION_SENDTO, "smsto:10086".toUri()).apply {
    putExtra("sms_body", "这是一条由 Intent 工具箱预填的测试短信。")
}
```

地图功能使用 `geo` 协议，查询关键字需要经过 `Uri.encode` 编码后再拼接，避免中文与特殊字符破坏 URI 结构；邮件功能同样需要把主题和正文编码后写入 `mailto` 的查询参数，因为 `mailto` 属于 opaque URI，主题和正文不属于标准 Extra，Gmail 等客户端不会读取 `EXTRA_SUBJECT`、`EXTRA_TEXT`；分享功能则通过设置 `type` 指定 MIME Type，让系统按内容类型筛选出能够接收文本的应用，并弹出分享面板。

```kotlin
// 编辑邮件：主题与正文作为 mailto 的查询参数
val subject = Uri.encode("关于 Intent 实验的邮件")
val body = Uri.encode("这是一封由隐式 Intent 预填的邮件。")
Intent(
    Intent.ACTION_SENDTO,
    "mailto:service@example.com?subject=$subject&body=$body".toUri()
)
```

由于所有调用都是隐式的，最终由系统根据 Action、Data、MIME Type 匹配目标组件，如果设备上没有安装可处理该请求的应用，`startActivity` 会抛出 `ActivityNotFoundException`。因此所有启动操作统一经过一个安全启动函数，捕获异常后以 Toast 提示“未找到可以处理该操作的应用”，避免应用崩溃。

```kotlin
private fun Context.startIntentSafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, R.string.exp2_no_app, Toast.LENGTH_SHORT).show()
    }
}
```

**实验结果：**

“Intent 工具箱”页面正常显示七个功能按钮，点击各按钮可分别打开浏览器访问指定网址、打开拨号盘并填入号码、进入短信编辑界面并预填收件人与内容、打开地图搜索指定地点、进入邮件编辑界面并预填收件人主题正文、弹出系统分享面板以及进入系统设置页面。在缺少对应应用的模拟器上点击相关按钮时，应用弹出 Toast 提示而不会崩溃。通过本实验，理解了隐式 Intent 的匹配规则与应用间交互的基本方式。

## 四、实验运行结果截图

### 4.1 首页入口

<p align="center">
  <img src="screenshots/Home.png" width="280" alt="首页入口">
</p>

### 4.2 实验一运行效果

| 初始状态：暂无图片 | 选择图片后返回预览 |
|---|---|
| <img src="screenshots/PhotoPicker_Empty.png" width="250"> | <img src="screenshots/PhotoPicker_Selected.png" width="250"> |

### 4.3 实验二运行效果

| Intent 工具箱界面 | 打开网页 |
|---|---|
| <img src="screenshots/IntentToolbox.png" width="250"> | <img src="screenshots/Intent_Web.png" width="250"> |

| 打开拨号界面（预填 10086） | 编辑短信（预填收件人与内容） |
|---|---|
| <img src="screenshots/Intent_Dial.png" width="250"> | <img src="screenshots/Intent_Sms.png" width="250"> |

| 打开地图（搜索北京天安门广场） | 编辑邮件（预填收件人、主题与正文） |
|---|---|
| <img src="screenshots/Intent_Map.png" width="250"> | <img src="screenshots/Intent_Mail.png" width="250"> |

| 分享文本（系统分享面板） | 打开系统设置 |
|---|---|
| <img src="screenshots/Intent_Share.png" width="250"> | <img src="screenshots/Intent_Settings.png" width="250"> |

## 五、实验中遇到的问题及解决方法

### 5.1 依赖库要求的 compileSdk 版本高于工程配置

工程模板的 `compileSdk` 为 36，而 `androidx.core:core-ktx:1.19.1` 等依赖要求编译版本不低于 37，构建时在 `checkDebugAarMetadata` 任务处报错。

解决方法：将 `app/build.gradle.kts` 中的 `compileSdk` 调整为 `release(37)`，使编译版本满足依赖要求。

### 5.2 高分辨率图片解码占用内存过大

最初直接使用 `BitmapFactory.decodeStream` 解码整张照片，遇到相机拍摄的大图时内存占用明显升高，存在 OOM 风险。

解决方法：先以 `inJustDecodeBounds = true` 读取图片尺寸，按最大边长 1600 像素计算 `inSampleSize` 后再解码，把预览图控制在合理大小。

### 5.3 取消选择导致预览被清空

照片选择器在用户按返回键取消时同样会回调，但返回的 `Uri` 为 `null`，最初直接把 `null` 写入状态，导致已经选好的图片被清空。

解决方法：回调中判断 `uri != null` 才更新状态，保证取消操作不影响已有预览。

### 5.4 部分按钮在模拟器上点击无响应

模拟器未安装地图、邮件等应用时，隐式 Intent 找不到匹配的组件，`startActivity` 抛出 `ActivityNotFoundException`，导致应用直接崩溃。

解决方法：封装 `startIntentSafely` 统一捕获该异常并给出 Toast 提示，同时这也是实验要求的异常处理环节。

### 5.5 旋转屏幕后预览丢失

图片状态若只用 `remember` 保存，Activity 重建后状态会被重置。

解决方法：改用 `rememberSaveable` 保存 `Uri`，配置变更后仍能恢复预览。

### 5.6 邮件主题与正文未能预填

最初使用 `ACTION_SENDTO` + `mailto:` 并通过 `EXTRA_SUBJECT`、`EXTRA_TEXT` 传递主题和正文，实际打开 Gmail 写信页时只有收件人被预填，主题和正文为空。

解决方法：`mailto` 是 opaque URI，主题和正文并不属于 Gmail 处理 `ACTION_SENDTO` 时读取的标准 Extra。改为把 `subject` 和 `body` 经 `Uri.encode` 编码后作为 `mailto` 的查询参数拼接，重新运行后收件人、主题、正文均正确预填。

## 六、实验总结

本次实验围绕 Android 的 Intent 机制完成了两个功能模块。

实验一通过系统照片选择器实现了图片选择与预览。整个过程中应用没有声明任何媒体读取权限，只通过隐式 Intent 描述“选择一张图片”的请求，由系统组件完成选择，并通过 Activity Result API 拿回结果 URI。这一流程直观地体现了跨应用 Activity 的启动与结果回传机制，也说明了 URI 在媒体资源访问中的作用以及照片选择器带来的隐私保护。

实验二通过“Intent 工具箱”练习了隐式 Intent 的构造方式。Action 决定要执行的动作，Data 以 URI 形式携带目标数据，MIME Type 帮助系统筛选合适的处理者，Extra 用于传递附加内容；而 `ACTION_DIAL` 与 `ACTION_CALL`、`ACTION_SENDTO` 与 `ACTION_SEND` 的差异也说明 Intent 的粒度直接决定了用户交互的边界。由于目标应用由系统匹配决定，必须考虑目标缺失的情况，异常捕获是应用间交互中不可缺少的一环。

此外，通过 Compose 的状态管理完成了两个页面的界面更新，进一步体会到“状态变化驱动界面刷新”的声明式开发思路。本次实验加深了对 Android 组件通信机制的理解，为后续开发中跨应用协作与组件解耦打下了基础。

## 七、参考资料

1. Intent 与 Intent Filter：https://developer.android.google.cn/guide/components/intents-filters
2. 常见 Intent（Common Intents）：https://developer.android.google.cn/guide/components/intents-common
3. Activity Result API：https://developer.android.google.cn/training/basics/intents/result
4. Photo Picker 官方文档：https://developer.android.google.cn/training/data-storage/shared/photopicker
5. Jetpack Compose 官方文档：https://developer.android.google.cn/develop/ui/compose
6. 课程实验指导材料：《Android Intent 实验》
