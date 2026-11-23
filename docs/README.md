# Api Savior 参考手册

这里放的是**参考手册**：语法、配置项、排查步骤。想看「怎么装、怎么点两次就出文档」，请回到 [README](../README.md) 或 Wiki 的入门教程。

## 文档索引

| 文档 | 内容 | 什么时候看 |
| --- | --- | --- |
| [注释与注解语法](./annotation-syntax.md) | Javadoc tag 全集、注解支持矩阵、隐藏与过滤、已知失效条件 | 想控制文档里出现什么、怎么写注释 |
| [配置项](./config.md) | 38 个 `docer-config.properties` 配置项 | 想改输出目录、地址前缀、Postman / Amp / OneApi 行为 |
| [常见问题排查](./faq.md) | 按「现象 → 原因 → 解决」组织 | 生成结果和预期不一致 |

## 与 Wiki 的分工

| | 放什么 | 不放什么 |
| --- | --- | --- |
| Wiki（入门 / 进阶教程） | 截图、动图、完整走一遍、场景叙事 | 语法全集、配置全量表 |
| 本文档目录 | 语法、配置项、失效条件、排查步骤 | 教程截图 |

两边刻意不重复，避免同一份内容在三个地方各自漂移。Wiki 里凡是「语法清单」「配置清单」的段落，都以本目录为准。

## 信息优先级

**源码是第一事实来源。** 本文档若与代码不一致，以代码为准，并欢迎提 Issue 或 PR 修正。判定逻辑主要集中在：

- `common/resolver/comment/` —— 注解与注释解析（优先级规则在这里）
- `common/resolver/structure/StructureAndCommentResolver.java` —— 结构和隐藏的判定点
- `common/enums/` —— `PluginSettingEnum`（配置项）、`CommentTagEnum` / `MoreCommentTagEnum`（tag 全集）
