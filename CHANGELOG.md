# 变更记录

## 1.0.0（开发中）

### 迁移说明

- 开发版坐标由 `1.0-SNAPSHOT` 调整为 `1.0.0-SNAPSHOT`。从本地仓库使用时，重新执行 `mvn clean install`，同步更新应用里的依赖版本。
- 一至五元的 `Failable*Function` 和二至五元的 `Failable*Consumer` 将接收可抛异常回调的重载改名为 `andThenTry`。使用这些旧重载的调用方需改名并重新编译。普通回调继续用 `andThen`，原本只有一个重载的一元 `FailableConsumer.andThen` 保持不变。
- `ArrayUtils` 按值查找和删除 `float`、`double` 元素时遵循对应包装类型的相等规则。不同位模式的 `NaN` 可以互相匹配，`+0.0` 和 `-0.0` 分别匹配。

```java
FailableFunction<String, Path, IOException> locate = directory::resolve;
FailableFunction<Path, String, IOException> read = Files::readString;

// 旧调用为 locate.andThen(read)，现在使用 andThenTry。
var readTrimmed = locate.andThenTry(read).andThen(String::trim);
```

### 构建与发布

- 通过根 POM 的 `revision` 统一模块版本，提供源码、Javadoc、GPG 签名和 Central Portal 打包配置。
- 新增 [模块示例](README.md#模块示例)、GitHub Actions 构建、JaCoCo 覆盖率报告和可选的 [JMH 基准](pcommon-benchmarks/README.md)。
- 采用 [Apache License 2.0](LICENSE)。
