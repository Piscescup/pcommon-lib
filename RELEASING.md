# 版本管理与 Maven Central 发布

项目使用同一版本发布父 POM、`pcommon-bom`、所有功能模块和 `pcommon-lib`。基准模块仅供开发使用。以下命令从仓库根目录执行，以首次发布 `1.0.0` 为例。

## 版本规则

- 开发版只修改[根 POM](pom.xml) 中的 `revision`，当前为 `1.0.0-SNAPSHOT`。父子 POM 使用 `${revision}`，模块间依赖使用 `${project.version}`。
- 新增功能模块时，同步更新 [pcommon-lib](pcommon-lib/pom.xml) 的依赖和 [pcommon-bom](pcommon-bom/pom.xml) 的 `dependencyManagement`。BOM 使用 Flatten 的 `bom` 模式，发布时只管理本项目的功能模块和聚合包。
- 发布时用 `"-Drevision=1.0.0"` 覆盖版本。Flatten 插件生成供安装和发布使用的 `.flattened-pom.xml`。无需批量替换或提交生成的 POM。参见 [Maven 多模块版本管理](https://maven.apache.org/guides/mini/guide-maven-ci-friendly.html)。
- 正式版采用 `主版本.次版本.修订号`，分别对应不兼容变更、向后兼容的新功能和修复。标签采用 `v1.0.0` 格式。发布前更新 [CHANGELOG](CHANGELOG.md)，注明兼容性变化、迁移步骤和发布日期。
- `release` 配置会拒绝快照版本。发布时使用完整的默认模块列表，避免使用 `-pl` 或额外启用 `benchmarks`。

## 本地检查

确认 `mvn -version` 使用 JDK 25。先执行全量测试和覆盖率检查，再演练发布附件构建。这两步都无需 Central 令牌和签名私钥。

```shell
mvn -B -ntp -Pcoverage clean verify
mvn -B -ntp -Prelease "-Drevision=1.0.0" "-Dgpg.skip=true" clean verify
```

首个命令会生成 `pcommon-lib/target/site/jacoco-aggregate/index.html`。在运行下一次 `clean` 前查看或另存报告。第二个命令会为每个 JAR 模块生成主 JAR、`-sources.jar` 和 `-javadoc.jar`。检查聚合包的 Javadoc 是否包含全部功能模块。

[CI](.github/workflows/ci.yml) 只执行构建、测试、覆盖率收集、基准快速检查和未签名的附件验证。推送分支或标签不会向 Central 上传制品。

## 一次性配置

1. 在 [Central Portal](https://central.sonatype.com/) 确认当前账号有权向 [`io.github.piscescup` 命名空间](https://central.sonatype.org/register/namespace/) 发布。核对根 POM 的项目地址、开发者、SCM 和 Apache-2.0 信息，详见 [Central 元数据要求](https://central.sonatype.org/publish/requirements/)。
2. 按 [Central 的 PGP 说明](https://central.sonatype.org/publish/requirements/gpg/) 配置 GPG 签名密钥并分发公钥。使用本机 GPG agent 解锁私钥。多密钥环境可传入 `"-Dgpg.keyname=完整指纹"` 选择签名密钥。参见 [Maven GPG 插件](https://maven.apache.org/plugins/maven-gpg-plugin/sign-mojo.html)。
3. 在 Central Portal 生成发布令牌。将令牌的用户名和密码分别放入本地环境变量 `CENTRAL_USERNAME` 和 `CENTRAL_PASSWORD`，将下面的 `server` 合并进用户目录下的 `.m2/settings.xml`。保留原有配置，避免在仓库、日志或命令行中写入密钥、口令和令牌。

```xml
<settings>
    <servers>
        <server>
            <id>central</id>
            <username>${env.CENTRAL_USERNAME}</username>
            <password>${env.CENTRAL_PASSWORD}</password>
        </server>
    </servers>
</settings>
```

## 本地签名与打包

确认工作区及版本正确，再执行下方命令。此步骤会安装到本地 Maven 仓库并生成签名包。项目将 `central.skipUpload` 默认为 `true`，下方同时显式指定。不要使用 Maven 的 `-o`，离线模式会跳过 Central 插件的打包目标。

```shell
mvn -B -ntp -Prelease "-Drevision=1.0.0" "-Dcentral.skipUpload=true" clean deploy
```

检查根目录下的 `target/central-publishing/central-bundle.zip`。`pcommon-parent` 和 `pcommon-bom` 只发布 POM，功能模块和 `pcommon-lib` 发布 POM、主包、源码包和 Javadoc 包。每个制品都应有对应的 `.asc` 签名与校验文件。检查 POM 的版本和父版本均已解析，包中不应出现 `pcommon-benchmarks`。可以用 `gpg --verify` 抽查签名。

## 上传并手动确认

仅在准备正式发布时执行。上传前确认当前提交与演练使用的提交一致，版本没有发布过，命令中未指定 `gpg.skip`。

```shell
mvn -B -ntp -Prelease "-Drevision=1.0.0" "-Dcentral.skipUpload=false" clean deploy
```

项目将 [Central 发布插件](https://central.sonatype.org/publish/publish-portal-maven/) 的 `autoPublish` 设为 `false`。上传后进入 [Deployments](https://central.sonatype.com/publishing/deployments) 核对命名空间、版本、模块、签名和验证结果，确认无误后手动发布。

发布后，用独立应用和干净的 Maven 仓库验证单模块与聚合包均可解析。按 [README](README.md#manage-multiple-modules-with-the-bom) 导入 BOM，确认省略版本号的模块解析到本次发布版本。为实际发布的提交打标签，更新 README 中的依赖示例，并将根 POM 的 `revision` 切换到下一个开发版本。
