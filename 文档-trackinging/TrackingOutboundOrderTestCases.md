# 尾程轨迹出库单测试用例

## 测试数据说明

根据 `trajectory-plan.md` 的测试数据：
- **主表**：8条记录（1001-1008），按paid_time降序
- **Detail表**：8条对应记录（2001-2008）
- **异常标签表**：4条记录（4001-4004）
- **轨迹明细表**：10条记录（3001-3010）

### 测试数据概览

| ID | 出库单号 | 跟踪号 | 仓库 | 渠道 | VC类型 | 付款时间 | 查询状态 | 物流状态 | 异常状态 | 异常标签 |
|---|---|---|---|---|---|---|---|---|---|---|
| 1001 | OUT-20260112-0001 | (空) | WH-US-01 | AMZ-SC | PREPAID | 2026-01-10 09:10:00 | 0未查询 | NULL | NULL | 无 |
| 1002 | OUT-20260112-0002 | FDX1000000002 | WH-US-01 | AMZ-SC | COLLECT | 2026-01-10 10:10:00 | 0未查询 | NULL | NULL | 无 |
| 1003 | OUT-20260112-0003 | FDX1000000003 | WH-US-02 | VC | DF | 2026-01-09 08:15:00 | 2已查询 | 查询不到 | NULL | 无 |
| 1004 | OUT-20260112-0004 | FDX1000000004 | WH-US-02 | AMZ-SC | PREPAID | 2026-01-08 08:05:00 | 2已查询 | 等待揽件 | 异常 | 超24H未上网 |
| 1005 | OUT-20260112-0005 | FDX1000000005 | WH-US-03 | AMZ-SC | PREPAID | 2026-01-05 09:10:00 | 2已查询 | 运输途中 | 异常 | 超7天未更新订单 |
| 1006 | OUT-20260112-0006 | FDX1000000006 | WH-US-03 | AMZ-SC | COLLECT | 2026-01-01 09:05:00 | 2已查询 | 派送中 | 异常 | 超96H未签收 |
| 1007 | OUT-20260112-0007 | FDX1000000007 | WH-US-04 | AMZ-SC | PREPAID | 2025-12-28 09:10:00 | 2已查询 | 投递失败 | 异常 | 地址有误 |
| 1008 | OUT-20260112-0008 | FDX1000000008 | WH-US-04 | VC | DF | 2025-12-20 09:05:00 | 2已查询 | 成功签收 | NULL | 无 |

---

## 一、分页查询测试用例

### 用例1：基础分页查询（无筛选条件）

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 5
}
```

**预计结果**：
- **总数**：8条
- **返回记录数**：5条
- **返回记录**（按paid_time降序）：
  1. 1001 - OUT-20260112-0001 (2026-01-10 09:10:00)
  2. 1002 - OUT-20260112-0002 (2026-01-10 10:10:00)
  3. 1003 - OUT-20260112-0003 (2026-01-09 08:15:00)
  4. 1004 - OUT-20260112-0004 (2026-01-08 08:05:00)
  5. 1005 - OUT-20260112-0005 (2026-01-05 09:10:00)

**验证点**：
- ✅ 按paid_time降序排序
- ✅ 分页正确（第1页，每页5条）
- ✅ 所有字段正确映射（主表+detail表+shop_name）

---

### 用例2：号码类型查询 - 跟踪号（单个）

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "numberType": "TRACKING_NUMBER",
  "numbers": ["FDX1000000005"]
}
```

**预计结果**：
- **总数**：1条
- **返回记录数**：1条
- **返回记录**：
  1. 1005 - OUT-20260112-0005, trackingNumber: FDX1000000005

**验证点**：
- ✅ 精确匹配跟踪号
- ✅ 只返回匹配的记录

---

### 用例3：号码类型查询 - 出库单号（批量，最多200条）

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "numberType": "OUTPUT_ORDER_CODE",
  "numbers": ["OUT-20260112-0004", "OUT-20260112-0005", "OUT-20260112-0006"]
}
```

**预计结果**：
- **总数**：3条
- **返回记录数**：3条
- **返回记录**（按paid_time降序）：
  1. 1004 - OUT-20260112-0004
  2. 1005 - OUT-20260112-0005
  3. 1006 - OUT-20260112-0006

**验证点**：
- ✅ 批量IN查询正确
- ✅ 排序正确

---

### 用例4：号码类型查询 - 文本输入（逗号分隔）

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "numberType": "PLATFORM_ORDER_CODE",
  "numbersText": "AMZ-PO-0001,AMZ-PO-0002,AMZ-PO-0003"
}
```

