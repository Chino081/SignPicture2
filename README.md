# SignPicture

SignPicture 是一个面向 Minecraft 26.2 + Fabric 的客户端图片告示牌模组。它复刻旧版 SignPicture 的核心体验：把图片链接和参数写入告示牌文本，并在客户端把对应图片渲染到告示牌位置。

当前版本：`2.0.1`

## 环境要求

- Minecraft `26.2`
- Java `25`
- Fabric Loader `>=0.19.3`
- Fabric API `0.152.1+26.2`
- Forge Config API Port `>=26.2.0`
- Mod Menu 可选

发布 jar 会内嵌 Forge Config API Port 和图片解码相关依赖，但仍建议确认 Fabric API 已安装。

## 主要功能

- 使用普通告示牌保存图片链接和显示参数。
- 支持 PNG、JPEG、WEBP 和 GIF 图片加载。
- 支持 HTTP/HTTPS 图片链接。
- 支持图片缓存、下载重试、尺寸限制和加载线程配置。
- 支持图片大小、X/Y/Z 偏移和旋转参数。
- 支持放置前预览、固定预览和浮动预览。
- 支持“查看告示牌”模式：显示告示牌模型和原始文字，同时把图片变透明。
- 支持连续放置模式。
- 支持图片告示牌设置界面：读取链接、读取参数、打开链接、重新加载、重新下载。
- 支持隐藏图片告示牌的原版告示牌模型和文字。
- 兼容原版渲染、Fabric Indigo 和 Sodium 的方块模型渲染路径。

## 使用方式

默认按键是 `\`，打开 SignPicture 编辑界面。

常用流程：

1. 打开编辑界面。
2. 在底部输入图片链接。
3. 按需调整宽高、X/Y/Z 偏移和旋转。
4. 使用“预览”查看放置效果。
5. 使用“放置”进入放置模式。
6. 在世界中放置告示牌，模组会自动把图片信息写入告示牌文本。

按钮说明：

- `查看告示牌`：切换显示原告示牌模型和文字，图片会按配置透明度显示。
- `预览`：切换图片预览。
- `上传`：保留旧版入口，目前未迁移完成。
- `打开链接`：用系统浏览器打开当前图片链接。
- `粘贴链接`：从剪贴板粘贴图片链接。
- `连续`：放置或设置后保留当前模式。
- `设置`：进入图片告示牌设置模式。
- `放置`：进入图片告示牌放置模式。

客户端命令：

```text
/signpic image open <url>
/signpic reload
```

`/signpic image open <url>` 会用指定链接打开编辑界面。  
`/signpic reload` 会清空图片缓存并重新加载。

## 配置

配置文件：

```text
.minecraft/config/signpic.toml
```

默认缓存目录：

```text
.minecraft/signpic
```

可以通过 `General.SignpicDir` 修改缓存和元数据目录。

常用配置：

- `Image.WidthLimit` / `Image.HeightLimit`：图片最大处理尺寸。
- `Image.AnimateGif`：是否播放 GIF 动图。
- `Http.HttpThreads`：下载线程数。
- `Http.DownloadTimedout`：下载超时时间。
- `Content.MaxByte`：下载大小上限。
- `Render.Opacity.ViewSign`：查看告示牌模式下图片透明度。
- `Render.Opacity.PreviewFixedSign`：固定预览透明度。
- `Render.Opacity.PreviewFloatedSign`：浮动预览透明度。
- `Debug.DebugLog`：是否输出调试日志。

## 构建

在项目根目录运行：

```powershell
.\gradlew.bat clean build
```

构建产物：

```text
build/libs/SignPicture-26.2-fabric-2.0.1.jar
```

安装到游戏：

```text
复制 build/libs/SignPicture-26.2-fabric-2.0.1.jar 到 .minecraft/mods
```

当前测试实例使用的路径：

```text
E:/Minecraft/.minecraft/versions/Mc梦想天域/mods/SignPicture-26.2-fabric-2.0.1.jar
```

## 项目结构

```text
src/main/java/net/teamfruit/signpic
  client/      客户端按键和交互逻辑
  config/      Forge Config API Port 配置
  entry/       告示牌文本和图片条目解析
  gui/         编辑界面和设置界面
  image/       图片下载、解码、缓存和纹理上传
  mixin/       告示牌写入、渲染隐藏和兼容 Mixin
  mode/        当前编辑/放置/预览状态
  render/      世界图片渲染、告示牌模型隐藏和刷新
```

资源目录：

```text
src/main/resources
  assets/signpic/lang/      语言文件
  assets/signpic/textures/  图标和状态贴图
  signpic.mixins.json       Mixin 配置
  fabric.mod.json           Fabric 模组元数据
```

## 兼容说明

这是客户端模组，不需要服务端安装即可使用。图片信息保存在告示牌文本中，因此没有安装本模组的玩家会看到原始告示牌文字，安装本模组的玩家会看到图片。

如果安装 Sodium，模组会使用 Sodium 的区块刷新入口处理图片告示牌模型隐藏。如果没有安装 Sodium，则使用原版/Fabric 渲染路径处理。

## 已知限制

- 上传接口入口已保留，但当前 Fabric 26.2 版本尚未完成上传服务迁移。
- 图片能否下载取决于客户端网络环境和图片源是否允许访问。
- 过长的链接或参数可能超过告示牌 60 字符容量，需要使用短链接或减少参数。

## 版本记录

### 2.0.1

- 修复图片告示牌模型隐藏问题。
- 修复首次放置后需要周围方块变化才隐藏模型的问题。
- 修复查看告示牌模式下模型和文字不同时显示的问题。
- 修复 Y 轴偏移方向和默认尺寸放置问题。
- 补齐现代 Fabric 26.2 构建、配置和渲染兼容实现。
