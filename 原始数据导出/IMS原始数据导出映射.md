字段（**中英文复现**）映射到两张表：`warehouse_order`（主表）& `warehouse_order_detail`（明细表），并带上**对应数据库字段注释**（来自建表 SQL）。

> 说明：“**调拨类型** / `？`”在这两张表里**没有对应字段**，我在表里标注为“无对应字段（待扩展）”。

## 字段映射表（主表：warehouse_order）

| 中文字段    | 英文字段                     | 数据库表            | 字段名                        | 字段注释（DB COMMENT）                                                                            |
| ------- | ------------------------ | --------------- | -------------------------- | ------------------------------------------------------------------------------------------- |
| 单据类型    | orderType                | warehouse_order | order_type                 | 单据类型：TRANSFER-调拨单 INVENTORY_ADJUSTMENT-库存调整 SELF_DELIVERY-自发货订单 SELF_DELIVERY_RETURN-自发货退货单 |
| 业务类型    | businessType             | warehouse_order | business_type              | 业务类型：出库-OUT开头(OUT_O2P,OUT_O2O,OUT_SD_VCDF等) 入库-IN开头(IN_D2O,IN_O2O,IN_P2O等)                  |
| VC单据类型  | vcType                   | warehouse_order | vc_type                    | VC单据类型：PO/DF                                                                                |
| 是否易仓履约  | isDeliveryByEc           | warehouse_order | is_delivery_by_ec          | 是否易仓履约：是/否                                                                                  |
| 国家      | countryCode              | warehouse_order | country_code               | 国家二字代码，仓库对应国家                                                                               |
| 仓库代码    | warehouseCode            | warehouse_order | warehouse_code             | 仓库代码                                                                                        |
| 调入仓     | destinationWarehouseCode | warehouse_order | destination_warehouse_code | （建表未写 comment）                                                                              |
| 调拨类型    | ？                        | —               | —                          | **无对应字段（待扩展）**                                                                              |
| 销售渠道    | channelCode              | warehouse_order | channel_code               | 销售渠道                                                                                        |
| 计费时间    | billingDate              | warehouse_order | billing_date               | 计费时间：1.调拨单海外仓入库-首次上架时间 2.调拨单海外仓出库-首次出库时间 3.库存调整单-海外仓实际出库时间 4.自发货订单-订单出库时间 5.自发货退货单-入库时间     |
| 店铺编码    | shopCode                 | warehouse_order | shop_code                  | 店铺编码（仅自发货订单&自发货退货单需要）                                                                       |
| 币种      | currencyCode             | warehouse_order | currency_code              | 币种（仅自发货订单&自发货退货单需要）                                                                         |
| 关键业务单号  | businessCode             | warehouse_order | business_code              | 关键业务单号：1.调拨单：海外仓出库BSQ出货清单号 海外仓入库:柜号 平台入库:shipmentId 2.自发货订单：BSQ出库单号                         |
| 海外仓单号   | overseasOrderCode        | warehouse_order | overseas_order_code        | 出库的对应海外仓的出库单号/入库对应海外仓的入库单号                                                                  |
| 平台订单号   | platformOrderCode        | warehouse_order | platform_order_code        | 平台订单号：1.调拨单-头程订舱号/平台补货shipmentID 2.自发货出库单中的平台单号 3.客服补发SH单号 4.退件原订单号                         |
| 跟踪号     | trackingNumber           | warehouse_order | tracking_number            | 跟踪号：1.一件代发&客服补发-单件跟踪号 2.B端发货&VC-PO-多个跟踪号用逗号分隔                                               |
| ARN号    | arn                      | warehouse_order | arn                        | ARN号                                                                                        |
| 柜数      | cabinetQuantity          | warehouse_order | cabinet_quantity           | 柜数                                                                                          |
| 柜型      | cabinetType              | warehouse_order | cabinet_type               | 柜型                                                                                          |
| 物流服务商   | logisticsSupplier        | warehouse_order | logistics_supplier         | 物流服务商                                                                                       |
| 物流承运商   | carrierCode              | warehouse_order | carrier_code               | 物流承运商                                                                                       |
| 运输方式    | shippingMethod           | warehouse_order | shipping_method            | 运输方式                                                                                        |
| 运输渠道    | shippingChannel          | warehouse_order | shipping_channel           | 运输渠道                                                                                        |
| 预计提货时间  | estimatedArrivelTime     | warehouse_order | estimated_arrivel_time     | 预计提货时间                                                                                      |
| 客户付款时间  | paidTime                 | warehouse_order | paid_time                  | 客户付款时间（仅自发货订单）                                                                              |
| 海外仓出库时间 | outboundTime             | warehouse_order | outbound_time              | 海外仓出库时间（仅自发货订单）                                                                             |
| FC code | fcCode                   | warehouse_order | fc_code                    | FC code                                                                                     |

