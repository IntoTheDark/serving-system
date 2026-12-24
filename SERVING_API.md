# Serving System 1.2.0 放置 API

包名为 `dev.servingsystem.api`。模组 ID 为 `serving_system`。运行依赖为 Java 25、Fabric Loader ≥ 0.20.1、对应 Minecraft 版本的 Fabric API 和 Farmer's Delight Refabricated。无需安装 Deco Atlas。这个版本提供判定和事件接口，不包含餐位查找、家具、顾客、订单或投影渲染。

## 外部模组接入

将对应 Minecraft 版本的 serving-system JAR 放到外部项目 libs 目录。在外部项目的 Gradle dependencies 中加入 `compileOnly files('libs/serving-system-1.2.0-mc26.4.jar')`。26.4.1 使用对应文件名。开发联调时额外将运行版和前置模组放到游戏的 mods 目录。不要把本 API 的类复制进自己的 JAR。

1. 参考 [OptionalIntegration.java](examples/OptionalIntegration.java)，把入口放入自己的 main 初始化器。可在 fabric.mod.json 中用 `"suggests": {"serving_system": ">=1.2.0"}` 声明可选联动。示例面向 1.2.0 及以上，若同时支持旧版还应在加载桥接类前检查版本。
2. [RestaurantBridge.java](examples/RestaurantBridge.java) 是完整的注册、预览和事件示例。仅在加载了本模组时引用桥接类。两侧都在初始化阶段注册一次。使用自己的命名空间。
3. 示例只对主世界实际放置点 (10,65,20) 生效。把固定坐标判断替换为外部模组已有的查询。示例内存表仅示意事件关联，不负责跨存档持久化或客户端同步。预览需要的餐位数据由接入方自行同步。
4. 客户端传入当前玩家、手和准星方块命中结果，使用返回的 finalState 和 placementPos 绘制。不要修改世界、发送自行计算的坐标或缓存授权。服务端按实际交互重新判定。玩家、世界和命中结果是借用的只读对象，每个 Provider 获得独立物品副本。Provider 和 prepare 必须可重复调用、快速、无副作用，不能递归请求预览，不能依赖事件在客户端执行。Java API 无法强制隔离第三方代码。

## 类型和签名

下列类型均位于上述包中。记录的组件都提供同名无参访问器。可选字段用 null 表示。方向使用 net.minecraft.core.Direction，标识符使用 net.minecraft.resources.Identifier，消息使用 net.minecraft.network.chat.Component。

```java
record ServingPlacementContext(Level level, Player player, InteractionHand hand,
    ItemStack stack, BlockHitResult hitResult, BlockPos placementPos, BlockState originalState)

interface ServingPlacementProvider {
    ServingPlacementDecision resolve(ServingPlacementContext context);
}

enum ServingPlacementStatus { PASS, ALLOW, DENY }

record ServingPlacementDecision(ServingPlacementStatus status, Direction facing,
    UUID diningSlotId, Component message)
// ServingPlacementDecision 的静态工厂
static ServingPlacementDecision pass()
static ServingPlacementDecision allow()
static ServingPlacementDecision allow(Direction facing)
static ServingPlacementDecision allow(Direction facing, UUID diningSlotId)
static ServingPlacementDecision deny(Component message)

record ServingPlacementPreview(boolean supported, BlockPos placementPos, BlockState originalState,
    BlockState finalState, Direction facing, boolean allowed, UUID diningSlotId, Component message)

// ServingPlacementApi 的 public static 方法
void register(Identifier id, int priority, ServingPlacementProvider provider)
boolean unregister(Identifier id)
ServingPlacementDecision resolve(ServingPlacementContext context)
ServingPlacementPreview getPlacementPreview(Player player, InteractionHand hand, BlockHitResult hit)
boolean isSupportedServingItem(ItemStack stack)
boolean isServingBlock(BlockState state)
Optional<BlockState> getServingBlockState(ServingPlacementContext context)
void registerItem(Item item, Block block, int offsetDegrees)
void registerItem(Item item, Block block, int offsetDegrees,
    BiFunction<BlockPlaceContext, BlockState, BlockState> prepare)
BlockState originalState(BlockPlaceContext context)
BlockState orient(BlockState state, Direction front)
Direction front(BlockState state)

// ServingPlacementEvents 的 public static final Fabric 事件与嵌套回调
Event<AfterPlace> AFTER_PLACE
AfterPlace.afterPlace(ServerLevel level, Player player, BlockPos pos,
    BlockState state, ItemStack before, UUID diningSlotId) // void
Event<AfterRemove> AFTER_REMOVE
AfterRemove.afterRemove(ServerLevel level, BlockPos pos, BlockState previous) // void
```

