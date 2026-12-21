# 变更记录

## 1.0.0（开发中）

### 新增功能

- `pcommon-lang` 新增不可变的 `RangeSet` 和 `RangeMap`，支持区间合并、交集、差集、限定范围内的补集、按点查询和子区间映射。
- `pcommon-function` 统一二至五元函数的 `tupled()` 和 `fromTupled(...)`，支持在独立参数和对应的 `Entry` 类型之间转换。
- `pcommon-util` 新增区分成功值与业务错误的 `Result<T, E>` 和线程安全的 `Lazy<T>`。两者都允许成功值为 `null`，延迟初始化失败后可以重试。
- `pcommon-config` 补充数字、时长、路径、URI、枚举和集合转换，支持组合转换、显式空白处理、批量校验、前缀视图和可选配置源。占位符插值默认关闭，启用后可以追溯引用来源。
- `pcommon-text` 新增按 Unicode 码点计算的编辑距离和相似度、XML 与 CSV 转义、HTML 注释转义、HTML／Java／JSON 反转义、模板变量检查、组合标记移除和 ASCII slug 生成。
- `pcommon-diff` 新增有编辑距离和时间上限的 Myers 列表差异、统一格式的逐行文本差异、集合与对象补丁。`ObjectDiffer.nested(...)` 可按层级路径报告字段变化。
- `pcommon-io` 支持可复现的 ZIP 打包、有大小和压缩比限制的解压与只读预览。默认拒绝重复条目、链接和不安全路径，解压时保留已有文件。目录同步支持相对路径过滤，`FileChecksums.verify` 支持校验十六进制摘要。
- `pcommon-time` 新增五字段和带秒的六字段 Cron 调度，跳过夏令时缺口，按实际时间顺序返回重复时刻。日期和时间区间支持合并、求空档和扣除。
- `pcommon-collection` 新增按条件单遍分组，以及按下标惰性生成的组合、排列视图。
- `pcommon-stream` 新增有序流多路归并、按条件丢弃前缀、带下标的流展开、允许空值的有序映射、按键去重分组和精确十进制统计。
- 新增 [pcommon-bom](pcommon-bom/pom.xml)，统一管理各功能模块和 `pcommon-lib` 的版本。导入 BOM 后可以按需声明依赖，省略各模块的版本号。
- 为 12 个功能模块和 `pcommon-lib` 补齐显式 JPMS `module-info.java` 描述符，统一声明 `provided` 作用域的 `org.jetbrains:annotations` 依赖，并补全缺失的 `package-info.java` 与文档。
- 新增 [pcommon-dump](pcommon-dump/README.md)，提供有界不可变对象快照、属性过滤/重命名（`@DumpIgnore`、`@DumpName`）及纯文本/Markdown/HTML 输出。
- `pcommon-text` 补齐 `TextTable`、`TextTree`（含纯文本、Markdown 和 HTML 渲染器）及 `TextWidth` 终端列宽工具说明。
- `pcommon-lang` 补齐 `PropertyUtils`、`Property`、`Accessor`、`AccessorRef`、`FieldRef`、`MethodRef` 与 `AccessPolicy` 文档说明。
- 新增 [pcommon-config](pcommon-config/README.md)，已纳入 `pcommon-lib`。`ConfigSource.load()` 按映射后的配置键返回 `Map<String, ConfigEntry>`。每条记录保留原始字符串、来源名称、映射前的键和只读元数据快照，`toString()` 隐藏原始值。
- `MapConfigSource` 在构造时按输入 Map 的迭代顺序生成不可变配置快照。后续修改原始 Map 不影响快照，每次调用 `load()` 都返回同一份结果。
- `EnvironmentConfigSource` 按显式映射读取环境变量并保留原始变量名。`SystemPropertiesConfigSource` 可读取全部或指定的 JVM 字符串属性。每次加载都生成新的只读快照，缺失项跳过，空字符串保留。
- `PropertiesConfigSource` 支持从文件和 Classpath 资源（包括 JAR）加载 UTF-8 配置，可识别开头的 BOM，并记录路径或资源名。单次加载中，重复键保留首次出现的位置和最后一次赋值。
- `ConfigProperty` 按传入列表的顺序保存同一配置键的不可变赋值历史，最后一条记录生效。重复来源和相同赋值均保留。`ConfigOrigin.Definition` 标识提供默认值的配置定义。
- `Config.builder()` 按注册顺序加载配置源，每次 `build()` 都创建独立的不可变快照。`trace(key)` 返回原始赋值历史，`keys()` 按首次出现顺序列出配置键。
- `ConfigDefinition<T>` 支持字符串、整数、严格布尔值和自定义转换，提供类型化默认值及按顺序执行的校验规则。`get()` 直接取值，`resolve()` 区分成功、缺失和失败，并保留实际来源和失败阶段。无效配置不会回退到低优先级的值或定义默认值。
- `pcommon-contract` 新增 `Snapshotable<S, E>`、`Diffable<T, D>`、`Difference<T>` 和 `StatisticsProvider<S, E>`，分别表示快照采集、定向比较、元素差异和统计能力。
- 新增 [pcommon-diff](pcommon-diff/README.md)，已纳入 `pcommon-lib`。`MapDiff.between` 比较映射，`CollectionDiff.byKey` 按标识符匹配记录，`CollectionDiff.byCount` 比较元素出现次数。三者都可按标识符查询修改前后的值。`SetDiff.between` 列出集合中新增和删除的元素。
- `MapSnapshot` 和 `CollectionSnapshot` 支持浅快照以及自定义复制或投影。详细差异和变化组支持 `filter()`、`filterIdentifiers()` 和 `reverse()`，单条变化也可反转。
- `ObjectDiffer` 通过字段提取函数和可选的比较规则生成 `ObjectDiff`，可按字段名查询 `FieldChange`，也可通过 `differ::equivalent` 比较集合中的对象。
- `MapPatch` 将记录的变化应用到新 Map，默认在冲突时报告全部冲突并拒绝应用，也支持跳过或覆盖冲突项。反向补丁反转原始变更计划，使用跳过或覆盖策略后可通过实际结果与原目标的差异生成撤销补丁。
- 新增 [pcommon-io](pcommon-io/README.md)，支持限量读写、流装饰器、临时存储、可取消的文件复制、文本正读与倒读、日志跟踪、目录快照和文件监听。`pcommon-lib` 已包含该模块。
- `pcommon-io` 支持复制时计算和校验摘要、范围复制、文件分片与合并、签名过滤、查询与快照统计、跨目录比较及单向同步。同步支持只读预览，默认保留目标目录独有的条目。
- `pcommon-io` 增加字符与字节流适配器、字符分流及输入流观察者，支持跨缓冲区的严格编解码。
- `pcommon-function` 补齐 `Int`、`Long`、`Double` 的 `BinConsumer` 和 `BinPredicate`，支持参数转换、顺序调用和短路判断。
- `CompareBuilder.compareObjectArray` 支持引用数组的自然顺序与自定义元素比较器。

