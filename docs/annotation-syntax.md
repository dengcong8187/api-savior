# 注释与注解语法

Api Savior 从两类来源取信息：**Javadoc 注释**和**注解**（Swagger、Spring、校验注解）。两者写法不同但效果一致，可以任选其一，也可以混用 —— 混用时的优先级见第一节。

## 一、优先级规则

每个元素（类 / 方法 / 参数 / 字段）**独立判定**来源：

| 元素 | 出现以下注解时走注解 | 否则走注释 |
| --- | --- | --- |
| 类 | `@ApiModel`、`@Api`、`@Tag` | javadoc |
| 方法 | `@ApiOperation`、`@Operation` | javadoc |
| 字段 | `@ApiModelProperty`、`@Schema` | javadoc |
| 参数 | `@ApiParam` | 方法的 `@param` 行 |

判定细节：

- 走注解时，注释里的**扩展 tag**（`@hiddenRequest`、`@noResponse`、`@random` 等）依然生效并会被合并；但**基础属性**（描述、`hidden`、`required`、`example`）以注解为准。
- 想让某个元素强制以注释为准，在它的注释里加一行 `@important`。
- 参数的信息来自方法注释的 `@param` 行，不是参数自身位置的注释。

> 源码：`common/resolver/comment/AbstractAnnotationHolder.java` 的 `getCommentInfo()`。

## 二、基础 tag

`@` 和 `#` **完全等价** —— 解析时只去掉首字符，所以 `@hidden` 与 `#hidden` 效果相同。下文统一写 `@`。

| tag | 可用位置 | 示例 | 作用 |
| --- | --- | --- | --- |
| 说明文字（不带 tag 的行） | 类、方法、字段 | `用户手机号` | 字段含义 / 接口名称 / 类名称；方法注释的**首行**作标题，其余行放在标题下方的引用块里 |
| `@required` | 字段、参数 | `@required` 或 `@required false` | 是否必填 |
| `@example` | 字段、参数 | `@example 13800000000` | 示例值 |
| `@notes` | 类、方法、字段 | `@notes 仅支持大陆手机号` | 追加到「更多说明」列 |
| `@hidden` | 类、方法、字段 | `@hidden` | 不输出，详见第五节 |
| `@important` | 类、方法、字段 | `@important` | 声明「以注释为准」，压过注解 |

### tag 行与正文行的区分

只有**行首**的 `@` 或 `#` 才算 tag，`@` 出现在行中间时属于正文，不会被当作 tag 丢弃：

- `@param`、`@return`、`@author`、`@date`、`@see`、`@since` 等标准 javadoc tag 行不参与生成，直接忽略（参数信息取自 `@param 参数名 说明`，见下）
- 正文行里出现的行内 javadoc tag 会被转成可读文本，不会丢掉整行

### 行内 javadoc tag

正文里的行内 tag 会转成 Markdown，`Markdown` / `HTML` 文档中渲染为行内代码：

| 写法 | Markdown 文档 | HTML 文档 |
| --- | --- | --- |
| `幂等登记 {@code assign_type=2}` | 幂等登记 `` `assign_type=2` `` | 幂等登记 `` <code>assign_type=2</code> `` |
| `{@literal <T>}` | `` `<T>` `` | `` <code><T></code> `` |
| `{@link com.foo.Bar}` | Bar | Bar |
| `{@link #save 保存逻辑}` | 保存逻辑 | 保存逻辑 |
| `{@value com.foo.Bar#MAX}` | com.foo.Bar#MAX | com.foo.Bar#MAX |

`<p>` / `</p>` 段落标记会转成空格 —— 文档本身按行分段，不会输出 `<p>` 标签，也不会让两段文字粘连。

导出 Postman、Amp、OneApi 以及 JSON 示例值时，行内代码标记会被去掉，输出纯文本（如 `assign_type=2`），不会出现反引号。

## 三、扩展 tag

### 方法

| tag | 值 | 作用 |
| --- | --- | --- |
| `@hiddenRequest` | 字段路径，逗号分隔 | 只在入参中隐藏指定字段 |
| `@onlyRequest` | 字段路径，逗号分隔 | 入参只保留指定字段（白名单） |
| `@hiddenResponse` | 字段路径，逗号分隔 | 只在出参中隐藏指定字段 |
| `@onlyResponse` | 字段路径，逗号分隔 | 出参只保留指定字段（白名单） |
| `@code` | `@code 200 成功` | 接口响应码及说明 |
| `@noResponse` | 无 | 导出 Postman 时不带响应示例 |
| `@ActionName` | 名称 | Amp / OneApi 导出的动作名 |
| `@Rw` | `read` / `write` | Amp 导出的读写类型，默认 `read` |
| `@DataSize` | 数字 | OneApi 导出的数据量，默认 `2` |
| `@currentTag` | 标签名 | OneApi 导出的分组，默认 `default` |

### 字段

