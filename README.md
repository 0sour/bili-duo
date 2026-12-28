<p align="center">
  <img src="docs/images/app-icon.png" width="112" alt="Bili-Duo app icon">
</p>

<h1 align="center">Bili-Duo</h1>

<p align="center">
  <strong>双屏 B 站客户端</strong><br>
  为 Retroid Pocket Duo、AYN Thor 这类上下双屏 Android 掌机设计
</p>

<p align="center">
  <img alt="version" src="https://img.shields.io/badge/version-0.2.0--rc74-FB7299">
  <img alt="status" src="https://img.shields.io/badge/status-test%20build-orange">
  <img alt="Android" src="https://img.shields.io/badge/Android-24%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-1.9.23-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Compose" src="https://img.shields.io/badge/Jetpack%20Compose-2024.04-4285F4?logo=jetpackcompose&logoColor=white">
  <img alt="Media3" src="https://img.shields.io/badge/Media3-1.4.1-FF6D00">
  <img alt="tests" src="https://img.shields.io/badge/tests-381%20passing-brightgreen">
  <img alt="license" src="https://img.shields.io/badge/license-MIT-blue">
</p>

上屏只负责视频画面，下屏用一块 `Presentation` 承载完整 UI；手柄和触摸共用同一棵
Compose 焦点树，没有「现在在控上屏还是下屏」的模式切换，也没有上屏 OSD。

> 当前版本：**0.2.0-rc74**（versionCode 101，第十六版测试版）
> 下载：https://github.com/0sour/bili-duo/releases/tag/v0.2.0-rc74
> 国内下载站：https://bili-duo.sourden.xyz/
> 状态：**测试版**，381 个单元测试通过。可分别交换 A/B 功能和提示，在设置中试按手柄。
> SELECT 打开菜单，START 控制视频和直播播放。UP 主资料卡随滚动收起，视频和合集分别记住浏览位置。
> 亮色模式采用灰白背景、浅色卡片和粉色图标。
> rc72 的高刷弹幕时钟修复、海外 DASH/直播容灾与长回复展开，以及 rc67 的私信只读、
> 播放器截图、PGC 大会员引导、rc65 单屏模式、rc64 消息中心/新番时间表、rc63 DFM
> 弹幕引擎和 rc50–rc66 的既有功能继续保留。

## 界面预览

每张图为上下屏对照：上方是 1920×1080 上屏，下方是 1280×960 下屏。

| 首页 · 排行（焦点预览） | 推荐 · 亮色主题 |
| --- | --- |
| ![首页双屏](docs/images/pairs/home.png) | ![亮色首页双屏](docs/images/pairs/light.png) |
| **视频播放 · 弹幕 + 控制台** | **稍后再看（上屏预览）** |
| ![视频播放双屏](docs/images/pairs/player.png) | ![稍后再看双屏](docs/images/pairs/watchlater.png) |
| **直播列表 · 关注主播 / 分区** | **直播播放 · 历史弹幕 + 实时弹幕** |
| ![直播列表双屏](docs/images/pairs/live.png) | ![直播播放双屏](docs/images/pairs/live-console.png) |
| **番剧 / 影视（PGC）** | **关注动态** |
| ![番剧双屏](docs/images/pairs/anime.png) | ![动态双屏](docs/images/pairs/dynamic.png) |

截图来自 Retroid Pocket Duo 实机，使用公开推荐、直播、动态与稍后再看中的视频
内容，不包含账号 UID、昵称或头像。

---

## 特性

### 双屏与输入

- **上屏只读**：唯一的 `PlayerView(useController=false)`，没有控制条、按钮或可聚焦
  控件；无视频时显示待机 / 预览 / 人物卡 / 设置面板 / 登录引导等只读场景。
- **下屏完整 UI**：首页、搜索、播放控制台、评论、动态、直播、个人中心、设置都在
  下屏 `Presentation` 中；`canHostTasks=false` 的设备也能正常显示。
- **上下屏交换**：个人中心「交换上下屏显示」把 UI 搬到上屏、视频/预览搬到下屏；
  `AppSettings.display_swapped` 持久化，重启保持。交换后视频窗口设为不可聚焦，
  按键仍由同一套 `InputRouter` 转发，不新增第二套焦点逻辑。
- **启动器快捷方式**：长按桌面图标可选「双屏启动（下屏控制）/（上屏控制）」，
  以指定布局直接启动并记住选择；从下屏 launcher 启动会自动 re-home 到上屏双屏布局。
- **单焦点模型**：`BROWSE / PLAYER / OVERLAY` 三种状态，不再有
  `TOP_PLAYER ↔ BOTTOM_UI` 双模式和 Y 键切换。
- **键位**：Xbox/Retro 下屏幕提示始终按实体按键印字显示：**B 确认 / A 逐级返回 /
  Y 刷新·弹幕·点赞 / X 未绑定**，不随 Xbox/Retro 手柄风格变化；DS 模式显示索尼
  **✕ 确认 / ○ 返回 / □ 刷新 / △ 未绑定**。全局底栏统一显示键帽样式提示。D-pad
  移动焦点，SELECT 弹幕/字幕设置，L1/R1 切换右栏 tab。进度条可聚焦，左右键 ±10s。
- **手柄风格**：设置 → 手柄可选 **Xbox / Retro / DS**。Xbox / Retro 用于 RP Duo
  内置手柄（仅匹配系统键码映射；Retro 固件输出的 A/B、X/Y 在 `InputRouter` 归一化）；
  DS 用于外接索尼 DualSense / DS4。按键归一是**按设备**的：索尼（vendor 0x054C）
  与外接 Xbox（0x045E）始终使用标准映射，不会被 Retro 交换；DS 扳机模拟轴会转换为
  L2/R2 键事件。首次启动可选择，可跳过（默认 Xbox）。
- **亮暗色**：设置 → 外观可选 **日出日落 / 跟随系统 / 不自动切换**，侧栏左下角
  可手动快捷切换。上下双屏一起换色；上屏播放留边、视频画面、弹幕和字幕保持黑色，
  其余上屏场景走亮色。焦点环亮色为墨环 + 白分隔。
- **肩键快捷键**：L1/R1 切一级 tab（搜索页切结果类型），L2/R2 切二级筛选行；
  长按只走一格。
- **overlay 独占**：清晰度、倍速、弹幕设置、发送、图片查看等打开时独占输入，
  A 只关闭 overlay，不退出播放。