### 问题修复

- `FileTailer` 根据实际读到的字节检测回调中的文件覆写。回调关闭追读器后，剩余字节的解码错误不会再中断本次调用。范围复制从初始文件末尾或更远位置开始时，即使源文件增长也只复制空区间。
- `FileUtils.copyRecursively` 在创建父目录前检查路径别名，创建后再次核对真实路径。`ZipExtractor` 可在父目录只读的已有目录中暂存和解压。ZIP 归档和解压按文件系统的路径规则处理重复项。
- `FileWatcher` 在关闭底层服务失败时仍等待工作线程退出。`FileQuery` 保留遍历失败时发生的清理异常。`ThresholdOutputStream` 在封存或删除失败后禁止读写，允许重试删除。
- `mergeSorted` 短路时不再触发上游的 `catch (Exception)` 业务处理。笛卡尔积缓存右侧流的结束状态。两个幂集之间的相等和包含判断直接比较源集合快照。
- 反射读取支持声明在非公开父类中的公开成员和公开接口的非公开实现。`Dump` 优先使用子接口标签，保留业务异常的类型，并正确显示出错的 `Optional` 载荷及匿名类数组的类型。
- `ListDiff` 根据输入快照计算编辑距离，按实际搜索深度扩容。表格缩列时避免二分中点溢出。数组扩容统一检查长度溢出，非数组参数的索引校验不再受索引正负影响。
- `ZipExtractor` 解压到 ZipFS 的新目录时逐项写入文件和空目录。`ZipArchiver` 将归档保存到扫描范围内的子目录时，不再把自身的临时写入误判为输入变更。
- `PropertyUtils` 和 `AccessorRef` 可以读取其他命名模块中无条件导出的公共类型的公共成员，无需添加反向模块读取关系。
- `FileTailer.startAtEnd()` 能恢复 ISO-2022-JP 等有状态编码的解码状态。对 `StandardCharsets` 以外的编码，初始化时会分块读取已有内容。
- `StreamUtils.mergeSorted` 按需读取 `flatMap` 展开的元素，短路时及时关闭嵌套流。长度未知的输入由虚拟线程遍历。
- `ArrayUtils.newInstance(int.class, n)` 等调用按泛型声明返回包装类型数组。幂集的成员检查会拒绝按对象身份区分但按值重复的元素。
- `PropertiesConfigSource.fromClasspath` 在构造时拒绝空资源名、末尾斜杠和连续斜杠。加载文件系统目录或 JAR 目录时抛出 `IOException`，空文件仍返回空配置。
- `ConfigOrigin.source` 拒绝按 `String.equals` 判断重复的元数据键。`ConfigDefinition.bool` 仅接受 ASCII 大小写组合的 `true` 和 `false`。
- Windows 目录联接（junction）按特殊条目处理。递归删除只移除联接，查询和大小统计不进入联接目标。递归复制和目录同步会拒绝树内的联接。
- `FileTailer.startAtEnd()` 保留 UTF-16 和 UTF-32 文件的字节序，并正确处理跨越起始位置的 CRLF。正读、倒读和追读都保留文件签名之后的正文字符 `U+FEFF`。
- `TeeInputStream` 和 `TeeOutputStream` 支持重复关闭。刷新和关闭分流时会尝试两端，并保留首次异常。
- `ArrayUtils.insert` 在待插入元素为空时仍校验非空目标数组的下标。`indexesOf` 只比较指定区间内的元素。
- 交集和差集会直接查询右侧惰性幂集中的候选子集，避免按顺序生成全部子集。`zipStrict` 在比较长度前校验所有非空参数。
- `IOUtils.copyRange` 能区分正常读到末尾和底层抛出的 `EOFException`。目录同步会解析祖先目录链接，继续拒绝根目录本身和树内的符号链接，并按真实路径检查重叠。
- `Entry.toList()` 保留空组件。注解查找覆盖实际存在的重复注解及其容器。`NullValidation.requireAllNonNull` 在容器为 `null` 时也使用调用方的消息。
- `CommonComparators.NUMBER` 支持浮点累加器的 NaN 和无穷值。`StringUtils.isAllUpper` 按 Unicode 码点检查字母，空引用仍返回 `false`。
- `Stopwatch.lap` 在读取时钟前拒绝非法名称。`UnaryOperator.memorized()` 支持空键，空结果和异常仍不缓存。