## 字段映射表（明细表：warehouse_order_detail）

| 中文字段   | 英文字段                | 数据库表                   | 字段名                   | 字段注释（DB COMMENT） |
| ------ | ------------------- | ---------------------- | --------------------- | ---------------- |
| 海外仓SKU | overseasSku         | warehouse_order_detail | overseas_sku          | 海外仓SKU           |
| item   | item                | warehouse_order_detail | item                  | 产品编号（item）       |
| 数量     | quantity            | warehouse_order_detail | quantity              | 数量               |
| 产品标    | productLabel        | warehouse_order_detail | product_label         | 产品标              |
| 外箱标    | boxLabel            | warehouse_order_detail | box_label             | 外箱标              |
| 外箱数    | boxQuantity         | warehouse_order_detail | box_quantity          | 箱数               |
| 托盘标    | palletLabel         | warehouse_order_detail | pallet_label          | 托盘标              |
| 托盘数    | palletQuantity      | warehouse_order_detail | pallet_quantity       | 托盘数              |
| 超长托盘数  | extraPalletQuantity | warehouse_order_detail | extra_pallet_quantity | 超长托盘数            |

## 关键缺口：调拨类型（transferType）怎么落库？

* 在 `warehouse_order` / `warehouse_order_detail` **都没有调拨类型字段**。
* 如果你们业务上“调拨类型”是独立维度（如：普通调拨/补货调拨/退仓调拨等），建议：

  1. 在 `warehouse_order` 增加 `transfer_type`（varchar）并补充 comment；或
  2. 若它其实可由 `order_type=TRANSFER` + `business_type`（IN/OUT）推导，则可以不落库，靠规则计算。

（以上映射与字段注释均基于你贴的建表 SQL。）