### 内容

- **首页**：直播 / 推荐 / 热门 / 排行 / 番剧 / 影视六个 tab；推荐、热门、排行、
  PGC 列表，热门支持分页。推荐卡片按 SELECT 可标记**不感兴趣**（内容不感兴趣 /
  不想看此 UP 主），成功后立即从当前列表移除。
- **搜索**：搜索建议（250ms 防抖）、历史记录、热门搜索、五种排序、分页与重试；
  支持视频 / 用户 / 专栏 / 直播 / 番剧 / 影视**六种**结果（chip 或 L1/R1 切换，
  切类型后焦点留在类型 chip，可连续切换），番剧/影视结果可直接进入 PGC 播放，
  专栏进入图文页，直播直接进直播间；用户结果可进入 UP 主空间，上屏显示人物卡；
  聚焦用户行时还显示粉丝/视频数与最近动态、最近视频（220ms 防抖 + 按 mid 缓存）。
  搜索框支持下屏系统 IME。
- **播放**：DASH 多清晰度、倍速、音量、进度 seek、分P/选集、相关推荐、UP 主空间
  入口；PGC 番剧/影视复用同一控制台，简介页可直接追番/取消追番，选集 badge 显示
  会员/抢先；UGC 视频带合集时右栏出现「合集 N」tab，可直接切集。打开视频时优先
  恢复本机分P进度，本机没有记录则读取账号云端进度（`x/player/wbi/v2` 的
  `last_play_time`），历史/收藏点击可直接续播；接近结尾或不足 5 秒的进度会从头
  播放。简介页可加入「稍后再看」，或复制当前视频/剧集的分享链接。播放行为支持
  **自动连播**（默认开）、**跳过片头/片尾**（默认关，UGC 用 `view_points`、PGC
  用剧集 `skip` 数据），播放设置第 4 个「播放」tab 可设**睡眠定时**
  （15/30/45/60/90 分钟到点暂停）。**播放器截图**：双屏下屏相机按钮（原音量
  chip 位置）、单屏全屏 HUD 右上角、单屏右侧菜单都可保存当前视频帧到
  `Pictures/Bili-Duo`（只含视频画面，不含弹幕/字幕/控制台 UI）。
- **评论**：分页、热门/最新排序、楼中楼回复分页、评论/回复点赞与点踩、长评论
  展开、评论图片缩略图与全屏查看器；登录后可发布评论/回复，并可删除自己的评论。
- **弹幕**：按 cid 拉取 XML（手动解 raw deflate），视频弹幕使用
  **DanmakuFlameMaster** 渲染（全高滚动、固定顶/底可与滚动重叠、暂停冻结、
  seek 重建）；下屏开关、透明度/速度/字号/显示区域、屏蔽词、同屏上限与
  「泳道满时」开关；**弹幕过滤**支持官方屏蔽等级 0–10、滚动/顶部/底部类型开关、
  正则屏蔽与按作者屏蔽/恢复；**离线弹幕**随下载保存 XML，本地播放断网也有弹幕；
  普通视频支持发送与撤回。直播弹幕仍使用独立的实时引擎。
- **字幕**：多字幕轨选择、开关、上屏只读字幕层；控制台「播放设置」内可调字号/
  背景/位置，播放页修改只作用于当前视频；默认值在 设置 → 播放。
- **直播**：分区 chips（一级 + 子分区）、关注主播行、双列房间、HLS 播放、
  双栏控制台、实时弹幕/SC、清晰度/音量、直播信息；网格下滚时收起二级筛选行。
  进入直播间会先拉取最近的历史弹幕补满下屏聊天列表，上屏只显示实时消息。
- **稍后再看**：个人中心新增「稍后再看」列表，支持封面/UP/时长/观看进度、
  聚焦上屏预览、单条移除确认；播放控制台简介页可加入稍后再看。
- **追番追剧**：个人中心「追番追剧」分番剧/影视两 tab，显示封面、进度、更新
  状态，聚焦上屏预览；PGC 控制台简介页可追番/取消追番。
- **动态**：关注动态流、全部/视频/图文筛选、UP 主筛选、视频直达播放、图文详情/
  画册/纯文字阅读，上屏同步只读场景；画册长图自动适应屏幕宽度、最高 8x 缩放，
  缩放/位置实时同步到上屏，全屏图使用 1600w 原图；卡片头部显示点赞状态与数量，
  B/触摸可点赞，实体左侧 Y（动作键）直接点赞/取消（优化请求、失败回滚）；
  转发/发布仍只读。
- **账号**：扫码 / 短信 / 密码三 tab 登录，二维码倒计时、B 刷新、极验 WebView；
  个人中心、历史、收藏、关注、下载、设置等二级页均为深色手柄 UI。个人页
  「消息」下有「私信」：会话列表（头像/昵称/最后一条/未读）与只读消息流，
  可向前翻旧消息，不发送、不改变未读状态。设置页为
  双栏焦点闭环：分类栏可聚焦，←/→ 在分类与内容之间切换，L1/R1 切分类，
  内容行逐行聚焦、首尾止步，卡片间距保证焦点环完整。
- **收藏**：收藏夹增删改、取消收藏；视频/音频/合集等非视频收藏也按资源类型提交
  取消请求，不再固定提示「暂不支持」。
- **下载**：播放器内下载层可选清晰度与「当前分P / 全部分P / 自选分P」；下载页
  支持全部/进行中/已完成筛选（L1/R1）、全部暂停/继续、搜索、分P 分组、进度/速度/
  剩余时间、单条与整组删除；下载完成会同时保存字幕和弹幕 XML，本地播放不依赖
  网络；设置里可查看下载目录与占用空间，清除已完成/全部下载、搜索历史、图片缓存。
- **PGC 会员标识**：选集列表显示每集的 `badge`（会员/抢先等）；播放失败且当前集为
  会员专享时，错误提示会补充「请确认大会员状态」；清晰度/音轨的会员锁定项和
  「试看」提示可打开官方大会员页面（只跳转说明，不做内购）。
- **UP 主空间**：深色资料卡（头像/签名/粉丝/视频数/关注）、视频/合集 chip 与
  计数、紧凑视频行、搜索、关注/取关确认；资料卡可聚焦，选中后上屏显示 UP 资料、
  最近动态与最近视频；视频行聚焦仍显示单条预览。

