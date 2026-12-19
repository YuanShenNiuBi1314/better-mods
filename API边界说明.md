# Better 系列 API 边界说明（26.3 + 1.21.1，第二轮重构完成）

日期：2026-12-19

## 结论

第二轮重构完成后，"换版本只改核心"已经达成结构上的目标：

- **功能模组 jar 里只剩一个 `@Mod` 入口类**，每个类 10 行左右，只做一件事：
  调用 BetterCore 的 bootstrap 把功能接入（例如 `PathBootstrap.init(modBus, container)`）。
- 功能模组不引用任何 Minecraft / NeoForge API（连事件、GUI、命令、按键、配置路径都不引用）。
- 所有版本相关实现都在 `bettercore.jar` 内。1.21.1 的移植只改了 BetterCore 的覆盖源码与各模块的资源 toml；三个功能入口的 @Mod 类仍只调用 bootstrap。
- 1.21.1 已按此结构完成：bettercore/src-1.21.1 有 16 个覆盖类，三个功能入口各有 1 个覆盖类和 toml；正式产物在 dist/1.21.1/。

## 新的源码布局（均编译进 bettercore.jar）

| 包 | 内容 |
|---|---|
| `net.better.core` | `BetterCore` 模组入口、配置/组别存储加载、网络注册 |
| `net.better.core.bootstrap` | `InventoryBootstrap` / `PathBootstrap` / `ChainBootstrap`：由功能模组入口调用的注册与命令装配 |
| `net.better.core.modules.inventory` | `GroupScreen`、`ClickHandler`、`Hotkeys` |
| `net.better.core.modules.path` | `PathConfig`、`PathKeys`、`PathMob`、`PathOverlay`、`PathScan` |
| `net.better.core.modules.chain` | `ChainConfig`、`ChainMiner`、`ChainFarmer`、`AutoTorch` |
| `net.better.core.api` 等 | 组别/容器/分类/聊天/按键等稳定 API（原有） |

功能模组源码只剩：

- `betterinventory/src/main/java/net/better/inventory/BetterInventory.java`（@Mod，CLIENT，调用 `InventoryBootstrap.init`）
- `betterpath/src/main/java/net/better/path/BetterPath.java`（@Mod，CLIENT，调用 `PathBootstrap.init`）
- `betterchain/src/main/java/net/better/chain/BetterChain.java`（@Mod，BOTH，调用 `ChainBootstrap.init`）

## 为什么包名放在核心命名空间下

NeoForge 26.3 以 JPMS 模块方式加载模组。最初把实现类保留在
`net.better.path.client` / `net.better.inventory.client` / `net.better.chain` 并放进
bettercore.jar 时，启动时报：

`java.lang.module.ResolutionException: Modules bettercore and betterchain export package net.better.chain to module landirect`

即核心与功能模组导出同名包导致冲突。因此实现类统一迁到
`net.better.core.modules.*`；功能模组只保留各自入口类所在包，不再与核心重名。

## 已做的验证

- 重新编译：bettercore 源码（26 个主题包 + bootstrap + modules + api）全部通过；
  三个功能模组各只有一个入口类，全部通过。1.21.1 另行使用 src-1.21.1 覆盖源码编译通过（javac --release 21）。
- 产物：`dist/bettercore.jar` 97825 B，`dist/betterinventory.jar` 2007 B，
  `dist/betterpath.jar` 1731 B，`dist/betterchain.jar` 1691 B（后三者仅含
  `META-INF` 与入口 class）。已安装到 `F:\\新建文件夹\\.minecraft\\mods\\` 与隔离实例。
- 1.21.1 产物：`dist/1.21.1/bettercore.jar` 97879 B、`betterinventory.jar` 1738 B、`betterpath.jar` 1634 B、`betterchain.jar` 1633 B（后三者仅含 `META-INF` 与入口 class）。已安装到 `F:/新建文件夹/.minecraft/versions/1.21.1-NeoForge/mods/`。
- 隔离实例启动：日志出现
  `ChainBootstrap / InventoryBootstrap / PathBootstrap ... ready`、
  `BetterCore 1.0.0 ready: 8 groups loaded`，进入主菜单（Sound engine started），
  无崩溃、无模块冲突；随后关闭测试实例。
