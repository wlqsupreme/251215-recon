# 对账分页筛选规则说明

## 树状多选展开规则（适用于业务类型树、费用分类树）

数据源：`fee_accrual_fee_mapping_category`，`category_type`=`BIZ`/`FEE`，`status`=1，`is_deleted`=0。

展开逻辑（在 service 层完成，Mapper 仅做 IN）：
- 选中父节点：过滤集合包含【父自身 code + 该父的所有后代 code】。
- 选中子节点：过滤集合只包含【子自身 code】（不加入祖先）。
- 多个选中混合时去重。
- 保护：selectedCodes 上限 200，展开后上限 1000，超限抛参数异常。
- 若选中 code 不存在，记录警告并跳过，不阻塞查询。

分页 WHERE 拼装：
- 业务类型树：`(biz_type_level1 IN expanded OR biz_type_level2 IN expanded OR biz_type_level3 IN expanded)`
- 费用分类树：`(fee_category IN expanded OR fee_sub_category IN expanded OR fee_dimension IN expanded)`

## 其他说明
- `/recon/page` 仍使用字段白名单与批量 200 限制；日期开始需在近 6 个月内。新的树状展开仅改变传入集合，不改变 SQL 安全策略。