### 播放与数据

- 单一活动级 `PlayerController` / `PlayerViewModel`，上下屏共享同一播放器状态。
- 进度上报按账号隔离；支持 debug 参数 `disable_progress_report` 在测试时关闭上报。
- 登录 Cookie 仅保存在本机 SharedPreferences；OkHttp 日志为 `BASIC` 且
  `redactHeader(Cookie/Set-Cookie/Authorization)`，不打印 token、验证码或响应 body。
- Release 构建启用 R8；Retrofit suspend 泛型的 keep 规则见
  [`app/proguard-rules.pro`](app/proguard-rules.pro)。

### 技术栈

| 层 | 选型 |
| --- | --- |
| 语言 | **Kotlin 1.9.23**（主体，`app/src` 约 3.7 万行，含测试）；XML 资源；设计原型用少量 HTML/CSS/JS |
| UI | Jetpack Compose + Material3、Navigation Compose |
| 播放 | Media3 / ExoPlayer 1.4.1（DASH、HLS）、OkHttp DataSource |
| 网络 | Retrofit 2.9 + Gson、OkHttp 4.12、WebSocket（直播弹幕/SC） |
| 图片 | Coil 2.6（含 GIF）、telephoto-zoomable |
| 登录 | ZXing 二维码、极验 Geetest WebView |
| 构建 | Gradle 8.7、AGP 8.4.0、JDK 17、R8 |
| 测试 | JUnit4，308 个单元测试 |
| 架构 | Activity + Presentation、MVVM + StateFlow、单一 `PlayerController` |
| 界面语言 | 简体中文（当前未做多语言资源） |

---

## 当前状态

### 已验证

- **单元测试**：308 个用例通过（`./gradlew testDebugUnitTest`）。
- **MuMu（1280×960 / 320dpi）**：双屏壳层、首页、搜索、播放控制台、直播列表与
  HLS 播放、动态空态/登录态、单屏回退提示、签名包安装与冷启动。