**预计结果**：
- **总数**：3条
- **返回记录数**：3条
- **返回记录**（按paid_time降序）：
  1. 1001 - platformOrderCode: AMZ-PO-0001
  2. 1002 - platformOrderCode: AMZ-PO-0002
  3. 1003 - platformOrderCode: AMZ-PO-0003

**验证点**：
- ✅ 文本拆分正确（逗号分隔）
- ✅ 去空格处理

---

### 用例5：号码类型有值但号码列表为空（不触发查询）

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "numberType": "TRACKING_NUMBER",
  "numbers": null,
  "numbersText": null
}
```

**预计结果**：
- **总数**：8条（所有记录，因为号码条件未触发）
- **返回记录数**：8条
- **说明**：numberType有值但numbers/numbersText为空，QueryAssembler不设置该查询条件

**验证点**：
- ✅ 不触发号码类型查询条件
- ✅ 返回所有记录

---

### 用例6：时间类型查询 - 付款时间范围

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "timeType": "PAID_TIME",
  "timeStart": "2026-01-08 00:00:00",
  "timeEnd": "2026-01-10 23:59:59"
}
```

**预计结果**：
- **总数**：4条
- **返回记录数**：4条
- **返回记录**（按paid_time降序）：
  1. 1001 - paid_time: 2026-01-10 09:10:00
  2. 1002 - paid_time: 2026-01-10 10:10:00
  3. 1003 - paid_time: 2026-01-09 08:15:00
  4. 1004 - paid_time: 2026-01-08 08:05:00

**验证点**：
- ✅ 时间富化：timeStart → 2026-01-08 00:00:00, timeEnd → 2026-01-10 23:59:59
- ✅ BETWEEN查询正确

---

### 用例7：时间类型查询 - 订单归属日期（DATE类型）

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "timeType": "ORDER_ASSIGN_DATE",
  "timeStart": "2026-01-05 00:00:00",
  "timeEnd": "2026-01-10 23:59:59"
}
```

**预计结果**：
- **总数**：5条
- **返回记录数**：5条
- **返回记录**（按paid_time降序）：
  1. 1001 - orderAssignDate: 2026-01-10
  2. 1002 - orderAssignDate: 2026-01-10
  3. 1003 - orderAssignDate: 2026-01-09
  4. 1004 - orderAssignDate: 2026-01-08
  5. 1005 - orderAssignDate: 2026-01-05

**验证点**：
- ✅ DATE类型处理正确（转为LocalDate）
- ✅ SQL中使用EXISTS子查询

---

### 用例8：时间类型有值但时间范围为空（不触发查询）

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "timeType": "PAID_TIME",
  "timeStart": null,
  "timeEnd": null
}
```

**预计结果**：
- **总数**：8条（所有记录，因为时间条件未触发）
- **返回记录数**：8条

**验证点**：
- ✅ 不触发时间类型查询条件
- ✅ 返回所有记录

---

### 用例9：模糊查询 - 仓库关键词

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "warehouseKeyword": "US-01"
}
```

**预计结果**：
- **总数**：2条
- **返回记录数**：2条
- **返回记录**：
  1. 1001 - warehouseCode: WH-US-01
  2. 1002 - warehouseCode: WH-US-01

**验证点**：
- ✅ LIKE模糊查询正确
- ✅ CONCAT拼接正确

---

### 用例10：批量IN查询 - 渠道编码

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "channelCodes": ["AMZ-SC", "VC"]
}
```

**预计结果**：
- **总数**：8条（所有记录都匹配）
- **返回记录数**：8条

**验证点**：
- ✅ 多选IN查询正确

---

### 用例11：单选查询 - VC类型

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "vcType": "PREPAID"
}
```

**预计结果**：
- **总数**：4条
- **返回记录数**：4条
- **返回记录**：
  1. 1001 - vcType: PREPAID
  2. 1004 - vcType: PREPAID
  3. 1005 - vcType: PREPAID
  4. 1007 - vcType: PREPAID

**验证点**：
- ✅ 单选精确匹配

---

### 用例12：查询轨迹标识 - 未查询（queriedFlag=0）

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "queriedFlag": 0
}
```