- 1.21.1 隔离实例（Verify1211，DataVersion 3955）启动：Java 21.0.13.1 + NeoForge 21.1.268，四模组 ready，进入世界；BetterChain/BetterPath/BetterInventory 均已实机验证（见操作文档）。

## 仍然存在的边界

- BetterCore 现在同时包含服务端与客户端模块的实现类；客户端类只会在客户端模组调用
  bootstrap 时加载，独立服务端不会加载它们（功能模组均为 CLIENT 或 BOTH）。
- 1.21.1 已支持，但运行必须用 Java 21：Java 25 + LWJGL 3.3.3 会白屏（glfwSwapBuffers 卡住，无异常日志）。
- 1.21.1 编译需要 1.21.1 的已映射 client jar（`client-1.21.1-20240808.144430-srg.jar`）和 NeoForge 21.1.268 依赖；本机 classpath 列表在 `_nf211/cp1211.txt`，不随发布包提供。
- 玩法已进世界验证（26.3 与 1.21.1）：BetterChain 的连锁挖矿、一键耕地、自动火把（含耐久不足拒绝、矿石保留、无火把提示）；BetterPath 自动扫描、0/8 数字贴方块顶面、红色理想路线（26.3 为 7 节点，1.21.1 为 3 节点）；BetterInventory 组别界面与 /betterinventory transfer（改名为“矿石”的潜影盒收回 5 个铁矿，木棍保留）。详见 `bettermods/操作与命令说明.md`。
- 未做物理鼠标/键盘输入验证：Ctrl+Shift+左键、配置热键的实际按下目前由命令和代码路径验证；告示牌/箱子绑定未单独实测。

## 构建

在 `bettermods` 下：

```
CP0="$(bash tools/cp.sh 2>/dev/null | tail -1)"
javac --release 21 -nowarn -d out/bettercore -cp "$CP0" $(find bettercore/src/main/java -name '*.java')
javac --release 21 -nowarn -d out/betterinventory -cp "$CP0;out/bettercore" betterinventory/src/main/java/net/better/inventory/BetterInventory.java
javac --release 21 -nowarn -d out/betterpath -cp "$CP0;out/bettercore" betterpath/src/main/java/net/better/path/BetterPath.java
javac --release 21 -nowarn -d out/betterchain -cp "$CP0;out/bettercore" betterchain/src/main/java/net/better/chain/BetterChain.java
for m in bettercore betterinventory betterpath betterchain; do mkdir -p out/$m/META-INF; cp $m/src/main/resources/META-INF/neoforge.mods.toml out/$m/META-INF/; jar --create --file dist/$m.jar -C out/$m .; done
```

### 1.21.1 构建

1.21.1 的源码由基础源码树加上 `src-1.21.1` 覆盖文件组成；完整核心编译列表在 `_nf211/sources.txt`（已把被覆盖的基础文件替换成 src-1.21.1 文件）。classpath 需要 1.21.1 已映射 client jar 与 NeoForge 21.1.268 依赖，本机列表在 `_nf211/cp1211.txt`。

```bash
cd bettermods
CP1211="$(cat _nf211/cp1211.txt)"
rm -rf out/bettercore-1211 out/betterinventory-1211 out/betterpath-1211 out/betterchain-1211
mkdir -p out/bettercore-1211 out/betterinventory-1211 out/betterpath-1211 out/betterchain-1211 dist/1.21.1
javac --release 21 -nowarn -d out/bettercore-1211 -cp "$CP1211" $(cat _nf211/sources.txt)
javac --release 21 -nowarn -d out/betterinventory-1211 -cp "$CP1211;out/bettercore-1211" betterinventory/src-1.21.1/java/net/better/inventory/BetterInventory.java
javac --release 21 -nowarn -d out/betterpath-1211 -cp "$CP1211;out/bettercore-1211" betterpath/src-1.21.1/java/net/better/path/BetterPath.java
javac --release 21 -nowarn -d out/betterchain-1211 -cp "$CP1211;out/bettercore-1211" betterchain/src-1.21.1/java/net/better/chain/BetterChain.java
for m in bettercore betterinventory betterpath betterchain; do jar --create --file dist/1.21.1/$m.jar -C out/$m-1211 . -C $m/src-1.21.1/resources META-INF; done
```