- **Retroid Pocket Duo 真机**：
  - 双屏冷启动、上屏视频、下屏触摸与系统 IME、后台恢复。
  - 视频：初始聚焦播放键、B 暂停、进度 ±10s/seek、Y 弹幕、SELECT 弹幕/字幕设置、
    A 从右栏回播放键、再 A 退出。
  - 直播：初始聚焦、LB/RB 切 tab、输入框 A 收键盘、A 层级退出、触摸直点。
  - 首页 L1/R1 切 tab、直播 L2/R2 切分区、动态 L1/R1 切筛选、L2/R2 切 UP 主。
  - 直播子分区 + 关注主播行下滚自动收起、回到顶部展开。
  - 搜索视频/用户切换、用户行上屏人物卡、B 进入 UP 主空间。
  - 关注/搜索用户行聚焦：上屏显示资料、粉丝/视频数、最近动态与最近视频。
  - UP 主空间深色资料卡、视频/合集 chip、资料卡聚焦后的上屏动态/视频预览。
  - 评论图片全屏、弹幕开关/设置、字幕设置、PGC 切集、UP 主空间。
  - 评论发布/回复/删除：根评论发布后刷新出现、楼中楼回复、删除确认后从列表移除；
    测试评论已全部删除，账号状态还原。
  - 下载：清晰度 + 当前/全部分P 选择、单条与批量下载、进度/速度/剩余时间、
    全部/进行中/已完成筛选、全部暂停/继续、整组展开与删除。
  - 设置存储：下载统计/目录、清除全部下载与已完成、清除搜索历史、清除图片缓存。
  - 云端续播：本机无记录时从历史条目 1:45 的位置续播（日志与本机进度条一致）。
  - 动态点赞/取消：X 点赞 2675→2676→2675，卡片头部状态与计数同步，账号已还原。
  - 手柄审查：清晰度/倍速浮层焦点不再漏到背后、设置开关不再抢焦点、
    搜索/合集错误重试可聚焦、清晰度浮层与列表焦点环完整（MuMu 验证）。
  - rc12 修复：UGC 视频按 R1 切到「分P」不再崩溃（Gson 缺失 badge 字段为 null）。
  - rc13 焦点导航：播放键 Up → 进度条 → 返回键；左侧 chips Down 不再跳右栏；
    左右栏顶部/底部越界无反应；右栏分P/相关最后一项 Down 停住（Duo 验证）。
  - rc14 字幕设置：字幕开关移入齿轮「播放设置」菜单（弹幕/字幕分栏），新增字幕
    轨道、字号、背景、位置；去掉 chips 行字幕按钮后清晰度/倍速/弹幕/音量/齿轮
    不再被裁切（Duo 验证）。
  - rc15 设置页：卡片间距与焦点留白修复焦点环被相邻卡片/滚动边缘裁切；分类栏
    可聚焦，←/→ 进入/返回内容，L1/R1 切分类；所有行可逐行聚焦，首行/末行显式
    止步，不再跳到全局 rail（MuMu + Duo 验证）。
  - rc16 清晰度/下载浮层：滚动容器按自身边界裁切，选中行焦点环左侧/右侧被裁；
    行内容加 8dp 横向内边距，环完整（Duo 验证清晰度 1080P+ 选中态）。
  - rc17 控制台 chips 行：`horizontalScroll` 裁掉第一个 chip（清晰度）焦点环的
    左边；横向滚动内容内侧加 8dp 内边距，1080P60 chip 选中时环完整（Duo 验证）。
  - rc18 评论图片：缩略图可聚焦但缺少 `duoFocusRing`，选中时没有指示器；补上
    4dp 圆角焦点环（Duo 验证评论截图选中态）。
  - rc19 进度条焦点环：环底部与暂停/播放按钮顶部重叠约 1.75dp；进度条上下各留
    4dp/10dp 间距，环与按钮完全分开（Duo 验证）。
  - rc21 回退 rc20：右摇杆切 tab 引入的 `dispatchGenericMotionEvent` 拦截会让 Duo
    左侧方向键失灵；该功能已整体移除，`InputRouter` 不再处理摇杆事件。
  - rc22 评论区焦点：首条评论的「展开全文」按上会跳到左栏播放控制；给它显式指定
    `up` 到排序 chip，焦点留在右栏（Duo 验证）。
  - rc23 可用性收口：二级页 Header 44→56dp 且返回键接入焦点链；历史/收藏/关注/
    下载卡片与删除按钮的焦点环裁切；搜索/UP 主/评论/控制台 tab 行环裁切；评论头像
    可聚焦进 UP 主页；评论 L2/R2 切热门/最新；弹幕输入与 chips 左对齐；弹幕颜色
    改为色块；直播输入提示不再裁切；直播分区切换不再全屏闪烁；动态 UP+图文可同时
    筛选；上屏连续按 Down 不再闪回默认页。
  - rc24 焦点保持：评论 L2/R2 在播放页任意位置都能切排序并聚焦新 chip；搜索类型/
    排序、首页直播分区、动态类型/UP、下载筛选、UP 空间视频/合集在 L1/R1、L2/R2
    切换后焦点留在新选中项；二级页返回键与标题间距 8dp；弹幕发送的「位置」改为
    横向单选（滚动/顶部/底部），与颜色行同网格；连续按 B 不再出现只有左侧栏的空页。
  - rc25 下载空态：焦点在「去首页找视频 / 查看全部」时按上回到页面返回键，不再跳到
    左侧 rail 的「搜索」。
  - rc26 下载页头：返回/暂停/继续/清除/搜索按钮按 Down 显式进入页面内容（搜索态进
    搜索框，有任务进筛选 chip，空态进「去首页找视频」），不再落到左侧 rail。
  - rc27 播放页 P1 首批：右栏顺序改为「简介/评论/分P/推荐」并默认简介；简介页新增
    点赞、投币、收藏、下载四个并排按钮与点赞/硬币/收藏计数；点踩取消时点赞接口用
    `like=2`（`0` 会返回 -400）。
  - rc28 互动弹窗：投币弹窗选 1/2 枚并确认；收藏弹窗列收藏夹（已收藏的显示勾选，
    再次选择可取消）；简介页「关注」按上改为回到右栏 tab，不再跳到左栏。
  - rc29 移除「一键三连」入口，投币弹窗只保留 1/2 枚选择与确认。
  - rc30 排行子分区：排行 tab 增加「全站/动画/音乐/游戏/知识/生活/影视」chips，
    L2/R2 循环切换并聚焦新 chip，`x/web-interface/ranking/v2?rid=` 请求对应分区。
  - rc31 会员/试看/充电：`nav` 读取大会员状态，1080P+/PGC 1080P 在非会员时显示
    「大会员」并阻止切换；PGC `is_preview` 显示「试看」徽标与结束提示；视频
    `is_upower_exclusive` 显示充电专属说明（UP 卡可进主页）。DASH 缺失的 durl 线路
    显示「当前线路不支持切换清晰度」。
  - rc32 P2 首批：个人中心显示「大会员」徽标；动态详情/画册/纯文字阅读按 X 复制
    链接（避免 Presentation 启动系统分享选择器）；直播 SC 从弹幕流移到评论 tab
    顶部横幅，按 `end_time` 过期。
  - rc33 P2 收口：动态详情/纯文字阅读按 Y 或点评论数打开动态评论（`type=17`，
    只读列表/分页/重试）；直播右侧「回到直播」改为文字按钮，去掉 SkipNext 图标歧义。
  - rc34 动态阅读：详情页新增「正文 / 评论」标签页，LB/RB 切换，B 在评论页回正文；
    评论内嵌加载/点赞；取消 Y 评论入口，Y 在动态列表改为回到顶部。
  - rc35 动态评论发布：评论 tab 内联输入框，发送后显示 UP 主精选提示与「撤回」；
    自己的评论按 A 可删除；B 先关输入框键盘再回正文；修复「图文」筛选混入视频卡。
  - rc36 直播上屏弹幕：直播间的 WebSocket 弹幕实时滚动到上屏，X 开关沿用 VOD
    弹幕设置；SC 以左下角卡片显示，离开直播间自动清理。
  - rc37 下载自选分P：下载浮层支持当前P/全部/自选三档，自选列表可逐项勾选、
    全选/清空，开始按钮固定在底部；批量入队只下载勾选项。
  - rc38 SAF 下载目录：设置→存储可打开系统文件夹选择器，新下载写入所选目录
    （content:// 全链路），支持从下载页直接播放与删除；可恢复应用私有目录。
  - rc39 反馈修复：动态评论发送后自动补拉；Y 暂不映射；加载更多保持焦点；
    上屏 SC 移除、直播控制台增加弹幕开关；下载自选分P对勾与 Up/Down 焦点修正。
  - rc40 输入框统一：聚焦只显示焦点，A 弹输入法，B 收起键盘且焦点留在输入框；
    再按 B 才返回。搜索/登录/评论/弹幕发送进入时不再自动弹键盘。
  - rc41 输入框逐项：C 11 处进入不抢焦点、A 2 处选中待命、B 4 处进入即弹；
    统一 `DuoTextFieldGate`；去掉搜索页重复提交按钮；修复冷启动首次 IME 不弹。
  - rc42 图片缩放与推荐流：评论图片/动态画册支持 R2/L2 缩放、左摇杆平移、
    双指缩放/拖动；主页推荐 `fresh_idx` 无限滚动、顶部刷新按钮，刷新失败保留旧列表。
  - rc43 修正左摇杆平移方向：推右/上时画面向左/下移动（滚动式），触摸拖动方向不变。
  - rc44 主页快捷键：X 刷新当前标签页，与右上角刷新按钮共用同一刷新逻辑。
  - rc45 修正物理手柄 X：手柄 X 实际是 `BUTTON_X`，Home/Dynamic 同时接受
    `Key.X`/`Key.ButtonX`；按 X 后焦点落到刷新按钮，Down 回首卡。
  - rc46 全页面按键提示：底栏在“浏览/播放控制 + B/A”同一行按路由显示
    X/LB/RB/L2/R2/START 等提示；动态阅读器/画册有局部覆盖，菜单打开时隐藏页面提示。
  - rc47 播放页 START/MENU 改为打开弹幕/字幕设置（原清晰度菜单）；清晰度仍从
    chips 行进入，提示文案同步。
  - rc48 播放设置「弹幕/字幕」改为标签页，L1/R1 切换；D-pad 左右仍可切换，
    屏蔽词编辑态不响应 L1/R1。
  - rc49 设置 → 播放新增视频默认值：清晰度 / 倍速 / 字幕开关与字号/背景/位置，
    每次打开视频时应用；播放页修改只影响当前视频。弹幕设置与播放页双向同步。
  - rc50 焦点规则：左侧栏切页后焦点留在新栏位；L1/R1 切标签后直接聚焦内容，
    直接点击标签则保留标签焦点；L2/R2 筛选仍停在新 chip。侧栏聚焦时肩键由
    根节点转发给当前页面。
  - rc51 手柄风格：设置 → 播放可选 Xbox / Retro，首次启动可跳过（默认 Xbox）；
    InputRouter 归一化 Retro 的 A/B、X/Y，实体功能固定为 B 确认、A 返回、Y 刷新；
    屏幕提示统一改为实体丝印。231 单测通过。
  - rc52 设置新增独立「手柄」分类，不再塞在「播放」里；焦点环失去焦点时立即
    消失，rail 点击先聚焦目标项，页面首项在 rail 锁定期间不再抢焦点，消除切页
    时指示器先闪到旧项/内容再回来的观感；API 限流改为按请求起点 120ms，VOD
    元数据等待 1.6s→0.6s（本地有进度时直接跳过），弹幕延后 900ms 加载；直播
    playurl 与房间详情并行、主播卡并行，起播实测约 2.0s→0.8s。231 单测通过。
  - rc53 上下双屏亮色主题：`DuoColors` + `LocalDuoColors` 统一色板，侧栏左下角
    快捷切换；设置 → 外观提供日出日落/跟随系统/不自动切换，日出日落按本地时间与
    季节估算。亮色采用纸感灰色板（`bg #E2E3E8` / `surface1 #F3F4F7`），大面积不用
    纯白；上屏封面预览提高背景可见度（封面层深色 34% / 亮色 46%，遮罩
    32%/55%/90% / 36%/52%/90%）。上屏待机/预览/人物/设置/动态走亮色，播放留边与
    视频/弹幕/字幕保持黑色；焦点环亮色改为墨环 + 白分隔。亮色 `DuoLogo` 使用
    纸墨方案（纸白底、墨色屏幕、深粉播放键），图案位置与暗色版 1:1。231 单测通过。
  - rc54 第二版测试版：公开打包 rc51–rc53 的全部改动，231 单测通过；上屏预览
    长标题/长简介改为 2/3 行截断，避免信息卡底部按钮被裁切；Duo 完成亮色首页/
    搜索/个人/设置/动态/上屏场景与暗色回归，release APK 可直接覆盖安装。
  - rc55 第三版测试版：下屏系统返回键（Presentation 捕获 Return/ESC，优先级与
    手柄 B 一致）；直播控制台精简为刷新/暂停两圆钮，清晰度/音量/弹幕行按三列网格
    对齐；直播弹幕独立设置（开关/不透明度/字号/速度/显示区域）与齿轮入口；暂停或
    落后实时 ≥5 秒时上屏显示直播延迟；设置 → 弹幕拆成「视频弹幕 / 直播弹幕」
    两个标签页并双向同步；修复设置分类栏聚焦「弹幕」时抢焦到内容 tab。
  - rc56 功能（未单独发布，并入 rc57）：上下屏交换（个人中心按钮、持久化、视频窗口不可聚焦、
    InputRouter 转发到 Activity ComposeView）；启动器「双屏启动（下屏/上屏控制）」
    静态快捷方式（`display_control` extra，singleTop + onNewIntent，普通启动保持
    上次布局）；从下屏 launcher 启动时自动 re-home 到上屏双屏布局（修复只显示
    下屏、上屏停在桌面的问题）；新增稍后再看列表、播放页稍后再看/分享链接、
    直播历史弹幕；235 单测通过。
  - rc57 第四版测试版：修复播放页简介 tab 的焦点链——
    焦点在点赞/投币/收藏/下载按钮上按 Down 现在会进入「稍后再看 / 分享」行，
    不再被 `FocusRequester.Cancel` 卡住；分享按钮 Up 回到投币；个人页「交换上下屏
    显示」焦点环滚动到列表底部后不再被裁切；稍后再看的长合集/PGC 条目不显示
    聚合时长与无意义的进度条，只保留「共 NP」；235 单测通过。
  - rc58 第五版测试版：PGC 追番/已追番切换、个人中心「追番追剧」番剧/影视两 tab、
    搜索番剧/影视、播放器「合集 N」tab 与切集；弹幕过滤（屏蔽等级 0–10、滚动/
    顶部/底部类型、正则、按作者屏蔽/恢复）与设置页双向同步；下载完成保存弹幕
    XML，本地/断网播放仍有弹幕；首页图片按目标宽度请求 WebP、视频详情 LRU 与
    在途合并；252 单测通过。Duo 自主验收 + 用户复测无 FATAL/ANR，测试下载与
    本地屏蔽设置已还原。
  - rc59 第六版测试版：番剧/影视索引（6 类型、筛选、分页、上屏预览）；音轨选择
    （自动/无损/杜比/192K/132K/64K）与 HDR/4K 清晰度、VIP「大会员」标记、杜比
    设备能力检测与降级；多档值行点击弹窗、字幕轨道列表选择；首页返回恢复 tab/
    卡片/滚动、网格 Down 同列、动态视频返回原卡；直播信息卡重排、粉丝牌行内并
    加空格、评论 5 秒回底；起播 500ms、playurl 20s 缓存、source error 自动重试；
    应用内检查更新（关于页手动/自动检查、侧栏新版本胶囊、国内源/GitHub 双源弹窗、
    SHA-256/包名/versionCode/签名校验）；268 单测通过。
  - rc60 第七版测试版（rc59 修复版）：修复 release 包因 R8 移除更新清单 DTO 字段
    导致的应用内检查更新失败（`-keep class ...data.update.**`）；release 包检查
    更新恢复可用。其余内容与 rc59 相同。
  - rc61 第八版测试版：17 项反馈修复 + 播放器增强 + 搜索小项。
    播放器新增自动连播（默认开）、跳过片头/片尾（默认关）与睡眠定时；
    首页推荐 START「不感兴趣」；搜索新增专栏/直播类型，并迁移到
    `x/web-interface/wbi/search/type`，修复 412、搜索慢和一直加载，L1/R1
    切类型后焦点跟随类型 chip；动态 UP 筛选 Down/Up 焦点、上下屏长图同步缩放
    与 1600w 原图；网格任意列连续 Up 回第一行、刷新回顶首卡、评论展开/图片/
    加载更多焦点、评论排序 chip 间距、搜索结果行焦点环顶部裁切等。
    281 单测通过；Duo 统一复测无阻塞问题。
  - rc63 第九版测试版：视频弹幕升级为 **DanmakuFlameMaster**，自研 Canvas 引擎
    移除；密集场景同屏数量提升，滚动弹幕占满屏幕高度，固定顶/底可与滚动重叠；
    保留「泳道满时」开关；修复选择弹窗/播放设置/直播设置关闭后快速按方向键被
    延迟焦点恢复吞掉、焦点环回闪的问题；288 单测通过。
  - rc64 第十版测试版：新增**消息中心**（个人页「消息」入口，回复/@/赞三类、
    未读胶囊、确认键打开视频）与**新番时间表**（番剧/影视页头入口，定位今天并
    聚焦之后首个更新，返回回到刚打开的剧集）；个人页二级页返回焦点直接回到
    入口行，不再先闪「观看历史」；直播关注头像退出焦点回原头像；视频弹幕新增
    「有/无描边」并修复首次描边不生效；评论多图缩略图间距/宽度；播放页「合集」
    改为带封面/播放数/时长卡片并保留 1、2、3 序号。308 单测通过；Duo 复测无
    明显 bug。
  - rc65 第十一版测试版：新增**单屏模式**，视频/PGC/直播可选择只在上屏或
    只在下屏运行，另一块屏留给桌面/游戏；播放页为「分栏视频 + 评论/分P/推荐」，
    全屏 HUD、右侧滑出菜单与触摸手势（单击 HUD、双击暂停、左右滑动进度、
    竖滑亮度/音量、长按倍速），直播同步单击/双击/亮度/音量并提供暂停键右侧
    小刷新键；分栏↔全屏弹幕字号自动切换，无需手动关开；单屏直播显示
    「正在加载直播…/直播缓冲中…」；个人页新增「交换上下屏 / 单屏模式 /
    单屏屏幕」同行按钮，启动器新增两个单屏快捷方式；下屏单屏用前台服务保活、
    Activity 主动让出上屏。314 单测通过；Duo 复测通过。
  - rc66：手柄 L2/R2 按住持续快退/快进（设置默认开），最终实现为暂停 +
    关键帧扫描；R3 保持 2x→3x→4x、L3 慢放 0.75x→0.5x，按对侧取消；
    播放器/上屏显示「快退中/快进中/快进 Nx」；DFM 弹幕随 2x–4x 倍速同步，
    分栏↔全屏滚动弹幕不再中途消失；移除 L2/R2 评论排序快捷键。
  - rc67 第十二版测试版：新增**私信只读**（会话列表、只读消息流、向前翻页）、
    **播放器截图**（双屏相机按钮 / 单屏全屏 HUD / 单屏菜单，保存到
    `Pictures/Bili-Duo`）与**PGC 大会员引导**（只跳官方页面）；修复视频开头
    弹幕消失（固定 DFM 视口 + 禁用位置自动同步）和不透明度 70%/100% 闪烁
    （禁用 drawing cache）；修复设置左侧「播放」分类按确认/右方向无法进入
    右侧选项；L2/R2 扫描改为暂停 + 关键帧 seek（`NEXT_SYNC`/`PREVIOUS_SYNC`），
    进度条只在画面换帧后前进。327 单测通过；Duo 复测无明显 bug。
  - rc70 第十三版测试版：合并 rc68/rc69/rc70 三批改动。弹幕按视频时间轴显示，
    打开/刷新/seek/快进快退后不再从右侧重新入场；暂停、开关弹幕、卡顿、续播、
    进 UP 主页返回后继续滚动；暂停时开关弹幕保持冻结。L2/R2 按住快退/快进
    增加 45s 回退缓冲、扫描期间不闪 loading、步长 4/8/15s 加速，上屏显示当前
    时间和总时长。自动连播结束前 12s 预取下一分P/剧集的 playurl 和弹幕。
    设置→网络新增弱网自动降清晰度（默认关）：30s 内两次重缓冲降一档并提示，
    手动换清晰度后重新计。单屏全屏进度条拖动显示 160×90 目标帧和时间；分栏
    与双屏不显示。播放器增加音频焦点、DASH 备份 CDN 轮换、下载 Range/最终
    大小校验与多段 durl 明确失败、直播重连指数退避 + host 轮换。356 单测
    通过；rc70 release 可覆盖安装 rc67（同 release key）。
  - rc74 第十六版测试版：支持单独交换 A/B 功能和提示，增加手柄按键测试。
    SELECT 接管原 START 菜单，START 控制视频、直播播放与暂停。首页手柄连续返回两次退出。
    UP 主资料卡滚动收起，列表记忆位置，翻页失败原地重试，缩略图显示本版起记录的本地观看进度。
    亮色模式以灰白层次区分侧栏、卡片和焦点，保留品牌粉色。381 单测通过。
  - rc73 第十五版测试版（交互/动效/手柄大改）：统一全站焦点与选中规则（显式主焦点、
    标签/筛选/弹窗/返回/删除/加载空错态最终落点、触摸聚焦、同步焦点恢复）；全站动效
    （按压/选中过渡、标签内容 160ms 淡入 + 8dp、滑动下划线/胶囊、删除行 160ms 折叠、
    列表位移、浮层淡出、进度条 250ms、骨架扫光、上屏场景淡入、reduce-motion）；手柄
    提示固定实体印字，新增 DS 模式与三档 Xbox/Retro/DS，按设备跳过 Retro 交换，Sony
    模拟扳机轴转 L2/R2；标签与二级筛选重做（直播分区/子分区、动态 UP 主、首页排行、
    下载、消息、搜索类型/排序、PGC 索引、UP 空间、追番追剧、播放页 START 与评论
    热门/最新）；修复滑动指示器偏移；373 单测通过；rc73 release 可覆盖安装 rc72
    （同 release key）。
  - rc72 第十四版测试版（修复版）：修复 90/120Hz 高刷屏弹幕时钟跑快导致的
    整批重弹、左侧闪回和与画面错位；暂停/继续、拖动进度、L2/R2 快退快进、
    1.25x/1.5x 后继续保持同步；慢帧/掉帧不再重复计时。合并 rc71 的海外播放
    改进：普通视频 DASH 使用 SegmentBase 内存 MPD + 精确 Range，避开海外 CDN
    对无 Range 请求的 403/567；直播增加多格式/多 CDN 候选，首帧前快速失败
    切换。主评论与楼中楼长回复按实际排版显示「展开全文/收起」；Android 7.x
    密码登录与下屏启动不再崩溃；设置→播放第一行按上回页头返回键。371 单测
    通过；rc72 release 可覆盖安装 rc70（同 release key）。
  - 登录、个人中心、历史/收藏/关注只读浏览；弹幕发送→撤回闭环。

