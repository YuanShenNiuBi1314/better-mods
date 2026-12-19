# Better 系列模组

面向 Minecraft NeoForge 的三个增强模组，版本 **1.0.0**：

- **BetterInventory（更好背包）**：按组别自动整理、批量转移物品到命名容器。
- **BetterPath（更好寻路）**：在方块表面显示原版寻路惩罚值，并绘制红色理想路线。
- **BetterChain（更好连锁）**：区域连锁挖矿、一键耕地、暗处自动插火把。

本仓库同时包含两个游戏版本的源码与构建产物：

| Minecraft | NeoForge | 产物目录 | 运行要求 |
| --- | --- | --- | --- |
| 26.3 | 26.3.0.119 | `dist/` | 本机以 Java 25 验证 |
| 1.21.1 | 21.1.268 | `dist/1.21.1/` | **必须使用 Java 21**（Java 25 会导致白屏） |

发布包见 [GitHub Releases](https://github.com/YuanShenNiuBi1314/better-mods/releases)。完整说明见 [操作与命令说明](操作与命令说明.md)，源码边界与构建方式见 [API 边界说明](API边界说明.md)。

![BetterPath 1.21.1 实测](docs/screenshots/betterpath-1.21.1.png)
![BetterInventory 1.21.1 实测](docs/screenshots/betterinventory-1.21.1.png)

## 安装

1. 选择与你游戏版本对应的四个 jar：`bettercore.jar`、`betterinventory.jar`、`betterpath.jar`、`betterchain.jar`。
2. 把四个 jar 一起放进该版本的 `mods` 目录。**四个 jar 必须一起使用、一起升级**；`betterinventory`、`betterpath`、`betterchain` 只是入口，全部实现都在 `bettercore.jar` 中。
3. 使用匹配的 Java：1.21.1 **必须**用 Java 21；26.3 按 NeoForge 26.3 的环境要求启动（本机验证使用 Java 25）。
4. 如果同一个游戏目录下同时有 26.3 和 1.21.1，请为 1.21.1 开启版本隔离（或使用独立游戏目录），不要把两套 jar 混放。HMCL 中可在该版本的“版本设置”里指定 Java 21 并启用版本隔离；本机对应的每版本设置文件是 `versions/1.21.1-NeoForge/hmclversion.cfg`。

> 1.21.1 用 Java 25 启动时，LWJGL 3.3.3 会报 `Unsupported JNI version` 并停在白屏。这不是模组功能错误，换回 Java 21 即可。

## 功能与命令

### BetterInventory（更好背包）

- `/betterinventory`：打开“更好背包 · 组别配置”界面，可新建/删除组别、增删物品或方块、翻页浏览。
- `/betterinventory transfer`：立即按当前绑定执行一次批量转移；也可在背包界面按住 **Ctrl+Shift 左键点击**任意格触发。
- 内置 8 个组别：矿石、工具及盔甲、附魔书、农产品、装饰品、红石、药水、建筑方块；组别配置保存于 `config/bettercore/groups.json`。
- 载体绑定：潜影盒/精妙背包用铁砧改成与组别同名的名字；箱子/木桶/铜箱/末影箱在附近放一块普通告示牌，第一行写组别名。悬挂告示牌不支持。
- “工具及盔甲”组会保留最好的一套工具/装备，并保留当前选中的快捷栏格。潜影盒/背包本体不会被塞进别的容器。
- 配置文件：`.minecraft/config/betterinventory/config.json`（扫描半径、是否处理快捷栏、热键候选等）。

### BetterPath（更好寻路）

~~~text
/betterpath                      切换显示开关
/betterpath on | off             打开/关闭显示
/betterpath profile              切换生物视角
/betterpath profiles             列出所有可用生物视角
/betterpath route                切换红色理想路线
/betterpath zeros                切换 0 值方块是否显示
/betterpath radius <3-24>        设置扫描半径（默认 8）
~~~

- 数字来自原版 `PathType` / `Mob.getPathfindingMalus`，表示该方块对当前生物视角的寻路惩罚值。视角包括村民、苦力怕、僵尸、骷髅、铁傀儡、牛。
- 数字贴在方块顶面；0 值默认隐藏。扫描每 20 tick 自动刷新，范围为半径 radius、垂直 ±2。
- 打开路线后，把准星看向一个可站立方块，系统用 A* 规划红色路线到玩家脚下；被阻挡或超出扫描范围时会在聊天栏提示。
- 配置文件：`.minecraft/config/betterpath/config.json`；热键候选在启动时自动探测，具体占用以聊天栏提示为准，候选被占用时请直接用命令。

### BetterChain（更好连锁）

~~~text
/betterchain                      查看状态
/betterchain status               查看状态
/betterchain mine [on|off]        切换/设置连锁挖矿
/betterchain size <1-9>           设置连锁立方体边长（偶数自动减 1）
/betterchain farm [on|off]        切换/设置一键耕地
/betterchain farmradius <0-8>     设置一键耕地半径
/betterchain torch [on|off]       切换/设置自动火把
/betterchain help                 帮助
~~~

- **连锁挖矿**：主手拿镐挖石头家族方块时触发；向玩家朝向的轴前后延伸，形成 size×size×size 区域。只清除石头家族（石头、深板岩、凝灰岩、花岗岩、闪长岩、安山岩、方解石、玄武岩、黑石、下界岩、末地石等），**保留矿石**。生存模式下先统计 26 点之类的总耐久需求，剩余耐久不足会取消本次连锁并说明“剩余 X，需要 Y，本次未生效”；足够时每块扣 1 点耐久。
- **一键耕地**：主手拿锄右键草方块/泥土/缠根泥土，把同一高度、半径内的可耕地变为耕地，默认半径 2（5×5）。耐久不足同样整次取消。
- **自动火把**：在光照和原始亮度都为 0、脚下可站立的暗处自动放置一支背包中的火把；没有火把时提示“光照为 0，但背包里没有火把”，10 秒内不重复。
- 默认：连锁挖矿关、一键耕地开（半径 2）、自动火把关、连锁边长 3。
- 配置文件：`.minecraft/config/betterchain/config.json`。

## 实测结果

两个版本均已在隔离测试实例中进世界验证（未改动正式存档）：

- **BetterChain**：3×3×3 区域中 26 个石头族 + 1 个铁矿，挖掘后只剩铁矿，钻石镐扣 26 点耐久；5×5 一键耕地生成 25 格耕地，铁锄扣 25 点；剩余耐久不足时整次拒绝；无光房间自动放置火把，清空背包后提示无火把。
- **BetterPath**：自动扫描生效，0/8 数字贴面显示；26.3 生成 7 节点红色路线，1.21.1 生成 3 节点红色路线。
- **BetterInventory**：`/betterinventory` 打开组别界面；`/betterinventory transfer` 把 5 个铁矿移入改名为“矿石”的潜影盒，木棍保留。

尚未验证的部分：Ctrl+Shift+左键的物理鼠标点击、热键的真实按键按下、告示牌/箱子绑定，以及通过 HMCL 图形界面点击启动 1.21.1（本机 1.21.1 使用独立启动器脚本 + 相同版本/Java 配置验证）。详见 [操作与命令说明](操作与命令说明.md) 的实测记录。

### 更多截图

| BetterPath 26.3 | BetterInventory 26.3 |
| --- | --- |
| ![BetterPath 26.3](docs/screenshots/betterpath-26.3.png) | ![BetterInventory 26.3](docs/screenshots/betterinventory-26.3.png) |
| BetterPath 1.21.1 | BetterInventory 1.21.1 |
| ![BetterPath 1.21.1](docs/screenshots/betterpath-1.21.1.png) | ![BetterInventory 1.21.1](docs/screenshots/betterinventory-1.21.1.png) |

## 源码布局

~~~text
bettercore/             核心：全部实现、入口装配、网络、存储、配置
  src/main/             26.3 源码
  src-1.21.1/           1.21.1 覆盖源码
betterinventory/        更好背包 @Mod 入口
betterpath/             更好寻路 @Mod 入口
betterchain/            更好连锁 @Mod 入口
dist/                   26.3 正式 jar
dist/1.21.1/            1.21.1 正式 jar
docs/screenshots/       实测截图
操作与命令说明.md        完整操作、玩法规则与测试记录
API边界说明.md          架构边界、验证结论与构建命令
~~~

设计上 **BetterCore 是唯一的版本桥接**：功能模组 jar 只保留一个 `@Mod` 入口，调用 core 的 bootstrap；实现类统一放在 `net.better.core.modules.*`，避免 26.3 的 JPMS 同名包冲突。1.21.1 通过核心的 `src-1.21.1` 覆盖源码和各自的 `src-1.21.1` 资源构建。

构建需要对应版本的已映射 Minecraft/NeoForge 依赖；命令见 [API 边界说明](API边界说明.md)。本仓库不包含本机 JDK、NeoForge 依赖缓存和测试模组。

## 说明

- 仓库文档中的 `bettermods/`、`F:/新建文件夹/` 等是开发机上的目录写法，本仓库根目录即原 `bettermods`；正式安装时请按你的实际游戏目录调整。
- 许可证：All Rights Reserved（见 [LICENSE](LICENSE)）。