**预计结果**：
- **总数**：2条
- **返回记录数**：2条
- **返回记录**：
  1. 1001 - apiTypeCode: 0 (无跟踪号)
  2. 1002 - apiTypeCode: 0 (有跟踪号但未查询)

**验证点**：
- ✅ api_type = 0 或 IS NULL
- ✅ queried字段 = false

---

### 用例13：查询轨迹标识 - 已查询（queriedFlag=1）

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "queriedFlag": 1
}
```

**预计结果**：
- **总数**：6条
- **返回记录数**：6条
- **返回记录**（按paid_time降序）：
  1. 1003 - apiTypeCode: 2 (FedEx)
  2. 1004 - apiTypeCode: 2 (FedEx)
  3. 1005 - apiTypeCode: 2 (FedEx)
  4. 1006 - apiTypeCode: 2 (FedEx)
  5. 1007 - apiTypeCode: 2 (FedEx)
  6. 1008 - apiTypeCode: 2 (FedEx)

**验证点**：
- ✅ api_type != 0 AND IS NOT NULL
- ✅ queried字段 = true
- ✅ apiType枚举映射正确（2 → FEDEX）

---

### 用例14：异常标签查询 - 一级标签

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "exceptionLevel1List": ["签收超时"]
}
```

**预计结果**：
- **总数**：1条
- **返回记录数**：1条
- **返回记录**：
  1. 1006 - OUT-20260112-0006
     - abnormalLabels: [{"level1": "签收超时", "level2": "超96H未签收"}]
     - abnormalLabelText: "签收超时-超96H未签收"

**验证点**：
- ✅ 关联tracking_abnormal_label表查询
- ✅ 异常标签结构化填充
- ✅ abnormalLabelText拼接正确

---

### 用例15：异常标签查询 - 二级标签

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "exceptionLevel2List": ["超24H未上网", "超7天未更新订单"]
}
```

**预计结果**：
- **总数**：2条
- **返回记录数**：2条
- **返回记录**：
  1. 1004 - exceptionLevel2: "超24H未上网"
  2. 1005 - exceptionLevel2: "超7天未更新订单"

**验证点**：
- ✅ 二级标签查询正确

---

### 用例16：状态字段COALESCE验证

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "logisticsStatusList": ["运输途中"]
}
```

**预计结果**：
- **总数**：1条
- **返回记录数**：1条
- **返回记录**：
  1. 1005 - logisticsStatus: "运输途中" (来自logistics_sub_status或logistics_status)

**验证点**：
- ✅ COALESCE逻辑正确（优先子状态，无数据返回父状态）
- ✅ SQL中使用COALESCE函数

---

### 用例17：组合查询 - 多条件组合

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "timeType": "PAID_TIME",
  "timeStart": "2026-01-01 00:00:00",
  "timeEnd": "2026-01-10 23:59:59",
  "vcType": "PREPAID",
  "channelCodes": ["AMZ-SC"],
  "queriedFlag": 1
}
```

**预计结果**：
- **总数**：2条
- **返回记录数**：2条
- **返回记录**（按paid_time降序）：
  1. 1004 - PREPAID, AMZ-SC, 已查询
  2. 1005 - PREPAID, AMZ-SC, 已查询

**验证点**：
- ✅ 多条件AND组合查询
- ✅ 所有条件同时生效

---

### 用例18：分页边界测试 - 最后一页

**请求**：
```json
{
  "pageNo": 2,
  "pageSize": 5
}
```

**预计结果**：
- **总数**：8条
- **返回记录数**：3条
- **返回记录**（按paid_time降序）：
  1. 1006 - OUT-20260112-0006 (2026-01-01 09:05:00)
  2. 1007 - OUT-20260112-0007 (2025-12-28 09:10:00)
  3. 1008 - OUT-20260112-0008 (2025-12-20 09:05:00)

**验证点**：
- ✅ 分页计算正确（offset = 5, limit = 5）
- ✅ 最后一页数据正确

---

### 用例19：无数据查询

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "numberType": "TRACKING_NUMBER",
  "numbers": ["NOT_EXIST"]
}
```

**预计结果**：
- **总数**：0条
- **返回记录数**：0条
- **返回记录**：空数组