### 未实现（代码层面）

- **动态转发 / 发布**：点赞已实现；转发和图文/纯文本发布仍只读（需要创作者向
  payload、图片上传与更完整的发布 UI，暂不纳入本 RC）。
- **PGC 大会员 / 付费集**：选集已显示 badge、试看与大会员提示；清晰度/音轨
  锁定项可跳转官方大会员页面，但没有内嵌购买或代充。
- **单屏手柄映射**：rc65 的单屏模式以触摸为主，未把 D-pad/ABXY 映射到
  分栏 HUD；外接手柄仍可在单屏浏览页使用，播放页请用手指操作。
- **无第二屏的单屏 UI**：rc65 的单屏模式面向 Duo 这类双屏设备（上屏或下屏
  任选一块运行），并保留旧 `PlayerScreen` 作为无第二屏时的兜底；单屏专用
  控制台优先走新 UI。

### 待验证（已实现，缺真机/账号验证）

- **短信 / 密码 / 极验登录**：代码已接，目前只实际验证过扫码登录。
- **系统返回键边界**：overlay 或输入法打开时 Return 的优先级仍需逐项复测。
- **上屏直播弹幕**：是否严格按独立的「直播弹幕」设置渲染（真实直播间亮度/密度）。
- **完整真机回归**：真实手柄长按 repeat、断连/热插拔、锁屏/休眠唤醒、
  120Hz/HDR、弱网/断网矩阵尚未系统覆盖。