### 判定和事件

- 优先级数值大者先执行，同级按完整 namespace:path 字符串升序。重复 ID 抛 IllegalArgumentException，注销不存在的 ID 返回 false。PASS 继续，首个 ALLOW 或 DENY 终止。无命中或 ALLOW 未给朝向时保留原方向。DENY 可带操作栏消息。上下方向不能作为推荐方向。
- getPlacementPreview 对不支持的物品返回 supported=false。不能放置时 allowed=false，最终状态为空，坐标和默认状态只在可计算时提供。失败提示可空。实际坐标取 BlockPlaceContext.getClickedPos()，不等同于点中的桌子。getServingBlockState 查询该坐标当前的已注册食物，不执行预览。原始状态包含物品自带的剩余份数。
- 注册物品时，prepare 在 getStateForPlacement 之后、规则之前运行，可以还原份数等属性，必须保持方块类型。返回 null 取消。不同物品可对应同一方块，但偏移须一致。注册意味着交给本模组处理玩家右键世界放置，适用于标准单方块菜品。托盘保留方块物品入口及已有的显式上菜方向，Provider 可覆盖其默认方向。装盘、取盘中菜、手持托盘收取炒饭不属于新放置。
- 服务端成功写入并完成放置后发送 AFTER_PLACE，before 是消耗前的副本。普通世界方块替换通过 LevelChunk.setBlockState 的旧状态判别 AFTER_REMOVE，事件中使用 level.dimension() 与 pos 解除关联。相同方块的份数或方向变化以及区块卸载不触发。命令凭空创建的方块没有玩家快照，不发送 AFTER_PLACE。事件监听器应避免重入修改该位置。
- 服务端拒绝时不放置、不消耗、不播放成功音效。客户端交互只转发原版请求。预览不模拟第三方对原版右键事件的拦截，服务端仍可能因权限或世界变化拒绝。

### 最终正面

顾客朝北、南、东、西时，外部应分别传 SOUTH、NORTH、WEST、EAST。服务端不再取反。炒饭继承 RotatedFeastBlock → FeastBlock，FACING 即 HORIZONTAL_FACING，默认取玩家水平方向的反向。炒饭 blockstates 中 north 对应模型零旋转。碗的外形近似对称，以资源状态约定为准。托盘的 south 对应模型零旋转，其变体已校准。两者注册偏移均为 0。

偏移表示模型可见正面相对于方块 facing 的顺时针差值（从上方俯视），可用 0、90、180、270。例如 facing=NORTH 时模型朝东，注册 90，指定最终正面 NORTH 时写入 WEST。预览 facing 返回可见方向。仅修改 HORIZONTAL_FACING，不支持该属性时原样保留，预览朝向为 null。

## 构建与复测