| tag | 值 | 作用 |
| --- | --- | --- |
| `@random` | 无 | 示例值随机生成长字符串（默认是「字段描述 + 随机数字」） |
| `@guid` | 无 | 示例值生成大写 UUID |
| `@date` | 日期格式 | 日期类型示例值的格式，如 `@date yyyy/MM/dd` |
| `@json` | 日期格式 | 同 `@date`，对应 `@JsonFormat(pattern)` 的注释写法 |
| `@AmpField` | key 名 | Amp / OneApi 导出时替换字段 key |
| `@AmpDefault` | 值 | Amp 导出时的默认值 |
| `@mock-val` | mock 值 | OneApi 导出的 mock 值 |
| `@mock-key` | key 名 | OneApi 导出时替换 key |

### 类与包

| tag | 位置 | 作用 |
| --- | --- | --- |
| `@module` | 类注释、`package-info.java` | 批量导出时该模块的子目录名（默认取最后两级包名） |
| `@tags` | 类注释 | 输出文件名 / 目录名，优先级高于类描述 |
| `@description` | 类注释 | 等价于普通描述行 |
| `@AmpPid` | 类注释 | OneApi 导出的父目录 id |

## 四、注解支持矩阵

| 用途 | Swagger v2 | Swagger v3 / Springdoc |
| --- | --- | --- |
| 类描述 | `@Api(description, tags)`、`@ApiModel(value)` | `@Tag(name, description)` |
| 类隐藏 | `@Api(hidden = true)` | 不支持 |
| 方法描述 | `@ApiOperation(value, notes)` | `@Operation(summary, description)` |
| 方法隐藏 | `@ApiOperation(hidden = true)` | **不支持** |
| 参数描述 / 必填 / 示例 / 隐藏 | `@ApiParam(value, required, example, hidden)` | **不支持** |
| 字段描述 / 必填 / 示例 / 隐藏 | `@ApiModelProperty(value, notes, required, example, hidden)` | `@Schema(description, required, example, hidden)` |
| 响应码 | `@ApiResponse(code, message)` | `@ApiResponse(responseCode, description)` |

Spring 与校验注解：

- `@RequestParam(name = "xxx")` 修改参数在文档中的名字；`required` 缺省或为 `true` 时标记必填
- `@JsonFormat(pattern)`、`@DateTimeFormat(pattern)` 影响日期示例值的格式
- `@NotNull`、`@NotEmpty`、`@NotBlank`（javax、jakarta、hibernate 三个包都识别）会把字段标记为必填，且优先于注释里的 `@required false`
- `@Size`、`@Length`、`@Min`、`@Max`、`@Range` 会往「更多说明」列追加最小长度 / 最大长度 / 最小值 / 最大值，不改变必填状态

## 五、隐藏与过滤

### 四类入口

| 位置 | 写法 | 效果 |
| --- | --- | --- |
| 字段 | `@ApiModelProperty(hidden = true)` | 文档表格、JSON 示例、Postman / Amp / OneApi 全部消失 |
| 字段 | `@Schema(hidden = true)` | 同上 |
| 字段 | 注释单独一行 `@hidden` | 同上 |
| 参数 | `@ApiParam(hidden = true)` | 该入参从表格和示例中消失 |
| 参数 | `@param 参数名 hidden` 或 `hidden=true` | 同上 |
| 方法 | `@ApiOperation(hidden = true)` | 整个接口不出现在文档中 |
| 方法 | 注释单独一行 `@hidden` | 同上，批量导出时也跳过 |
| 类 | 注释单独一行 `@hidden`、`@Api(hidden = true)` | 批量 HTML 导出、OneApi 导出时整个类被跳过 |
| 方法 | `@hiddenRequest` / `@hiddenResponse` / `@onlyRequest` / `@onlyResponse` | 只对某个接口的入参或出参生效，见下 |

类级隐藏**只在批量导出生效**，对单个方法生成文档时不检查类的隐藏状态。

### `@hiddenRequest` 的 key 规则

key 从 `@RequestBody` 参数的 POJO **内部**开始算，不含参数名本身；嵌套层用 `.` 连接。

