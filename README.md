# pcommon-lib

[![CI](https://github.com/Piscescup/pcommon-lib/actions/workflows/ci.yml/badge.svg)](https://github.com/Piscescup/pcommon-lib/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

面向 Java 25 的模块化工具库。你可以只引入文本、集合等单个模块，也可以通过 `pcommon-lib` 一次引入全部 7 个功能模块。

例如，从一组读数中找出最大的两次相邻增量，只需引入 `pcommon-stream`。

```java
import io.github.piscescup.pcommon.stream.MoreCollectors;
import io.github.piscescup.pcommon.stream.MoreGatherers;
import java.util.stream.Stream;

var gaps = Stream.of(10, 15, 23, 30)
        .gather(MoreGatherers.pairwise((previous, current) -> current - previous))
        .collect(MoreCollectors.topK(2));
// [8, 7]
```

## 快速开始

使用 JDK 25 和 Maven 3.9，在仓库根目录运行。先检查 `mvn -version` 中的 Java 版本，尤其是本地安装了多个 JDK 时。

```shell
mvn -version
mvn clean install
```

当前开发版本为 `1.0.0-SNAPSHOT`。上述命令会把父 POM 和各模块安装到本地 Maven 仓库。随后可在应用的 `pom.xml` 中添加以下依赖。

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-lib</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

按需使用时，将 `artifactId` 换成下表的模块名即可。聚合包通过 Maven 传递依赖引入各个 JAR。所有功能模块都不需要第三方运行时库。

| 模块 | 常用入口 | 直接依赖的项目模块 |
| --- | --- | --- |
| [pcommon-lang](pcommon-lang/) | `Range`、`Pair`、`TypeReference`、参数校验 | 无 |
| [pcommon-contract](pcommon-contract/) | `Builder`、`IntBuilder` 等构建接口 | 无 |
| [pcommon-function](pcommon-function/) | 多元函数、基本类型特化、`FailableFunction` | lang |
| [pcommon-util](pcommon-util/) | `Try`、`ArrayUtils`、`Counter` | lang、contract、function |
| [pcommon-text](pcommon-text/) | `Splitter`、`TextTemplate`、`UnicodeUtils` | 无 |
| [pcommon-collection](pcommon-collection/) | `ListUtils`、`MapUtils`、`SetUtils` | lang |
| [pcommon-stream](pcommon-stream/) | `StreamUtils`、`MoreGatherers`、`MoreCollectors` | lang、function、collection |
| [pcommon-lib](pcommon-lib/) | 集成所有功能模块 | 上述 7 个模块 |

## 模块示例

完整导入、测试数据和结果断言见 [ModuleExamplesTest.java](pcommon-lib/src/test/java/io/github/piscescup/pcommon/ModuleExamplesTest.java)。在根目录运行 `mvn -pl pcommon-lib -am test` 会编译并执行这些示例和依赖模块的测试。

### pcommon-lang · 判断预约时段

```java
import io.github.piscescup.pcommon.lang.range.Range;

var morning = Range.closedOpen(9, 12);
morning.contains(9);   // true
morning.contains(12);  // false
```

### pcommon-contract · 组合两个构建步骤

```java
import io.github.piscescup.pcommon.contract.Builder;

Builder<String> host = () -> "localhost";
Builder<Integer> port = () -> 8080;
var endpoint = host.zip(port, (h, p) -> h + ":" + p);
endpoint.build();  // "localhost:8080"
```

### pcommon-function · 组合普通函数与可抛出异常的函数

```java
import io.github.piscescup.pcommon.function.failable.FailableFunction;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

Path directory = Path.of("config");
FailableFunction<String, Path, IOException> locate = directory::resolve;
var read = locate.andThenTry(Files::readString).andThen(String::trim);
```

`read.applyOrThrow("port.txt")` 会读取 `config/port.txt` 并去掉首尾空白。调用方可以捕获或声明 `IOException`。`andThenTry` 让受检异常继续向调用方传播，`andThen` 可以直接接收 `String::trim`。旧版重载迁移见 [变更记录](CHANGELOG.md)。

### pcommon-util · 为读取和解析提供回退值

沿用上面的 `read`。如果文件不存在或内容无法解析，返回默认端口。

```java
import io.github.piscescup.pcommon.util.result.Try;

Try<Integer> port = Try.of(() -> read.applyOrThrow("port.txt")).map(Integer::parseInt);
int effectivePort = port.getOrElse(8080);
```

### pcommon-text · 完整截取组合 Emoji

```java
import io.github.piscescup.pcommon.text.unicode.UnicodeUtils;

String emoji = UnicodeUtils.substringByGraphemes("A👩‍💻B", 1, 2);  // "👩‍💻"
```

### pcommon-collection · 按用户保留第一条事件

```java
import io.github.piscescup.pcommon.collect.ListUtils;
import java.util.List;

record Event(int userId, String action) {}
var events = List.of(new Event(7, "login"), new Event(5, "open"), new Event(7, "logout"));
var first = ListUtils.distinctBy(events, Event::userId);
// 按原顺序保留用户 7 的 login 和用户 5 的 open，返回只读列表。
```

### pcommon-stream · 合并已按起点排序的重叠时段

```java
import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.stream.MoreGatherers;
import java.util.stream.Stream;

var merged = Stream.of(Range.closedOpen(9, 12), Range.closedOpen(11, 14), Range.closedOpen(15, 17))
        .gather(MoreGatherers.collapse(Range::overlaps, Range::span))
        .toList();
// [[9, 14), [15, 17)]
```

### pcommon-lib · 按位置报告无效输入

组合文本拆分、索引和异常处理，保留失败项的位置、原文和异常，同时继续解析后面的值。

```java
import io.github.piscescup.pcommon.stream.MoreGatherers;
import io.github.piscescup.pcommon.text.split.Splitter;
import io.github.piscescup.pcommon.util.result.Try;

record Item(long position, String text, Try<Integer> result) {}
var items = Splitter.on(',').trimResults().splitToStream("80, bad, 443")
        .gather(MoreGatherers.mapIndexed((i, text) ->
                new Item(i + 1, text, Try.of(() -> Integer.parseInt(text)))))
        .toList();
// 第 1、3 项得到 80 和 443，第 2 项保留 "bad" 和 NumberFormatException。
```

## 构建、测试与性能

| 任务 | 在仓库根目录执行 |
| --- | --- |
| 构建并运行全部测试 | `mvn clean verify` |
| 生成 JaCoCo 覆盖率报告 | `mvn -Pcoverage clean verify` |
| 构建可执行的 JMH 基准包 | `mvn -Pbenchmarks -pl pcommon-benchmarks -am clean package` |
| 列出基准方法 | `java -jar pcommon-benchmarks/target/benchmarks.jar -l` |

覆盖率汇总入口为 `pcommon-lib/target/site/jacoco-aggregate/index.html`，可直接在浏览器打开。每个功能模块另有 `target/site/jacoco/index.html`，同目录下有供工具读取的 XML 和 CSV 文件。

[GitHub Actions](.github/workflows/ci.yml) 在提交到 `main`、发起或更新 PR 时执行，也支持手动运行。在任务摘要查看各模块行覆盖率和分支覆盖率，下载 `reports` 获取 HTML 和测试报告。CI 还会运行 JMH 快速检查并构建未签名的发布附件。

- [JMH 基准说明](pcommon-benchmarks/README.md) 介绍按键去重、Top K 的 JDK 对照组和测量参数。
- [版本管理与 Maven Central 发布指南](RELEASING.md) 说明本地验证、签名与手动发布流程。
- 项目采用 [Apache License 2.0](LICENSE)。