**验证点**：
- ✅ 空结果处理正确
- ✅ 分页对象total=0

---

### 用例20：异常标签填充验证

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "numberType": "OUTPUT_ORDER_CODE",
  "numbers": ["OUT-20260112-0004", "OUT-20260112-0005", "OUT-20260112-0006", "OUT-20260112-0007"]
}
```

**预计结果**：
- **总数**：4条
- **返回记录数**：4条
- **返回记录详情**：
  1. 1004 - OUT-20260112-0004
     - abnormalLabels: [{"level1": "可能异常", "level2": "超24H未上网"}]
     - abnormalLabelText: "可能异常-超24H未上网"
  2. 1005 - OUT-20260112-0005
     - abnormalLabels: [{"level1": "可能异常", "level2": "超7天未更新订单"}]
     - abnormalLabelText: "可能异常-超7天未更新订单"
  3. 1006 - OUT-20260112-0006
     - abnormalLabels: [{"level1": "签收超时", "level2": "超96H未签收"}]
     - abnormalLabelText: "签收超时-超96H未签收"
  4. 1007 - OUT-20260112-0007
     - abnormalLabels: [{"level1": "投递失败", "level2": "地址有误"}]
     - abnormalLabelText: "投递失败-地址有误"

**验证点**：
- ✅ 批量查询异常标签
- ✅ 按output_order_code分组填充
- ✅ abnormalLabelText拼接格式正确（level1-level2，用"; "分隔多个标签）

---

## 二、导出测试用例

### 用例21：导出 - 按筛选条件导出全部

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "timeType": "PAID_TIME",
  "timeStart": "2026-01-01 00:00:00",
  "timeEnd": "2026-01-10 23:59:59",
  "vcType": "PREPAID"
}
```

**预计结果**：
- **返回**：taskId (Long类型，用于轮询任务状态)
- **后台处理**：
  1. 查询所有符合条件的ID：1001, 1004, 1005, 1007 (4条)
  2. 分批查询详情（每批1000条）
  3. 填充异常标签
  4. 生成Excel文件
  5. 上传OSS
  6. 更新任务状态为COMPLETED

**验证点**：
- ✅ 返回taskId
- ✅ 异步处理不阻塞
- ✅ 导出数据与查询条件一致

---

### 用例22：导出 - 勾选导出（selectedIds）

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "selectedIds": [1001, 1003, 1005, 1008]
}
```

**预计结果**：
- **返回**：taskId
- **后台处理**：
  1. 直接使用selectedIds：1001, 1003, 1005, 1008 (4条)
  2. 分批查询详情
  3. 填充异常标签
  4. 生成Excel文件（包含4条记录）
  5. 上传OSS

**验证点**：
- ✅ selectedIds优先级高于筛选条件
- ✅ 导出指定ID的记录

---

### 用例23：导出 - 大数据量分批处理

**假设场景**：有5000条符合条件的记录

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "timeType": "PAID_TIME",
  "timeStart": "2025-01-01 00:00:00",
  "timeEnd": "2026-12-31 23:59:59"
}
```

**预计结果**：
- **返回**：taskId
- **后台处理**：
  1. 查询所有ID（5000条）
  2. 分批查询详情：
     - 第1批：ID 1-1000
     - 第2批：ID 1001-2000
     - 第3批：ID 2001-3000
     - 第4批：ID 3001-4000
     - 第5批：ID 4001-5000
  3. 每批填充异常标签
  4. 流式写入Excel（避免内存溢出）
  5. 上传OSS

**验证点**：
- ✅ 分批处理正确（每批1000条）
- ✅ 内存使用合理
- ✅ 任务状态更新正确

---

### 用例24：导出 - 空数据导出

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "numberType": "TRACKING_NUMBER",
  "numbers": ["NOT_EXIST"]
}
```

**预计结果**：
- **返回**：taskId
- **后台处理**：
  1. 查询ID列表：空
  2. 生成空Excel文件
  3. 上传OSS
  4. 任务状态：COMPLETED

**验证点**：
- ✅ 空数据也能正常导出
- ✅ Excel文件包含表头但无数据行

---

## 三、边界和异常测试用例

### 用例25：批量单号超过200条限制

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "numberType": "TRACKING_NUMBER",
  "numbers": ["TN001", "TN002", ..., "TN201"]  // 201条
}
```