```svg
<svg viewBox="0 0 680 310" xmlns="http://www.w3.org/2000/svg" font-family="-apple-system, 'PingFang SC', 'Microsoft YaHei', sans-serif">
  <defs>
    <marker id="arrow" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="6" markerHeight="6" orient="auto">
      <path d="M1 1 L9 5 L1 9" fill="none" stroke="#0969da" stroke-width="1"/>
    </marker>
  </defs>
  <text x="40" y="30" font-size="14" font-weight="500" fill="#1f2328">key 从 POJO 内部开始，逐层用 . 连接</text>

  <line x1="58" y1="100" x2="58" y2="252" stroke="#d0d7de" stroke-width="0.5"/>
  <line x1="58" y1="138" x2="70" y2="138" stroke="#d0d7de" stroke-width="0.5"/>
  <line x1="58" y1="198" x2="70" y2="198" stroke="#d0d7de" stroke-width="0.5"/>
  <line x1="58" y1="252" x2="95" y2="252" stroke="#d0d7de" stroke-width="0.5"/>

  <rect x="70" y="56" width="170" height="44" rx="8" fill="#f6f8fa" stroke="#d0d7de" stroke-width="0.5"/>
  <text x="155" y="78" font-size="13" fill="#1f2328" text-anchor="middle" dominant-baseline="central">QueryUserReq</text>

  <rect x="70" y="116" width="170" height="44" rx="8" fill="#f6f8fa" stroke="#d0d7de" stroke-width="0.5"/>
  <text x="155" y="138" font-size="13" fill="#1f2328" text-anchor="middle" dominant-baseline="central">String phone</text>

  <rect x="70" y="176" width="170" height="44" rx="8" fill="#f6f8fa" stroke="#d0d7de" stroke-width="0.5"/>
  <text x="155" y="198" font-size="13" fill="#1f2328" text-anchor="middle" dominant-baseline="central">Address address</text>

  <rect x="95" y="230" width="145" height="44" rx="8" fill="#f6f8fa" stroke="#d0d7de" stroke-width="0.5"/>
  <text x="167" y="252" font-size="13" fill="#1f2328" text-anchor="middle" dominant-baseline="central">String city</text>

  <line x1="240" y1="138" x2="392" y2="138" stroke="#0969da" stroke-width="1" marker-end="url(#arrow)"/>
  <line x1="240" y1="198" x2="392" y2="198" stroke="#0969da" stroke-width="1" marker-end="url(#arrow)"/>
  <line x1="240" y1="252" x2="392" y2="252" stroke="#0969da" stroke-width="1" marker-end="url(#arrow)"/>

  <rect x="400" y="123" width="180" height="30" rx="6" fill="#ddf4ff" stroke="#0969da" stroke-width="0.5"/>
  <text x="412" y="138" font-size="12" fill="#1f2328" font-family="ui-monospace, Menlo, monospace" dominant-baseline="central">phone</text>

  <rect x="400" y="183" width="180" height="30" rx="6" fill="#ddf4ff" stroke="#0969da" stroke-width="0.5"/>
  <text x="412" y="198" font-size="12" fill="#1f2328" font-family="ui-monospace, Menlo, monospace" dominant-baseline="central">address.city</text>

  <rect x="400" y="237" width="180" height="30" rx="6" fill="#ddf4ff" stroke="#0969da" stroke-width="0.5"/>
  <text x="412" y="252" font-size="12" fill="#1f2328" font-family="ui-monospace, Menlo, monospace" dominant-baseline="central">address.city</text>

  <text x="400" y="292" font-size="11" fill="#59636e">List / Map 不额外占一层，如 items.sku</text>
</svg>
```

补充规则：

- 多个 key 用逗号分隔，可写多行，会累加
- 白名单与黑名单互斥：同一作用域内只要配置了 `@hiddenRequest`，`@onlyRequest` 会被整体忽略（出参同理）
- 入参和出参的 key 分开配置，互不影响
- key **不含类名**，所以同名字段在多个 DTO 中出现时会被一起隐藏

## 六、已知限制与失效条件

这几条都会造成「写了没效果」，且不会报错：

1. **`@hidden` 后面不能跟任何文字。** 值解析走 `Boolean.parseBoolean`，非 `true` 的字符串一律得到 `false`。所以 `@hidden 已废弃` 等于**不隐藏**。
2. **tag 必须独占一行、写在行首。** 行内混写（如 `手机号 @hidden`）会让整行被当作 tag 行解析而丢失说明文字。
3. **字段上有 `@ApiModelProperty` 或 `@Schema` 时，注释里的 `@hidden` 被忽略。** 需要时加一行 `@important`。
4. **Springdoc v3 的部分属性未实现**：`@Operation(hidden = true)`、`@Parameter(...)` 均不生效，请改用 v2 注解或 `@hiddenRequest`。
5. **参数注释的写法不同**：是 `@param 参数名 hidden`（或 `hidden=true`），不是 `@param 参数名 @hidden`。
6. **自动跳过的字段**：`serialVersionUID`，以及 Servlet 请求响应类型，无需手动隐藏。

## 七、完整示例

```java
/**
 * 用户模块
 * @module user
 */
@RestController
@RequestMapping("/user")
public class UserController {

    /**
     * 查询用户详情
     * @param id 用户 id
     * @hiddenResponse data.idCard
     * @code 200 成功
     * @code 401 未登录
     */
    @GetMapping("/detail")
    public Result<UserVO> detail(@RequestParam(name = "id") Long id) {
        return null;
    }

    /**
     * 创建用户
     * @param req 创建参数
     * @noResponse
     */
    @PostMapping("/create")
    public Result<Long> create(@RequestBody UserCreateReq req) {
        return null;
    }
}

/**
 * 创建用户参数
 */
public class UserCreateReq {

    /**
     * 手机号
     * @required
     * @example 13800000000
     */
    private String phone;

    /**
     * 身份证号
     * @hidden
     */
    private String idCard;

    /**
     * 创建时间
     * @date yyyy/MM/dd HH:mm
     */
    private Date createTime;
}
```
