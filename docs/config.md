# 配置项

## 一、配置文件

在项目的**任意目录**下新建 `docer-config.properties`（标准 properties 格式，`key=value`）。

查找优先级：

1. 项目根目录下的 `docer-config.properties`
2. 与当前操作文件处于同一个 `src/` 目录下的同名文件
3. 项目中搜索到的第一个同名文件

配置在每次生成文档时重新读取，改完重新生成即可生效，不需要重启 IDEA。

```properties
default.ip=127.0.0.1
dir.root=api-doc
```

配置项共 38 个，分五组。**以源码枚举为准**：`common/enums/PluginSettingEnum.java`。

## 二、通用

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `default.ip` | String | 无 | 接口地址里 IP 部分的默认值 |
| `default.url` | String | 无 | 给 URL 设置前缀，设置后 `default.ip` 失效；不包含结尾的 `/` |
| `default.notUsingRandom` | bool | `false` | 为 `true` 时示例值不使用随机数据，便于比对文档差异 |
| `dir.root` | String | `api-doc` | 生成文档的根目录，相对 IDEA 项目根目录 |
| `default.path.desktop` | String | 无 | 桌面路径的默认值，用于避免信息泄漏 |
| `default.path.download` | String | 无 | 下载路径的默认值 |
| `default.path.project` | String | 无 | 项目路径的默认值 |

后三个用于替换示例中的真实路径，避免把本机目录结构写进文档。

## 三、目录与模板（前缀类配置）

这三个是**前缀匹配**的配置，实际 key 由「前缀 + 模式或主题名」拼成。

### `dir.<模式>` —— 覆盖输出目录

覆盖 `dir.root` 下该导出模式的子目录，值为相对项目根目录的路径。不配置时默认是 `dir.root/<模式>`。

| 模式 | 对应操作 |
| --- | --- |
| `restful` | 按项目批量生成 RESTful 文档 |
| `rpc` | 按项目批量生成 Dubbo / Feign 文档 |
| `postman` | 批量导出 Postman |
| `html` | 批量导出 HTML 文档 |
| `amp` | 批量导出 Amp |
| `oneApi` | 批量导出 OneApi |

```properties
dir.root=api-doc
dir.restful=api-doc/restful
dir.html=api-doc/html
```

### `docer.theme.method.<主题>` / `docer.theme.field.<主题>` —— 换模板

替换 FreeMarker 模板。主题取值为 `restful` 或 `rpc`；插件会去 classpath 里找 `template/ftl/<主题>/method-<值>.ftl`（字段模板同理 `field-<值>.ftl`），找不到则回退到默认模板。

```properties
docer.theme.method.restful=custom
```

这条配置**面向插件开发者**：模板必须打包在插件的 resources 里，不能指向项目中的文件。想改模板要先改插件源码再重新构建。

## 四、Postman

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `postman.enable` | bool | `false` | 是否通过 Postman Open API 直接上传到账号下的 workspace |
| `postman.key` | String | 无 | Postman API key，见 <https://web.postman.co/settings/me/api-keys> |
| `postman.name` | String | 无 | 导出的文件名，同时也是 workspace 下的 Collection 名称 |
| `postman.override` | bool | `true` | 已存在同名 Collection 时是否覆盖全部内容 |

不配 `postman.enable` 时，Postman 导出只生成本地 json 文件，不联网。

## 五、Amp

Amp 导出需要配置文件存在（没有任何 `docer-config.properties` 时该导出会直接跳过），并且 `amp.enable=true`。

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `amp.enable` | bool | `false` | 是否启用 Amp 导出 |
| `amp.data.mode` | String | `list` | 示例数据的形态 |
| `amp.host.daily` | String | 空 | 日常环境 host |
| `amp.host.pre` | String | 空 | 预发环境 host |
| `amp.host.pro` | String | 空 | 生产环境 host |
| `amp.backendService.appName` | String | `xxx` | 后端服务名 |
| `amp.backendService.signKeyName` | String | `xxx` | 后端签名 key 名 |
| `amp.error.expression` | String | `code!=200` | 判断响应失败的表达式 |
| `amp.error.code` | String | `code` | 响应中错误码的字段名 |
| `amp.error.message` | String | `msg` | 响应中错误信息的字段名 |
| `amp.param.system` | String | 空 | 追加到请求中的 `system` 参数 |
| `amp.param.req` | String | 空 | 追加到请求中的 `formData` 参数 |
| `amp.param.host` | String | 空 | 追加到请求中的 `host` 参数 |

## 六、OneApi

同样需要配置文件存在且 `oneApi.enable=true`。

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `oneApi.enable` | bool | `false` | 是否启用 OneApi 导出 |
| `oneApi.noTag` | bool | `false` | 不打标签 |
| `oneApi.noMain` | bool | `false` | 不创建主目录 |
| `oneApi.projectCode` | String | 无 | 项目编码 |
| `oneApi.catalogId` | String | 无 | 目录 id |
| `oneApi.mode` | String | 空 | 为空或 `create` 时调用创建接口，其他值走更新接口 |
| `oneApi.createUrl` | String | 无 | 创建接口的地址 |
| `oneApi.updateUrl` | String | 无 | 更新接口的地址 |
| `oneApi.updateTagUrl` | String | 无 | 更新标签的地址 |
| `oneApi.param.req` | String | 空 | 追加到请求中的参数 |
| `oneApi.cookie` | String | 无 | 调用 OneApi 接口时的 Cookie，用于鉴权 |

`oneApi.cookie` 属于凭据，**不要提交到版本库**，建议放在本机忽略的文件里或临时填写。

## 七、完整示例

```properties
# 地址前缀
default.url=http://127.0.0.1:8080

# 输出目录
dir.root=api-doc
dir.restful=api-doc/restful
dir.html=api-doc/html

# 固定示例数据，便于比对
default.notUsingRandom=true

# Postman
postman.enable=false
postman.name=my-project
```