**预计结果**：
- **返回**：400 Bad Request
- **错误信息**：`批量单号最多200条，当前201条`

**验证点**：
- ✅ @Size(max=200) 校验生效
- ✅ 异常信息清晰

---

### 用例26：分页大小超过200限制

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 201
}
```

**预计结果**：
- **返回**：400 Bad Request
- **错误信息**：`分页大小不能超过200`

**验证点**：
- ✅ @Max(200) 校验生效

---

### 用例27：时间范围验证 - 开始时间晚于结束时间

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "timeType": "PAID_TIME",
  "timeStart": "2026-01-10 00:00:00",
  "timeEnd": "2026-01-01 23:59:59"
}
```

**预计结果**：
- **返回**：正常查询（时间富化后，start > end，SQL会返回0条）
- **或**：业务层校验返回错误（如果实现）

**验证点**：
- ✅ 时间富化处理正确
- ✅ SQL BETWEEN逻辑正确

---

## 四、性能测试用例

### 用例28：两阶段查询性能验证

**场景**：查询1000条记录

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 1000
}
```

**预计SQL执行**：
1. **阶段1**：`SELECT DISTINCT o.id FROM tracking_outbound_order o WHERE ... LIMIT 0, 1000` (快速，只查ID)
2. **阶段2**：`SELECT ... FROM tracking_outbound_order o LEFT JOIN ... WHERE o.id IN (1001, 1002, ..., 2000)` (批量查询详情)

**验证点**：
- ✅ 阶段1查询快（只查主表ID）
- ✅ 阶段2一次性查询所有关联数据（避免N+1）
- ✅ 总查询时间 < 单次复杂JOIN查询

---

## 五、数据完整性验证

### 用例29：COALESCE状态字段验证

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "numberType": "OUTPUT_ORDER_CODE",
  "numbers": ["OUT-20260112-0005"]
}
```

**预计结果**：
- **返回记录**：1005
- **状态字段**：
  - logisticsStatus: "运输途中" (COALESCE(d.logistics_sub_status='干线运输', d.logistics_status='运输途中') → 优先返回"干线运输"，但SQL中COALESCE会返回子状态)
  - abnormalStatus: "异常" (COALESCE(d.abnormal_sub_status='物流停滞', d.abnormal_status='异常') → 优先返回"物流停滞")

**验证点**：
- ✅ COALESCE逻辑正确
- ✅ 子状态优先，无子状态返回父状态

---

### 用例30：shop_name关联查询验证

**请求**：
```json
{
  "pageNo": 1,
  "pageSize": 20,
  "shopCodes": ["SHOP-US-01"]
}
```

**预计结果**：
- **返回记录**：1001, 1002
- **shopName字段**：从base_channel_shop表关联查询

**验证点**：
- ✅ LEFT JOIN base_channel_shop正确
- ✅ shop_name字段填充正确

---

## 六、测试数据映射表

### 主表数据映射

| ID | output_order_code | tracking_number | warehouse_code | platform_order_code | business_order_code | shop_code | channel_code | vc_type | paid_time |
|---|---|---|---|---|---|---|---|---|---|
| 1001 | OUT-20260112-0001 | (空) | WH-US-01 | AMZ-PO-0001 | BIZ-0001 | SHOP-US-01 | AMZ-SC | PREPAID | 2026-01-10 09:10:00 |
| 1002 | OUT-20260112-0002 | FDX1000000002 | WH-US-01 | AMZ-PO-0002 | BIZ-0002 | SHOP-US-01 | AMZ-SC | COLLECT | 2026-01-10 10:10:00 |
| 1003 | OUT-20260112-0003 | FDX1000000003 | WH-US-02 | AMZ-PO-0003 | BIZ-0003 | SHOP-US-02 | VC | DF | 2026-01-09 08:15:00 |
| 1004 | OUT-20260112-0004 | FDX1000000004 | WH-US-02 | AMZ-PO-0004 | BIZ-0004 | SHOP-US-02 | AMZ-SC | PREPAID | 2026-01-08 08:05:00 |
| 1005 | OUT-20260112-0005 | FDX1000000005 | WH-US-03 | AMZ-PO-0005 | BIZ-0005 | SHOP-US-03 | AMZ-SC | PREPAID | 2026-01-05 09:10:00 |
| 1006 | OUT-20260112-0006 | FDX1000000006 | WH-US-03 | AMZ-PO-0006 | BIZ-0006 | SHOP-US-03 | AMZ-SC | COLLECT | 2026-01-01 09:05:00 |
| 1007 | OUT-20260112-0007 | FDX1000000007 | WH-US-04 | AMZ-PO-0007 | BIZ-0007 | SHOP-US-04 | AMZ-SC | PREPAID | 2025-12-28 09:10:00 |
| 1008 | OUT-20260112-0008 | FDX1000000008 | WH-US-04 | AMZ-PO-0008 | BIZ-0008 | SHOP-US-04 | VC | DF | 2025-12-20 09:05:00 |