使用 JDK 25、Gradle Wrapper 9.9.4、Fabric Loader 0.20.1。将 [农夫乐事 Refabricated 26.4-3.6.32](https://modrinth.com/mod/farmers-delight-refabricated/version/TdhT3zvl) 放在 `libs/FarmersDelight-26.4-3.6.32+refabricated.jar`，源码包不捆绑第三方依赖。以下命令分别运行，两个版本写入相同的 build/libs 路径，切换版本前保存已有产物。

```bash
bash checks/trays.sh
bash gradlew build
bash gradlew --no-configuration-cache -PservingTest runServer
bash gradlew -Pminecraft_version=26.4.1 -Pfabric_api_version=0.170.1+26.4.1 build
bash gradlew --no-configuration-cache -PservingTest -Pminecraft_version=26.4.1 -Pfabric_api_version=0.170.1+26.4.1 runServer
```

测试模式仅用于开发。测试和 examples 在此模式下编译，示例入口不会自动注册。默认构建和发布包不会加载测试或示例。报告写入 build/gametest/results.xml。

### 本次实测范围

- 26.4 配 Fabric API 0.169.4+26.4，26.4.1 配 0.170.1+26.4.1，分别构建并启动 Fabric GameTest 专用服务端，两次均通过。每次有一个 Minecraft 内置 always_pass 和一个本项目 placement_test_placement，源码包 reports 下附 XML。测试服务发现联网警告未阻止本地测试。
- 模拟生存玩家在真实服务端世界中调用放置处理器和 BlockItem.useOn。覆盖无提供者实际放置、PASS 预览、重复注册拒绝、注销、高优先级 DENY、同级 ID 排序、炒饭和托盘拒绝后不消耗、UUID 与快照。4 个指定方向 × 4 个玩家朝向 × 5 种物品为 80 次允许放置，逐次比较预览和世界状态，并验证事件计数。包含实际取食减份、切换方向、空碗回收、替换和普通移除。另测无朝向的石头和 90° 偏移。托盘独立检查通过 47,958 种内容组合及四向命中。
- 未实测图形客户端、真实网络双端同步、玩家实际挖掘、声音及操作栏显示、Deco Atlas 联机联动、180° 和 270° 非零偏移。未包含投影界面。请按下述步骤进一步验证。

## 游戏内验证

1. 只安装与游戏版本匹配的一个主 JAR，删除旧版，保留对应 Fabric API 和农夫乐事。客户端与服务端使用相同版本。先不安装任何提供者，进入允许命令的测试世界。
2. 执行 `/give @s farmersdelight:fried_rice 8`、`/give @s serving_system:rice_portion_2` 和 `/give @s serving_system:large_tray`。从四面分别对实心桌面右键，按 F3 检查朝向是否指向玩家。检查剩余两份的炒饭仍有 servings=2。
3. 用托盘收取炒饭，放下托盘，空手逐格取出，潜行空手整体端起。在饥饿状态下取食独立摆放的炒饭，检查份数递减、回收空碗及事件次数。
4. 在测试用外部模组加入 examples 中两个类，并把 example.OptionalIntegration 注册为 main 入口。重启两端，在主世界执行 `/setblock 10 64 20 minecraft:stone`，清空上方。站在不同方向右键石头顶面，检查 (10,65,20) 的 facing 为 south。将示例的 SOUTH 分别改为其他方向后重测。其他坐标应保留原行为。
5. 潜行右键同一空餐位，确认拒绝提示、物品数量不变、无放置音效、双端均无幽灵方块。可在示例两个事件回调处打断点，检查每次放置一次，旋转或取食零次移除，挖掘、回收或替换各一次移除。仅在服务端启用拒绝规则可测试过期客户端预览不会绕过拒绝。

## 本次文件清单（相对 1.1.0）

修改文件

- build.gradle、gradle.properties
- src/main/resources/fabric.mod.json
- src/main/java/dev/servingsystem/item/ServingPlacementHandler.java
- src/main/java/dev/servingsystem/tray/Trays.java

新增文件

- src/main/java/dev/servingsystem/api/ 下的 ServingPlacementApi.java、ServingPlacementContext.java、ServingPlacementDecision.java、ServingPlacementEvents.java、ServingPlacementPreview.java、ServingPlacementProvider.java、ServingPlacementStatus.java
- src/main/java/dev/servingsystem/item/ServingTrayItem.java
- src/main/java/dev/servingsystem/mixin/ServingRemovalMixin.java
- src/main/resources/serving_system.mixins.json
- checks/gametest/PlacementTest.java
- examples/OptionalIntegration.java、examples/RestaurantBridge.java
- SERVING_API.md

源码交付包另附 reports/test-26.4.xml 和 reports/test-26.4.1.xml。