- **UP 主空间 / 搜索肩键**：代码已接同一套 `duoTabCycling`，尚未单独做真机点验。

### 已知限制

- 本项目是非官方客户端，B 站 API 可能随时变更；接口失效时部分页面会不可用。
- 目标设备为上下双屏掌机，UI 按 **640×480dp 下屏 + 1920×1080 上屏** 设计，
  普通单屏手机不是验收目标。
- 直播清晰度/线路由服务端返回决定；VIP/付费内容受账号权限限制。
- 动态发布、完整二级分区树等长尾功能未实现。
- 上下屏交换后，少数二级页（搜索/登录/下载等）的空态说明仍写死「上屏/下屏」，
  后续统一为随布局切换的文案。

---

## 键位

### 浏览页（`BROWSE`）

以下为默认**实体丝印**，可在设置 → 手柄中分别交换 A/B 功能和提示；Xbox/Retro 固件差异由设置里的「手柄风格」归一化。

| 输入 | 行为 |
| --- | --- |
| D-pad | 移动焦点 / 列表滚动 |
| B | 确认、播放、打开 |
| A | 关闭页内确认层 → 返回上一页 |
| Y | 页面上下文操作（首页刷新、动态点赞/复制） |
| X | 不绑定 |
| L1 / R1 | 切一级 tab（首页、动态、UP 主空间）；搜索页切视频/用户 |
| L2 / R2 | 切二级筛选（直播分区、动态 UP 主、搜索排序） |
| SELECT | 页面菜单（首页推荐为“不感兴趣”），退出手柄测试 |
| 首页根层返回 | 手柄返回键在 2 秒内连按两次退出，Android 返回直接退出，Home 回桌面 |