### Detail表数据映射

| detail_id | order_id | order_assign_date | online_time | sign_time | logistics_status | logistics_sub_status | abnormal_status | abnormal_sub_status | api_type |
|---|---|---|---|---|---|---|---|---|---|
| 2001 | 1001 | 2026-01-10 | NULL | NULL | NULL | NULL | NULL | NULL | 0 |
| 2002 | 1002 | 2026-01-10 | NULL | NULL | NULL | NULL | NULL | NULL | 0 |
| 2003 | 1003 | 2026-01-09 | 2026-01-09 20:00:00 | NULL | 查询不到 | NULL | NULL | NULL | 2 |
| 2004 | 1004 | 2026-01-08 | NULL | NULL | 等待揽件 | NULL | 异常 | 上网超时 | 2 |
| 2005 | 1005 | 2026-01-05 | 2026-01-05 22:00:00 | NULL | 运输途中 | 干线运输 | 异常 | 物流停滞 | 2 |
| 2006 | 1006 | 2026-01-01 | 2026-01-02 08:00:00 | NULL | 派送中 | 派送至末端网点 | 异常 | 超96H未签收 | 2 |
| 2007 | 1007 | 2025-12-28 | 2025-12-29 08:00:00 | NULL | 投递失败 | 地址有误 | 异常 | 未按平台要求送达 | 2 |
| 2008 | 1008 | 2025-12-20 | 2025-12-21 09:00:00 | 2025-12-23 15:00:00 | 成功签收 | 已签收 | NULL | NULL | 2 |

### 异常标签数据映射

| label_id | outbound_order_code | exception_flag_level1 | exception_flag_level2 |
|---|---|---|---|
| 4001 | OUT-20260112-0004 | 可能异常 | 超24H未上网 |
| 4002 | OUT-20260112-0005 | 可能异常 | 超7天未更新订单 |
| 4003 | OUT-20260112-0006 | 签收超时 | 超96H未签收 |
| 4004 | OUT-20260112-0007 | 投递失败 | 地址有误 |

---

## 七、测试执行建议

### 1. 单元测试
- 测试 `TrackingOutboundOrderQueryAssembler` 的时间富化、号码解析逻辑
- 测试 `TrackingOutboundOrderEnrichmentService` 的异常标签填充逻辑

### 2. 集成测试
- 使用测试数据执行Mapper查询
- 验证两阶段查询性能
- 验证SQL执行计划

### 3. 接口测试
- 使用Postman/API测试工具执行上述用例
- 验证返回数据结构
- 验证分页、排序、筛选逻辑

### 4. 导出测试
- 验证异步任务创建
- 验证任务状态流转
- 验证Excel文件生成和OSS上传

---

## 八、预期性能指标

### 查询性能
- **阶段1（ID查询）**：< 100ms（只查主表ID）
- **阶段2（详情查询）**：< 200ms（批量查询1000条）
- **异常标签填充**：< 50ms（批量查询）
- **总分页查询**：< 500ms（包含所有处理）

### 导出性能
- **ID查询**：< 200ms（查询所有ID）
- **分批详情查询**：每批 < 300ms
- **Excel生成**：1000条 < 2s
- **OSS上传**：< 3s

---

## 九、注意事项

1. **时间富化**：所有时间范围查询都会自动富化为00:00:00-23:59:59
2. **号码/时间条件**：如果只有类型没有值，不触发查询条件
3. **COALESCE状态**：优先返回子状态，无数据返回父状态
4. **异常标签**：批量查询后按output_order_code分组填充
5. **排序**：固定按paid_time DESC排序
6. **分页**：offset = (pageNo - 1) * pageSize

