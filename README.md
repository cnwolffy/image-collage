# 图片拼图 Image Collage

一款 Android 图片应用。首页提供编辑、拼图、相机三个入口：单张照片可裁切、滤镜、调整、马赛克、旋转、镜像、翻转，并叠加文本和手绘；拼图支持 2 到 9 张照片；相机可直接拍照并保存到相册。

[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Version](https://img.shields.io/badge/version-1.0.1.103-blue)](app/build.gradle.kts)

仓库地址：[https://github.com/cnwolffy/image-collage](https://github.com/cnwolffy/image-collage)

![imag01](docs/img01.png)

## 功能

- **首页**：编辑、拼图、相机三个入口。
- **编辑**：选择 1 张照片后，可裁切、滤镜、调整、马赛克、旋转 90°、镜像、翻转，并添加文本和手绘。
- **相机**：打开后直接预览拍照，照片保存到相册 `Pictures/ImageCollage`。后续会扩展为水印相机。
- **选图**：拼图支持 2 到 9 张照片。系统提供 Photo Picker 时走系统选图；否则使用应用内相册，也可从文件中选择图片。
- **模板**：按照片数量提供对应拼图模板，当前共 99 套，覆盖均分、错位、斜切等布局。
- **边界**：可调外边距、内边距和圆角。
- **比例**：A4、1:1、3:4、4:3、4:5、5:4、9:16、16:9、2:3、3:2。
- **底图**：白色、浅粉、浅黄、浅蓝、深灰、红色、绿色。
- **格子编辑**：拖动调整格子分界，双指缩放和移动照片，交换两张照片的位置。
- **单图工具**：适应长边 / 保持比例、裁切、旋转 90°、镜像、翻转、删除。
- **裁切**：自由裁切，以及 1:1、2:3、3:2、3:4、3:5、4:3、5:3、5:7、7:5、9:16、16:9。
- **滤镜**：原图加 A1 到 A32，可作用于当前照片，也可作用于全部照片。
- **调整**：亮度、对比度、饱和度、色彩，可恢复默认值。
- **马赛克**：画笔、橡皮、撤销、重做、清空。
- **文本**：颜色、字体、描边、阴影、背景、对齐，支持拖动、缩放和旋转。
- **手绘**：画笔、橡皮、颜色、粗细、撤销、重做、清空。
- **导出**：按当前预览渲染 JPEG，长边 2048 像素，保存到相册 `Pictures/ImageCollage`。

图像处理在 CPU 上完成，包括滤镜、调整、马赛克和最终拼图渲染。

## 环境要求

- Android Studio 最新稳定版
- JDK 17 或更高版本
- Android SDK，`compileSdk` 37
- 设备或模拟器：Android 7.0（API 24）及以上

当前版本：

| 字段 | 值 |
| --- | --- |
| applicationId | `tech.honghu.image_collage` |
| versionName | `1.0.1.103` |
| versionCode | `103` |
| minSdk | 24 |
| targetSdk | 37 |

## 快速开始

```bash
git clone https://github.com/cnwolffy/image-collage.git
cd image-collage
```

用 Android Studio 打开项目，等待 Gradle Sync 完成后，连接设备或启动模拟器并运行 `app`。

命令行构建 Debug 包：

```bash
# Windows
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

构建产物位于：

```text
app/build/outputs/apk/debug/image-collage-debug_1.0.1.103.apk
```

安装到已连接设备：

```bash
adb install -r app/build/outputs/apk/debug/image-collage-debug_1.0.1.103.apk
```

运行单元测试：

```bash
# Windows
.\gradlew.bat test

# macOS / Linux
./gradlew test
```

## 使用说明

1. 打开应用，在首页选择 **编辑**、**拼图** 或 **相机**。
2. **编辑**：选择 1 张照片，使用底部工具处理，完成后点右上角 **保存**。
3. **拼图**：选择 2 到 9 张照片，在底部切换 **模板**、**边界**、**比例**、**底图**。点击某一格照片后，可交换、适应长边、裁切、滤镜、调整、马赛克、旋转、镜像、翻转或删除。点击 **更多** 可对全部照片应用滤镜或调整，也可添加文本、手绘或继续加图。完成后点右上角 **保存**。
4. **相机**：授权后进入预览，点击底部快门拍照，照片会写入系统相册。

没有系统 Photo Picker 的设备会进入应用内相册。相册中找不到的图片，可以使用 **从文件中选择**。

## 权限

| 权限 | 用途 |
| --- | --- |
| `READ_MEDIA_IMAGES` | Android 13 及以上读取相册照片 |
| `READ_MEDIA_VISUAL_USER_SELECTED` | Android 14 及以上的部分照片访问 |
| `READ_EXTERNAL_STORAGE` | Android 12 及以下读取相册照片 |
| `WRITE_EXTERNAL_STORAGE` | Android 9 及以下保存图片到相册 |
| `CAMERA` | 打开相机拍照 |

Android 10 及以上保存到相册走 MediaStore，无需再申请写存储权限。系统 Photo Picker 选图时，也不需要先授予相册读取权限。

## 技术栈

- Kotlin
- Jetpack Compose + Material 3
- Android ViewModel / StateFlow
- Android Graphics：`Bitmap`、`Canvas`、`ColorMatrix`、`ImageDecoder`
- MediaStore 读写相册
- Gradle 9.6、Android Gradle Plugin 9.5.3

## 项目结构

```text
image-collage/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── java/tech/honghu/image_collage/
│       │   │   ├── MainActivity.kt
│       │   │   ├── collage/          # 拼图编辑、渲染与照片处理
│       │   │   └── ui/theme/         # Compose 主题
│       │   ├── res/                  # 图标、文案与布局资源
│       │   └── AndroidManifest.xml
│       ├── test/                     # 单元测试
│       └── androidTest/
├── gradle/libs.versions.toml
├── build.gradle.kts
└── settings.gradle.kts
```

核心代码集中在 `app/src/main/java/tech/honghu/image_collage/collage/`：

| 文件 | 职责 |
| --- | --- |
| `CollageScreen.kt` | 编辑器界面与交互 |
| `CollageViewModel.kt` | 编辑状态与业务逻辑 |
| `CollageLayout.kt` | 模板、比例与格子布局 |
| `CollageRenderer.kt` | 导出渲染 |
| `PhotoAlbum.kt` | 应用内相册与选图回退 |
| `PhotoFilterEngine.kt` | 滤镜 |
| `PhotoAdjustEngine.kt` | 亮度、对比度、饱和度、色彩 |
| `MosaicEngine.kt` | 马赛克 |
| `CollageText.kt` | 文字叠加 |
| `DoodleStroke.kt` | 手绘笔迹 |

## 参与贡献

欢迎提交 Issue 和 Pull Request。

1. Fork 本仓库
2. 新建分支：`git checkout -b feature/your-feature`
3. 提交修改：`git commit -m "描述这次改动"`
4. 推送分支：`git push origin feature/your-feature`
5. 发起 Pull Request

提交前请确认项目可以编译，相关单元测试可以通过。

## 许可证

本仓库目前还没有添加开源许可证文件。在正式选择并加入许可证之前，默认保留所有权利。
