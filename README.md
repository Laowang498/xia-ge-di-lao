# 虾哥地牢（Xiage Pixel Dungeon）

**《虾哥地牢》** 是一款基于开源传统 Roguelike 游戏 [Shattered Pixel Dungeon（破碎像素地牢）](https://shatteredpixel.com/shatteredpd/) 源码二次开发的**民间深度改版（Mod）**，非官方版本。

本作在完整保留原版回合制、随机地牢、饥饿鉴定与“死亡重开”核心手感的基础上，对职业、天赋、词条、章节、首领及局外玩法进行了全方位扩充与重塑。

---

## 🌐 百科与下载

- **虾哥地牢官方百科与图鉴**：[https://xiagedilao.top](https://xiagedilao.top)  
  涵盖职业、传奇天赋、武器/防具/宝石、词条、BOSS、地牢之奕、家园系统等完整资料与数值查询。
- **最新版本下载（桌面 JAR / Android APK / 美术包 / 音乐包 / 海报包）**：[GitHub Releases](https://github.com/Laowang498/xia-ge-di-lao/releases)  
  由于打包产物及资源包体积较大（超过 Git 单文件 100 MB 限制），本仓库主分支仅维护核心源码与构建配置，所有发行安装包与扩展资源包均统一发布于 Releases 页面（附 SHA-256 校验文件）。

---

## ✨ 主要改版特色

- **全新职业与专精体系**  
  在原版职业基础上新增**元素精灵、大力士、亡灵术士、狂热信徒**等完整职业及专属专精，配备独立立绘、专属护甲/神器、技能与遗骸掉落。
- **传奇天赋与词条挑战**  
  新增**百余条传奇天赋**（开局第 2 / 7 / 16 层三选一，覆盖经济、生存、输出、召唤与职业专属方向），并加入**词条挑战模式**（包含 68 种装备词条、24 种怪物词条与 15 种 BOSS 词条）。
- **变怪物挑战**  
  直接化身地牢怪物通关，拥有独立形态池、怪物天赋树、技能书主动技及 8 / 15 级变形节点。
- **全新主题章节与首领**  
  新增**雪原**、**破败城市**、**死亡洞窟**、**双生世界（繁花 / 战火）**、五阶段**地狱十八层**等主题关卡，以及**克苏鲁终章**、**普奇 / 天堂制造**、**胡银**、**龙泉驿巨龙**等全新首领与事件房间。
- **多元扩展玩法**
  - **地牢之奕**：独立 50 波自走棋模式（含 5 个阶段、羁绊、装备融合、稀有棋子与图鉴）。
  - **家园系统**：局外经营、生产建筑离线产出、防御塔与兵营驻军、大学科技树、家园药水房与异步 PVP 攻防掠夺。
  - **局外营地与花园**：存金币、购初始物资、解锁掉落池武器、种植花园与委托任务。
  - **其他模式与系统**：宝可梦模式 / 宠物养成进化、观察者防守、玩家 PVP、装备回收台与宝石镶嵌/升级/拆解系统。

---

## 🛠️ 本地编译说明

仓库支持 **Desktop（JVM）** 与 **Android** 双端构建，需要 JDK 与 Android SDK（Android 构建）。

```bash
# 编译核心模块
./gradlew :core:compileJava

# 打包桌面端 JAR（产物位于 desktop/build/libs/）
./gradlew :desktop:release

# 打包 Android 调试 APK（产物位于 android/build/outputs/apk/standard/debug/）
./gradlew :android:assembleStandardDebug
```

Windows PowerShell 下请将 `./gradlew` 替换为 `.\gradlew.bat`。

---

## 📂 仓库结构说明

为保持仓库整洁，主分支仅包含可构建的核心模块与必要配置：

- `core/`：游戏核心逻辑、资源与本地化文本
- `android/`、`desktop/`、`ios/`：各平台启动与打包模块
- `services/`、`SPD-classes/`：底层引擎与服务模块
- `gradle/`、`build.gradle`、`settings.gradle`、`gradlew*`：Gradle 构建配置
- `docs/raid-server/index.js`：家园联机服务端源码
- `artpack/`：高级美术包资源

---

## 🙏 开源致谢与许可

- 本项目基于 [Pixel Dungeon](https://github.com/00-Evan/pixel-dungeon-gradle)（Watabou）与 [Shattered Pixel Dungeon](https://github.com/00-Evan/shattered-pixel-dungeon)（00-Evan）开源代码二次开发。
- 本项目遵循 **GNU General Public License v3.0（GPL-3.0）** 开源协议，详见 [LICENSE.txt](LICENSE.txt)。