原表sql：
/*
 Navicat Premium Dump SQL

 Source Server         : 172.16.113.20_3306
 Source Server Type    : MySQL
 Source Server Version : 80040 (8.0.40)
 Source Host           : 172.16.113.20:3306
 Source Schema         : tms

 Target Server Type    : MySQL
 Target Server Version : 80040 (8.0.40)
 File Encoding         : 65001

 Date: 23/12/2025 08:34:11
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for warehouse_order
-- ----------------------------
DROP TABLE IF EXISTS `warehouse_order`;
CREATE TABLE `warehouse_order`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `business_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '关键业务单号：1.调拨单：海外仓出库BSQ出货清单号 海外仓入库:柜号 平台入库:shipmentId 2.自发货订单：BSQ出库单号',
  `business_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '业务类型：出库-OUT开头(OUT_O2P,OUT_O2O,OUT_SD_VCDF等) 入库-IN开头(IN_D2O,IN_O2O,IN_P2O等)',
  `order_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '单据类型：TRANSFER-调拨单 INVENTORY_ADJUSTMENT-库存调整 SELF_DELIVERY-自发货订单 SELF_DELIVERY_RETURN-自发货退货单',
  `vc_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'VC单据类型：PO/DF',
  `is_delivery_by_ec` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '是否易仓履约：是/否',
  `country_code` varchar(2) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '国家二字代码，仓库对应国家',
  `warehouse_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '仓库代码',
  `channel_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '销售渠道',
  `isa` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'ISA号',
  `is_full_truck` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '是否整车',
  `billing_date` date NULL DEFAULT NULL COMMENT '计费时间：1.调拨单海外仓入库-首次上架时间 2.调拨单海外仓出库-首次出库时间 3.库存调整单-海外仓实际出库时间 4.自发货订单-订单出库时间 5.自发货退货单-入库时间',
  `shop_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '店铺编码（仅自发货订单&自发货退货单需要）',
  `currency_code` varchar(3) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '币种（仅自发货订单&自发货退货单需要）',
  `overseas_order_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '出库的对应海外仓的出库单号/入库对应海外仓的入库单号',
  `platform_order_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '平台订单号：1.调拨单-头程订舱号/平台补货shipmentID 2.自发货出库单中的平台单号 3.客服补发SH单号 4.退件原订单号',
  `tracking_number` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '跟踪号：1.一件代发&客服补发-单件跟踪号 2.B端发货&VC-PO-多个跟踪号用逗号分隔',
  `cabinet_quantity` int NULL DEFAULT NULL COMMENT '柜数',
  `cabinet_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '柜型',
  `carrier_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '物流承运商',
  `shipping_method` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '运输方式',
  `shipping_channel` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '运输渠道',
  `paid_time` datetime NULL DEFAULT NULL COMMENT '客户付款时间（仅自发货订单）',
  `outbound_time` datetime NULL DEFAULT NULL COMMENT '海外仓出库时间（仅自发货订单）',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `arn` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'ARN号',
  `logistics_supplier` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '物流服务商',
  `estimated_arrivel_time` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '预计提货时间',
  `fc_code` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'FC code',
  `destination_warehouse_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_business_code_type`(`business_code` ASC, `business_type` ASC, `warehouse_code` ASC) USING BTREE,
  INDEX `idx_billing_date`(`billing_date` ASC) USING BTREE,
  INDEX `idx_business_type`(`business_type` ASC) USING BTREE,
  INDEX `idx_order_type`(`order_type` ASC) USING BTREE,
  INDEX `idx_overseas_order_code`(`overseas_order_code` ASC) USING BTREE,
  INDEX `idx_warehouse_code`(`warehouse_code` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 730909 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '仓库单据主表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for warehouse_order_detail
-- ----------------------------
DROP TABLE IF EXISTS `warehouse_order_detail`;
CREATE TABLE `warehouse_order_detail`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_id` bigint NOT NULL COMMENT '关联主表ID',
  `business_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '关键业务单号(冗余)：同主表business_code',
  `business_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '业务类型(冗余)：同主表business_type',
  `overseas_sku` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '海外仓SKU',
  `item` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '产品编号（item）',
  `quantity` int NULL DEFAULT NULL COMMENT '数量',
  `product_label` int NULL DEFAULT NULL COMMENT '产品标',
  `box_label` int NULL DEFAULT NULL COMMENT '外箱标',
  `pallet_label` int NULL DEFAULT NULL COMMENT '托盘标',
  `pallet_quantity` int NULL DEFAULT NULL COMMENT '托盘数',
  `extra_pallet_quantity` int NULL DEFAULT NULL COMMENT '超长托盘数',
  `box_quantity` int NULL DEFAULT NULL COMMENT '箱数',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_sku_item_order`(`overseas_sku` ASC, `item` ASC, `order_id` ASC) USING BTREE,
  INDEX `idx_business_code_type`(`business_code` ASC, `business_type` ASC) USING BTREE,
  INDEX `idx_item`(`item` ASC) USING BTREE,
  INDEX `idx_order_id`(`order_id` ASC) USING BTREE,
  INDEX `idx_overseas_sku`(`overseas_sku` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 779989 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '仓库单据明细表' ROW_FORMAT = Dynamic;

SET FOREIGN_KEY_CHECKS = 1;
