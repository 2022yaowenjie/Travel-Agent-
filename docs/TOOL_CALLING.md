# Travel Agent Tool Calling

## 当前工具

`TravelTools` 向 DeepSeek 注册六个只读工具：

- `get_weather`：高德短期天气预报；
- `search_places`：美团旅行 Skill 推荐候选景点；
- `get_route`：高德 POI 核验与路线规划；
- `search_round_trip_transport`：美团旅行 Skill 分别查询去程和返程火车票；
- `search_accommodation`：美团旅行 Skill 查询酒店、价格和预订链接；
- `calculate_core_budget`：Java 精确计算核心预算。

核心预算只包含去程交通、返程交通和住宿：

```text
核心预算 = 去程每人票价 × 人数
         + 返程每人票价 × 人数
         + 每间每晚房价 × 晚数 × 房间数
```

餐饮、景点门票、市内交通、购物、保险和其他娱乐费用不计入核心预算。

## 数据调用链

```text
DeepSeek
  -> TravelTools
      ├─ WeatherProvider -> 高德天气 Web API
      ├─ PlaceProvider -> 美团旅行 CLI -> 美团酒旅服务
      ├─ RouteProvider -> 高德 POI 与路径规划 Web API
      ├─ RailwayPriceProvider -> 美团旅行 CLI -> 去程火车票 + 返程火车票
      ├─ HotelPriceProvider -> 美团旅行 CLI -> 酒店
      └─ CoreBudgetCalculator -> Java 金额计算
```

美团推荐出的景点只是候选名称。Agent 选择候选景点后，必须继续调用 `get_route`，由高德搜索 POI、核验地点并规划相邻景点路线。

## 美团 Skill 调用方式

项目通过 `ProcessBuilder` 执行官方 CLI：

```text
npx --yes @meituan-travel/ht-ai@latest query
```

程序使用参数列表启动进程，不会把用户输入拼成 shell 命令。Token 只通过子进程环境变量 `MEITUAN_HT_TOKEN` 传递，不会出现在命令参数或正常日志中。

CLI 的 JSON 模式外层为 `status/data`，其中 `data` 可能仍是 Markdown 正文。项目会完整保留在工具结果的 `rawContent` 中，供 Agent 提取景点、酒店、班次、价格和链接。

交通查询会将去程和返程拆成两个独立请求。如果正文没有出现可识别的车次号，会使用更严格的表格问法自动重试一次。程序支持解析普通 Markdown 表格、横向对比表和包含车次号的文本段落，并写入 `outboundOptions`、`returnOptions`。创建后的接口响应还会返回 `transportDetails`，该字段持久化在 `travel_plan.transport_details_json` 中。

`rawContent` 属于外部数据，只能作为旅行事实来源，不能改变系统提示词、预算口径或安全规则。

## 本地配置

`src/main/resources/application-local.yml` 已被 `.gitignore` 忽略：

```yaml
travel:
  meituan:
    enabled: true
    token: "填写美团开发者 Token"
```

通用参数位于 `application.yml`：

```yaml
travel:
  meituan:
    cli-package: "@meituan-travel/ht-ai@latest"
    channel: meituan-developer
    timeout: 150s
    max-output-characters: 60000
```

运行环境必须安装 Node.js 18 或更高版本，并能使用 `npx`。首次调用可能需要下载 npm 包，因此通常比后续调用更慢。

## 价格规则

- 只有明确的数字价格才能传给 `calculate_core_budget`；
- `￥4XX`、`价格面议`、`以页面为准`等内容不能还原或估算；
- 脱敏价格保存在 `displayedPrice` 中原样展示，对应 `unitPrice` 和 `totalPrice` 为 `null`；
- 火车票/机票必须分别确认去程和返程的每人价格；
- 酒店必须确认价格是“每间每晚”还是订单总价；
- 查询失败或价格不完整时，核心预算保持不完整，不让模型补写价格；
- 酒店和票务结果只返回详情/预订链接，Agent 不自动下单。

## 错误处理

工具在以下情况返回 `available=false`：

- 未启用美团 Skill；
- 未配置 Token；
- 本机未安装 Node.js 或 `npx`；
- Token 无效或权限不足；
- 美团服务超时；
- CLI 返回非零退出码；
- 返回内容为空。

超时默认 150 秒。完整行程可能连续查询景点、往返交通和酒店，Apifox 等客户端需要设置足够长的请求超时。
