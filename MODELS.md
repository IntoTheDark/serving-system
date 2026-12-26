# 模型更新

在项目根目录运行 `bash tools/update_models.sh`。脚本从 origin/main 取回 models/，同步资源和形状，运行检查，然后用项目默认版本打包到 build/libs。需要 Python 3、JDK 25 和 SERVING_API.md 中的构建依赖。不会提交或推送。若本地模型或待覆盖的输出有改动，请先核对并保存。

- 已在本地修改模型时，用 `python3 tools/sync_models.py` 应用本地文件。用 `python3 tools/sync_models.py --check` 只检查。
- 在 Blockbench 编辑 .bbmodel 后，请导出 Java 方块 JSON 和 PNG。运行时读取 models/ 下的 JSON 和 models/textures/ 下的 PNG，贴图引用格式为 `serving_system:block/文件名`。模板也会打包。删除、改名和新增独立菜品需要另外检查注册及引用。
- 炒饭模型名以 fried_rice_bowl 开头。servings 从 0 到 4 分别使用后缀 _leftovers、_stage1、_stage2、_stage3、无后缀。facing 为 north、east、south、west 时分别旋转 0、90、180、270 度。
- 各阶段元素以相同的空碗元素开头，随后添加食物。保持碗居中，使用未旋转的长方体。同步器据此生成 BowlGeometry.java 和托盘缩放所需的宽度。不要直接编辑生成文件。

1.3.0 仅支持 Minecraft 26.4.1。apple_cider_bottle、hot_cocoa_bottle、melon_juice_bottle 使用与炒饭相同的五个阶段后缀。饮品分四口，最后一口触发一次原饮品效果，空瓶可回收。托盘每格独立保存类型和份数。

1.4.0 使用 tools/meals.txt 中的行号作为托盘食物编号，0 保留给炒饭。只能在末尾追加，禁止重排。新模型需对应农夫乐事物品，使用 _bowl、_plate、_bottle 后缀，奶瓶单独映射到 milk_bottle。生成器从 libs 中的农夫乐事 JAR 读取翻译。盘装与碗装回收碗，瓶装回收玻璃瓶；新增菜品在最后一份结算原食物效果。碗和盘的碰撞使用按模型最大高度生成的外框。同步后用 bash gradlew --no-configuration-cache -PservingTest runServer 复测。

## 1.5.0 模型源文件

36 道餐饮的满份工程保存在 models/*.bbmodel，三种手持托盘的工程保存在 models/trays/。每道餐饮的五份运行时 JSON 均可独立导入 Blockbench。编辑满份工程不会自动改写其他份数。更新底模时也要更新对应的 _template.json 和所有份数的容器部分。

原创贴图 models/textures/harvest.png 是一张 64 × 64 的共享图集，UV 使用 0 到 16 的坐标。每格为 8 × 8 像素，对应 UV 宽高 2。前一行是木材和包边，其余区域为食材和玻璃。修改图集时请同步检查引用相同色块的其他餐饮。模型保持碗宽 8、盘宽 14、饮品含把手宽 10，托盘摆放时按各自宽度等比缩放。

运行 python3 checks/model_geometry.py 可单独复核这组模型的连接、重叠、UV、贴图和满份工程一致性。此项检查针对当前未旋转的长方体及共享图集。若后续模型使用旋转或多个材质，请相应调整检查。

## 1.6.0 容器和贴图

当前版本使用用户提供的 Display Delight 1.8.4（26.4.1）资源。碗来自 bowl，带柄玻璃瓶来自 glass_bottle_base，盘装菜底板来自 bacon_and_eggs 的 tray 元素。三种手持托盘沿用这个元素的 UV 和厚度，宽深按格位布局缩放。托盘承托面高度为 2，修改时请同步检查 TrayModel 和 TrayBlock。

dd_ 开头的 PNG 来自原包，保留原图及透明通道。食物另外使用 harvest 图集。所有贴图引用都已迁入 serving_system 命名空间，无需安装 Display Delight。来源和许可见 src/main/resources/licenses。瓶柄为双面平面，杯中液体和玻璃的包围盒可相交。运行 python3 checks/model_geometry.py 核对模板、各阶段食物之间的重叠、工程贴图和 UV。