### 迁移说明

- Cron 星期字段的单值步长展开到周六，`0` 和 `7` 都表示周日，步长上限为 7。`MON/2` 只匹配周一、三、五。若还需要周日，请使用 `MON-SUN/2` 或 `SUN,MON,WED,FRI`。带步长的通配符可以与其他值组合，例如分钟字段 `*/15,59`。
- `AccessPolicy.PUBLIC` 只使用公开访问权限。需要读取非公开声明时可显式使用 `DECLARED`，并确保模块允许访问。读值时的受检异常由 `AccessorReadException` 包装，仍可用 `IllegalStateException` 捕获。
- `checkState(false, (String) null)` 保留空消息。若需要文字，请显式传入 `"null"`。已关闭的 `CloseShieldOutputStream` 在调用 `flush()` 时会抛出 `IOException`。
- `ConfigOrigin.Source` 移除 `order()`，调用 `ConfigOrigin.source(...)` 时请去掉序号参数。构建 `ConfigProperty` 时按优先级从低到高传入记录。
- Maven 坐标统一使用 `1.0.0`。从本地仓库使用时，重新执行 `mvn clean install`，同步更新应用里的依赖版本。
- `Difference<T>` 取代 `ChangeSet<K>`。`Diffable` 和 `Difference` 位于 `io.github.piscescup.pcommon.contract.diff` 包，请更新导入和类型声明并重新编译。`Diffable<T, D>` 仍允许任意结果类型。
- `Difference<T>` 的 `created()`、`modified()`、`deleted()` 返回只读的 `Collection<? extends T>`。`size()` 计入重复元素，可通过 `hasChanges()` 判断是否有变化。需要 `Set<Path>` 的调用方可直接使用 `FileChangeSet`，其三个路径集合仍然只读且互斥。
- 一至五元的 `Failable*Function` 和二至五元的 `Failable*Consumer` 将接收可抛异常回调的重载改名为 `andThenTry`。使用这些旧重载的调用方需改名并重新编译。普通回调继续用 `andThen`，原本只有一个重载的一元 `FailableConsumer.andThen` 保持不变。
- `LongBinFunction.applyAsLong` 改为 `apply`。一至五元 `Failable*Predicate` 的可抛异常组合改为 `andTry`、`orTry`，普通谓词用 `and`、`or`。
- `FailableFunctions.unchecked` 按回调类型拆为 `uncheckedFunction`、`uncheckedConsumer`、`uncheckedSupplier` 和 `uncheckedRunnable`，另增 `uncheckedPredicate`。
- `schedule` 在创建时按迭代顺序复制回调集合。`QuadFunction.constant`、`QuinFunction.constant` 现在与一至三元的常量工厂一样拒绝 `null`。
- `ClassUtils.getClass` 和 `getComponentType` 返回 `Class<? extends T>`。`EnumUtils` 要求枚举声明类型，常量有独立类体时请用 `constant.getDeclaringClass()`。无效类型抛出 `IllegalArgumentException`。
- `CompareBuilder.compare(a, b, comparator)` 允许没有自然顺序的类型。泛型擦除后的方法签名已改变，请重新编译调用方。
- 引用数组的 `ArrayUtils.addAll` 现在接收两个数组。追加多个元素请改用 `ArrayUtils.append(array, a, b)`，起始数组不能为 `null`，可传 `new String[0]` 等具体类型的空数组。基本类型数组的可变参数重载保持不变。
- `ArrayUtils.arraycopy` 的长度分配器现在接收 `destPos + length`。原先手动增加偏移量的分配器应去掉这一步。
- `AtomicCounter.subtractAndGet` 在溢出时按 `long` 语义回绕，和其他计数操作一致。
- `ArrayUtils` 按值查找和删除 `float`、`double` 元素时遵循对应包装类型的相等规则。不同位模式的 `NaN` 可以互相匹配，`+0.0` 和 `-0.0` 分别匹配。

```java
FailableFunction<String, Path, IOException> locate = directory::resolve;
FailableFunction<Path, String, IOException> read = Files::readString;

// 旧调用为 locate.andThen(read)，现在使用 andThenTry。
var readTrimmed = locate.andThenTry(read).andThen(String::trim);
```

### 构建与发布

- `pcommon-lib` 的依赖说明移至模块摘要，聚合 JAR 不再包含空的根包。
- 通过根 POM 的 `revision` 统一模块版本，提供源码、Javadoc、GPG 签名和 Central Portal 打包配置。
- 新增 [模块示例](README.md#模块示例)、GitHub Actions 构建、JaCoCo 覆盖率报告和可选的 [JMH 基准](pcommon-benchmarks/README.md)。
- 采用 [Apache License 2.0](LICENSE)。