### 视频 / 直播控制台（`PLAYER`）

| 输入 | 行为 |
| --- | --- |
| D-pad | 移动焦点；视频进度条聚焦时左右 seek 10s |
| B | 激活焦点：播放/暂停、±10s、清晰度、倍速、弹幕、字幕、音量、tab、评论操作 |
| A | 关 overlay → 右栏回播放键 → 左栏根退出 |
| Y | 弹幕开/关（直播不绑定） |
| X | 不绑定 |
| START | 视频 / 直播播放或暂停 |
| SELECT / MENU | 打开弹幕/字幕播放设置（清晰度用 chips） |
| LB / RB | 切换右栏 tab（评论/推荐/简介/分P；直播评论/信息） |
| 触摸 | 一次点击直接操作 |

### Overlay

D-pad 选择，B 确认，A 关闭并回到触发控件；X 不绑定，不允许越过 overlay 切模式。

---

## 架构

```
MainActivity（上屏 Activity）
├── PlayerView(useController = false)     // 只渲染视频
├── TopScreenHost                         // 只读待机/预览/人物/设置场景
├── PlayerController                      // 唯一 ExoPlayer
├── DuoSessionViewModel                   // 模式、overlay、B 拦截器
└── InputRouter                           // 手柄事件 → 下屏焦点树
        │
        ▼
SecondScreenPresentation（下屏）
└── ComposeView → DuoApp
    ├── NavHost / 页面
    ├── DuoFocus（焦点环、duoClickable、duoTabCycling）
    └── Overlay / ModeBar
```

- 上屏 Activity 与下屏 `Presentation` 共享同一个 Activity-scoped ViewModel 和
  `PlayerController`；播放器状态只有一份。
- 下屏 `Presentation` 自己提供 Lifecycle / ViewModelStore / SavedStateRegistry。
- 输入只有一棵焦点树：`InputRouter` 把 A 翻译为 `DPAD_CENTER`，B 走
  `requestBack()`，其余键转发给下屏 `decorView`。
- B 的优先级：页面级 `setBackInterceptor` → 播放器右栏 `setFocusBackInterceptor`
  → `NavHost.popBackStack()`。

详细设计见 [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) 和
[`docs/ui/INPUT_AND_FOCUS.md`](docs/ui/INPUT_AND_FOCUS.md)。

---

## 构建

### 环境

- JDK 17
- Android SDK（compileSdk / targetSdk 34，minSdk 24）
- Gradle Wrapper 8.7（随仓库提供）
- AGP 8.4.0、Kotlin 1.9.23、Compose BOM 2024.04.01、Media3 1.4.1

### 命令

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
export ANDROID_SDK_ROOT="$ANDROID_HOME"

./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

Windows 下项目路径含非 ASCII 字符时，`gradle.properties` 已设置
`android.overridePathCheck=true`，不要删除。

