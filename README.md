# light-promo-combiner

轻量级 Java 电商优惠计算组件。它根据优惠的叠加、互斥和优先级规则，比较不同的使用顺序，返回候选方案中的最低应付金额和每一步的优惠明细。

## 为什么要比较使用顺序？

一笔 100 元的订单可以使用整单八折券和满 100 减 20 元券。如果每一步都按当前应付金额判断门槛，使用顺序就会影响最终价格。

- **先打折，再满减**。打折后只剩 80 元，达不到满减门槛，最终支付 80 元。
- **先满减，再打折**。满减后剩 80 元，仍可享受八折，最终支付 **64 元**。

![整单八折与满减的两种使用顺序](IMG/img.png)

## 快速开始

1. 准备 JDK 8 和 Maven，在 IDE 中打开 [pom.xml](pom.xml) 并导入依赖。
2. 运行 [App.java](src/main/java/com/github/qcalculator/demo/App.java) 的 `main` 方法，启动 Spring Boot 应用。
3. 访问 [http://localhost:8080/test](http://localhost:8080/test)，查看模拟订单的应付金额和优惠明细。

[示例订单](src/main/java/com/github/qcalculator/demo/biz/TestController.java) 包含 4 件单价 20 元的商品和 2 件单价 10 元的商品，合计 100 元。与上图不同，示例只对**当前单价最高的 SKU** 打八折。

| 计算步骤 | 规则 | 应付金额 |
| --- | --- | ---: |
| 原价 | 4 × 20 元 + 2 × 10 元 | 100.00 元 |
| 满减 `manjian` | 满 100 元减 20 元，减免额均摊到 6 件商品 | 80.00 元 |
| 折扣 `zhekou` | 对均摊后单价为 16.67 元的 4 件商品打八折 | **66.67 元** |

接口中的金额单位为**分**。返回结果中的 `6667` 表示应付 66.67 元，每一步的 `beforeCalcPrice` 和 `afterCalcPrice` 分别记录优惠前后的金额。

## 计算流程

### 1. 根据叠加和互斥规则分组

[DiscountGroupUtil](src/main/java/com/github/qcalculator/core/utils/DiscountGroupUtil.java) 先按优惠的 `type` 和 `id` 匹配当前订单可用的优惠，再将规则展开为可共同计算的候选组。

例如，活动 A、B 可以叠加（`share`），优惠券 C、D 互斥（`exclude`）。当两张券都可用时，会得到两组候选方案。

```text
活动 A + 活动 B + 优惠券 C
活动 A + 活动 B + 优惠券 D
```

### 2. 筛选商品并预计算

[DiscountContext.create](src/main/java/com/github/qcalculator/core/model/common/DiscountContext.java) 为每组优惠创建计算上下文，按商品、SKU 或类目筛选参与各项优惠的商品。

与使用顺序无关的操作可以提前完成。例如，[PreGroupBy](src/main/java/com/github/qcalculator/demo/biz/precompute/PreGroupBy.java) 先按 SKU 对商品分组。后续每次计算折扣时，计算器沿用分组结果，再根据当时的单价选出要打折的那一组。

### 3. 比较顺序并选出最低价

[Permutation](src/main/java/com/github/qcalculator/core/permutation/Permutation.java) 枚举组内优惠的排列，逐步调用对应的计算器。每一步都以上一步的应付金额为起点。

- **优先级**由 `calculateGroup` 控制。数值小的优惠先计算，同一优先级内可以交换顺序。
- **必选优惠**通过 `mustUse` 指定。只有全部必选优惠都实际产生减免，当前方案才有资格参与比较。
- **结果**由 `CalcResult` 保存。示例将各组的最低价与当前最低价比较，保留更低的金额和对应的 `CalcStage` 明细。

## 计算规模与缓存

7 个优惠有 5,040 种排列。为控制计算量，`DiscountGroupUtil` 只保留至少有 2 个可用优惠的组，每组最多选取 7 个参与全排列。示例会跳过超出上限的优惠，并在累计估算次数超过 100,000 时停止处理后续组。因此，最低价只覆盖实际参与计算的方案。

当多个排列的前三步相同时，引擎可以通过快照复用这三步的计算结果。

```text
A → B → C → D → E
A → B → C → E → D
```

例如，第二个排列可以恢复到 C 执行完毕时的状态，再依次计算 E 和 D。引擎会保存当时的应付金额、计算步骤和已享受优惠的商品记录。

[示例中的 Flowable](src/main/java/com/github/qcalculator/demo/biz/Flowable.java) 默认关闭缓存。启用前，需要在 `makeSnapshot` 和 `backToSnapshot` 中保存、恢复单品价格等业务状态。

## 扩展优惠类型

1. 继承 [AbstractCalculator](src/main/java/com/github/qcalculator/core/discount/impl/AbstractCalculator.java)，实现 `calc` 方法。返回优惠后的订单应付金额，未达到使用条件时原样返回 `prevStagePrice`。
2. 用 `@Component` 注册计算器，Bean 名称与 `DiscountWrapper.type` 保持一致。例如，[满减计算器](src/main/java/com/github/qcalculator/demo/biz/calc/ManjianCalc.java) 使用 `@Component("manjian")`。
3. 如需预计算，实现 [PreCompute](src/main/java/com/github/qcalculator/core/precompute/PreCompute.java)，通过 `matchTypes()` 指定适用的优惠类型，并在 [calculator-core.properties](src/main/resources/calculator-core.properties) 中配置 `precompute.path` 扫描实现类所在的包。

## 许可证

[Apache License 2.0](LICENSE)
