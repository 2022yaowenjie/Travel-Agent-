# 高德地图路线与天气接入

## 申请Key

1. 登录高德开放平台控制台：https://console.amap.com/；
2. 创建应用；
3. 添加Key时，服务平台选择“Web服务”；
4. 将Key填入被Git忽略的 `src/main/resources/application-local.yml`。

官方说明：https://lbs.amap.com/api/webservice/create-project-and-key

## 填写本地配置

```yaml
travel:
  weather:
    mode: amap
  route:
    mode: amap

amap:
  key: 你的高德Web服务Key
```

路线和天气共用这一把Web服务Key。不要把Key放进前端、Git仓库或返回给DeepSeek。

## 调用流程

```text
美团旅行 Skill 推荐候选景点
  -> 高德POI搜索确认名称、POI ID、地址、经纬度
  -> 高德路径规划2.0计算步行/驾车/公交/骑行路线
  -> DeepSeek根据距离与耗时安排每天顺序
```

天气流程：

```text
城市名称
  -> 高德行政区域查询获取adcode
  -> 高德天气接口查询短期预报
  -> 只保留用户旅行日期范围内的返回结果
```

## 使用的官方接口

- POI搜索：`GET /v3/place/text`；
- 行政区域查询：`GET /v3/config/district`；
- 天气预报：`GET /v3/weather/weatherInfo?extensions=all`；
- 步行：`GET /v5/direction/walking`；
- 驾车：`GET /v5/direction/driving`；
- 公交：`GET /v5/direction/transit/integrated`；
- 骑行：`GET /v5/direction/bicycling`。

官方文档：

- POI搜索：https://lbs.amap.com/api/webservice/guide/api/search/；
- 行政区域：https://lbs.amap.com/api/webservice/guide/api/district/；
- 天气：https://lbs.amap.com/api/webservice/guide/api/weatherinfo；
- 路径规划2.0：https://lbs.amap.com/api/webservice/guide/api/newroute。

## 注意事项

- 高德天气预报只返回当前可用的短期预报。旅行日期太远时，Tool会返回 `available=false`；
- 公交路线需要citycode，Provider会从POI或行政区域查询结果中自动获取；
- POI同名时当前课程版选择高德返回的第一项，因此调用时必须传城市；
- 路线距离和耗时用于安排日程，市内交通费用仍然不计入核心预算；
- Key缺失、额度不足、地点无法解析或网络失败时，Tool会明确返回不可用，不让模型编造数据。