### 签名

Release 签名从仓库外的 `keystore.properties` 读取（模板见
[`keystore.properties.example`](keystore.properties.example)）：

```properties
storeFile=keystore/bili-duo-release.jks
storePassword=CHANGE_ME
keyAlias=biliduo
keyPassword=CHANGE_ME
```

**真实 keystore、口令和 `keystore.properties` 永远不会提交到仓库。** 丢失 keystore
后无法覆盖升级已安装的 release 包，请自行备份。

### 测试产物

`dist/` 只保留构建说明；APK 通过 GitHub Releases 或本地构建分发，不进入 Git 历史。
当前 rc60 的哈希与说明见 [`dist/README.md`](dist/README.md)。

---

## 项目结构

```
app/src/main/java/cn/xfangfang/biliduo/
├── MainActivity.kt              // 上屏宿主 + 共享 VM/Controller
├── duo/                         // Presentation 壳层、输入会话、事件桥
├── data/                        // API、模型、仓库
├── ui/
│   ├── navigation/              // Screen / Routes / NavHost
│   ├── duo/                     // 焦点环、duoClickable、肩键循环
│   ├── home/                    // 直播/推荐/热门/排行/番剧/影视
│   ├── search/                  // 搜索、建议、历史、热门、排序
│   ├── player/                  // 控制台、PlayerController、弹幕、字幕
│   ├── live/                    // 直播控制台、HLS、实时弹幕/SC
│   ├── dynamic/                 // 动态流、详情、画册、文字阅读
│   ├── watchlater/              // 稍后再看列表、进度/移除/上屏预览
│   ├── top/                     // 上屏只读场景 + 弹幕/字幕层
│   ├── channel/                 // UP 主空间
│   ├── profile/ login/          // 个人中心、扫码/短信/密码登录
│   └── history/ favorites/ following/ downloads/ settings/
└── ...

docs/
├── ARCHITECTURE.md              // 双屏架构与数据流
├── bili-duo-research.md         // 技术选型与参考项目
├── ui/                          // 设计系统、页面规格、输入规范、上屏规范
├── research/                    // UI/交互调研
└── images/                      // README 截图（匿名公开数据）
```

---

## 设计与开发文档

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — 双屏架构、PlayerController、InputRouter
- [docs/ui/INPUT_AND_FOCUS.md](docs/ui/INPUT_AND_FOCUS.md) — 单焦点键位、B 层级、焦点环
- [docs/ui/DESIGN_SYSTEM.md](docs/ui/DESIGN_SYSTEM.md) — 色彩、字体、间距、组件、动效
- [docs/ui/SCREEN_SPEC.md](docs/ui/SCREEN_SPEC.md) — 下屏页面线框与尺寸
- [docs/ui/TOP_SCREEN.md](docs/ui/TOP_SCREEN.md) — 上屏视频/只读场景规范
- [docs/bili-duo-research.md](docs/bili-duo-research.md) — 选型、竞品与双屏限制
- [docs/research/2026-11-03-ui-research.md](docs/research/2026-11-03-ui-research.md) — UI 调研
- [docs/ui/mockups/](docs/ui/mockups/) — 1280×960 视觉原型
- [docs/ui/prototype/](docs/ui/prototype/) — 早期可点击交互原型（键盘模拟手柄）

> `mockups/` 和 `prototype/` 保留了早期的 Y 模式切换设计；该设计已废弃，
> 当前键位以 [`docs/ui/INPUT_AND_FOCUS.md`](docs/ui/INPUT_AND_FOCUS.md) 为准。
> 设计稿与实现可能有细微差异，以本文「当前状态」和实际代码为准。

---

## 参考项目与致谢

本项目从 [bilibili-pure-apk](https://github.com/yearzen1/bilibili-pure-apk)（MIT）
起步，保留其 B 站 API、登录、DASH 播放、评论、历史、收藏、字幕和下载能力。

**代码贡献**

- [@hwang207](https://github.com/hwang207)：PR #4 — 普通视频 DASH
  `SegmentBase` + `DashMediaSource`、直播多格式/多 CDN 候选与首帧前快速切换
  （随 rc72 发布）。


双屏 / 焦点设计参考了以下项目（仅作研究与交互参考，未包含其代码）：

- [wiliwili](https://github.com/xfangfang/wiliwili) — C++/borealis 的主机风格播放器
- [bilimiao2](https://github.com/10miaomiao/bilimiao2) — 功能完整的第三方 B 站客户端
- [BBLL](https://github.com/xiaye13579/BBLL) — TV/遥控器优先的交互
- [xVideoPlayer](https://github.com/MaiconErick/xVideoPlayer) — 上屏视频 + 下屏 Presentation
- [EmuLnk](https://github.com/EmuLnk/emulnk) — 双屏掌机的 companion dashboard
- [Wayfinder](https://github.com/Thor-Wayfinder/thor-wayfinder) — Android 双屏焦点限制

技术栈：Jetpack Compose、Media3/ExoPlayer、Retrofit + OkHttp、Coil、ZXing、
telephoto-zoomable、Gson、DanmakuFlameMaster 0.9.25（Apache-2.0）；直播实时弹幕
使用 WebSocket + zlib。

> 参考项目各自的许可证独立于本项目。`bilimiao2`、`wiliwili` 为 GPL-3.0，
> 本项目**未复制其代码**；如未来移植，需要重新评估整体许可证策略。

---

## 隐私与声明

- 本项目是**非官方**第三方客户端，与哔哩哔哩无关联。
- 登录 Cookie、`SESSDATA`、`refreshToken` 只保存在本机；仓库、日志和截图不包含
  任何账号凭证。调试日志不打印 Cookie、手机号、验证码或响应 body。
- 仓库不包含 release keystore、`keystore.properties`、本地 SDK 路径、设备序列号
  或真实账号数据。
- 使用第三方客户端存在账号风险；请自行评估并遵守 B 站用户协议。因使用本项目
  产生的任何后果由使用者自行承担。

## License

MIT。基座版权归 `yearzen1` 所有，详见 [LICENSE](LICENSE) 与 [NOTICE](NOTICE)。

视频弹幕使用 [DanmakuFlameMaster](https://github.com/bilibili/DanmakuFlameMaster)
v0.9.25，Apache-2.0，许可证与 NOTICE 见 [`danmaku/`](danmaku/)。
