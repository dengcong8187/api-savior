# 常见问题排查

按「现象 → 原因 → 解决」组织。语法细节见 [注释与注解语法](./annotation-syntax.md)，配置项见 [配置项](./config.md)。

## 某个字段在文档里消失了

按顺序排查：

1. 字段或它所在的类是否被隐藏 —— 检查 `@hidden`、`@ApiModelProperty(hidden = true)`、`@Schema(hidden = true)`、`@Api(hidden = true)`。
2. 是否被方法级的 `@hiddenResponse` / `@onlyResponse` / `@hiddenRequest` / `@onlyRequest` 命中。注意 key 不含类名，同名但不同 DTO 的字段会被一起隐藏。
3. 字段名是否为 `serialVersionUID`，或类型是 Servlet 的请求响应对象 —— 这类是硬编码跳过的。
4. 字段所在类型是否自引用（如树形结构 `List<Node> children`）。这类结构只展开一层，再往下的同名引用字段会被丢弃。

## 注释写了但没有生效

最常见的是这四个原因：

1. **有 Swagger 注解抢占。** 字段上有 `@ApiModelProperty` / `@Schema`，或方法上有 `@ApiOperation` / `@Operation` 时，基础属性以注解为准，注释里的 `@hidden`、`@required`、描述都不生效。在注释里加一行 `@important` 可切回注释优先。
2. **tag 和说明文字写在了同一行。** tag 必须独占一行、写在行首，否则整行会被当成 tag 行解析，说明文字一起丢失。
3. **`@hidden` 后面跟了文字。** 值解析是 `Boolean.parseBoolean`，`@hidden 已废弃` 会得到 `false`，效果正好相反。写 `@hidden` 即可。
4. **参数位置写法不同。** 参数要用 `@param 参数名 hidden`，不是 `@param 参数名 @hidden`。

## 用了 Springdoc v3 注解，hidden / 描述不生效

`@Operation(hidden = true)` 和 `@Parameter(...)` 目前没有接入，只有 `summary`、`description` 会被读取。类描述用 `@Tag(name, description)`、字段用 `@Schema(description, hidden, ...)` 是支持的。

替代方案：改用 v2 注解（`@ApiOperation(hidden = true)`、`@ApiParam(hidden = true)`），或直接用注释的 `@hidden` / `@hiddenRequest`。

## JSON 示例值不符合预期

示例值由字段的 `@example`、TAG 和类型共同决定：

| 想要的 | 写法 |
| --- | --- |
| 固定值 | `@example 具体值` |
| 随机长字符串 | `@random` |
| UUID | `@guid` |
| 稳定的、每次生成都一样的值 | 配置 `default.notUsingRandom=true` |

字段没有任何描述时，默认就会随机生成示例值；有描述时默认是「描述 + 随机数字」。

## 日期示例格式不对

三处来源按顺序生效：字段注释的 `@date 格式`、`@JsonFormat(pattern)`、`@DateTimeFormat(pattern)`。

```java
/**
 * 创建时间
 * @date yyyy/MM/dd HH:mm:ss
 */
private Date createTime;
```

## 某个接口没有出现在文档里

1. RESTful 模式下只生成带 `@RequestMapping` / `@GetMapping` / `@PostMapping` / `@PutMapping` / `@DeleteMapping` 的方法，普通方法会被过滤。
2. 方法或它所在的类是否被 `@hidden` / `@ApiOperation(hidden = true)` / `@Api(hidden = true)` 标记。
3. Dubbo / Feign 接口要用 RPC 相关的菜单生成，用 RESTful 菜单会过滤掉。

## 某个类没有被批量导出

类的隐藏状态在批量导出时生效：类注释里的 `@hidden`、或 `@Api(hidden = true)`，会让整个类被跳过。逐个类确认一下。

## Postman 导出里没有响应示例

方法注释里写了 `@noResponse`。这是有意跳过响应示例的开关，去掉即可。

## 配置改了不生效

1. 确认文件名是 `docer-config.properties`，不是 `.yml`、`.yaml` 或 `docer-config.txt`。
2. 确认没有放错位置：项目根目录优先级最高，其次是同一 `src/` 目录下，再其次是项目里任意一个同名文件。
3. 值是标准 properties 格式 `key=value`，不要加引号、不要用 YAML 的 `key: value`。
4. Amp / OneApi 导出额外要求配置文件存在，并且 `amp.enable` / `oneApi.enable` 为 `true`。

配置在每次生成时重新读取，不需要重启 IDEA。

## 生成的 URL 不对

优先级是 `default.url` > `default.ip`。配了 `default.url` 时 `default.ip` 会失效，且 `default.url` 不要带结尾的 `/`。

## 想自定义文档模板

`docer.theme.method.<主题>` 换的是**插件 classpath 里**的模板（`template/ftl/<主题>/method-<值>.ftl`），不能指向项目里的文件。要改模板必须改插件源码并重新构建。如果你只是想让输出内容变化，优先考虑注释 tag 和配置项。
