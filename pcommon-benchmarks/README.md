# 集合和 Stream 性能基准

这个模块通过 Maven 的 `benchmarks` profile 启用。JMH 只用于本地测量，业务项目无需引入这个模块。模块不参与发布。

## 构建与快速验证

在仓库根目录执行以下命令。确保 `java -version` 和 `mvn -version` 都显示 JDK 25。

```shell
mvn -Pbenchmarks -pl pcommon-benchmarks -am clean package
java -jar pcommon-benchmarks/target/benchmarks.jar -l
java -jar pcommon-benchmarks/target/benchmarks.jar -p size=1000 -p distinctPercent=10 -p k=10 -wi 0 -i 1 -r 100ms -f 0 -foe true
```

列表中应有 5 个方法。快速验证在同一 JVM 内执行，每个方法测量一次，不预热。它用于检查方法发现和结果一致性，耗时数据不能用于性能判断。

## 对比场景

每种实现都处理一整批输入，返回按相同规则排列的只读列表。所有方法使用顺序遍历。每轮试验开始前，`@Setup` 用固定随机种子生成输入，并将库方法的完整结果与 JDK 实现逐项比较。生成数据和校验结果的时间不计入测量。

| 场景 | JDK 对照组 | pcommon 实现 | 默认参数 |
| --- | --- | --- | --- |
| 按用户 ID 保留首条事件，并保持这些事件的出现顺序 | `LinkedHashMap.putIfAbsent` 后复制为列表 | `ListUtils.distinctBy`、`MoreGatherers.distinctBy` | `size` 为 1 千或 10 万，独立用户占比 `distinctPercent` 为 10 或 100 |
| 选出分数最高的 K 名玩家，同分时保留先出现的玩家 | `Stream.sorted(...).limit(k)` | `MoreCollectors.topK` | `size` 为 1 千或 10 万，`k` 为 10 或 1000 |

## 正式测量

默认每组参数启动两个独立 JVM。每个 JVM 预热 3 轮，测量 5 轮，每轮 1 秒。以下命令分别运行全部基准、限定去重场景，以及观察不同 K 值对排行榜计算的影响。

```shell
java -jar pcommon-benchmarks/target/benchmarks.jar -foe true -rf json -rff pcommon-benchmarks/target/results.json
java -jar pcommon-benchmarks/target/benchmarks.jar DistinctByBenchmark -p size=100000 -p distinctPercent=10,100 -prof gc
java -jar pcommon-benchmarks/target/benchmarks.jar TopKBenchmark -p size=100000 -p k=10,1000,50000 -prof gc
```

在相同机器、JDK、JVM 参数和输入规模下比较同一场景。主结果 `us/op` 表示处理一批输入的平均微秒数，`gc.alloc.rate.norm` 表示每批分配的字节数。比较耗时时也要检查误差范围。若结果接近，可以增加测量轮数再判断。
