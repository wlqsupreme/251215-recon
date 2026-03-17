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

 Date: 23/12/2025 09:35:57
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for fee_waiting_accrual_detail
-- ----------------------------
DROP TABLE IF EXISTS `fee_waiting_accrual_detail`;
CREATE TABLE `fee_waiting_accrual_detail`  (
  `detail_id` bigint NOT NULL AUTO_INCREMENT COMMENT '分摊明细ID',
  `accrual_id` bigint NOT NULL COMMENT '关联待计提ID',
  `task_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '任务ID',
  `source_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '来源 IMS/RENT/MANUAL',
  `source_doc_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '源业务单号/仓租批次',
  `source_detail_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '源明细标识',
  `billing_date` date NOT NULL COMMENT '计费时间',
  `country` varchar(8) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '国家',
  `pay_company` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '付款公司',
  `service_provider` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '服务商',
  `logistics_service_provider` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '物流服务商',
  `warehouse_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '仓库代码',
  `warehouse_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '仓库名称',
  `shop_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '店铺编码',
  `channel` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '销售渠道',
  `biz_type_level1` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '一级业务类型',
  `biz_type_level2` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '二级业务类型',
  `biz_type_level3` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '三级业务类型',
  `carrier` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '物流承运商',
  `transport_mode` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '运输方式',
  `system_outbound_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '系统出库单号',
  `overseas_order_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '海外仓订单号',
  `platform_order_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '平台订单号',
  `overseas_sku` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '海外仓SKU',
  `item_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'ITEM',
  `model` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'model',
  `quantity` int NULL DEFAULT NULL COMMENT '计提数量',
  `order_quantity` int NULL DEFAULT NULL COMMENT '订单数量',
  `rent_allocation_quantity` decimal(18, 6) NULL DEFAULT NULL COMMENT '库存分摊数量',
  `rent_age` int NULL DEFAULT NULL COMMENT '仓租库龄',
  `rent_age_bucket` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '库龄段',
  `volume_cbm` decimal(18, 4) NULL DEFAULT NULL COMMENT '体积(m3)',
  `weight_kg` decimal(18, 4) NULL DEFAULT NULL COMMENT '重量(kg)',
  `rate_standard` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '库内收费标准',
  `fee_type_level1` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '费用大类',
  `fee_type_level2` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '费用中类',
  `fee_type_level3` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '费用小类',
  `fee_dimension` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '费用计提最小维度',
  `unit_price` decimal(18, 6) NULL DEFAULT NULL COMMENT '费用单价',
  `amount` decimal(18, 6) NULL DEFAULT NULL COMMENT '费用金额',
  `transport_channel` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '物流渠道',
  `container_count` int NULL DEFAULT NULL COMMENT '柜数',
  `container_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '柜型',
  `tracking_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '物流运单号',
  `product_label` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '产品标',
  `outer_label` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '外箱标',
  `pallet_label` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '托盘标',
  `overlength_pallet_label` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '超长托盘标',
  `box_count` int NULL DEFAULT NULL COMMENT '箱数',
  `overseas_outbound_time` datetime NULL DEFAULT NULL COMMENT '海外仓出库时间',
  `payment_time` datetime NULL DEFAULT NULL COMMENT '付款的时间',
  `price_table_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '价卡ID',
  `price_version` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '价卡版本号',
  `calc_formula` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '计算公式描述',
  `currency` varchar(8) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '币种',
  `zone_code` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '分区',
  `data_version` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '源数据版本/批次',
  `receipt_time` datetime NULL DEFAULT NULL COMMENT '签收时间',
  `wms_created_time` datetime NULL DEFAULT NULL COMMENT 'wms创建时间',
  `created_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `created_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '修改人',
  `updated_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  `overseas_warehouse_no` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `issue_flag` tinyint NULL DEFAULT NULL COMMENT '异常标记 0正常 1异常',
  `issue_type` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '异常类型',
  `pallet_count` int NULL DEFAULT NULL COMMENT '托盘数',
  `extra_pallet_count` int NULL DEFAULT NULL COMMENT '超长托盘数',
  `sku_count` int NULL DEFAULT NULL COMMENT '海外仓sku种类数',
  `total_product_label` int NULL DEFAULT NULL COMMENT '产品标汇总',
  `total_outer_label` int NULL DEFAULT NULL COMMENT '外箱标汇总',
  `total_pallet_label` int NULL DEFAULT NULL COMMENT '托盘标汇总',
  `all_pallet_count` int NULL DEFAULT NULL COMMENT '全部托盘数汇总',
  PRIMARY KEY (`detail_id`) USING BTREE,
  UNIQUE INDEX `uk_detail`(`task_id` ASC, `source_type` ASC, `source_detail_id` ASC, `fee_dimension` ASC) USING BTREE,
  INDEX `idx_bd_wc`(`billing_date` ASC, `warehouse_code` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 129327 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '待计提明细表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for fee_waiting_accrual_snapshot
-- ----------------------------
DROP TABLE IF EXISTS `fee_waiting_accrual_snapshot`;
CREATE TABLE `fee_waiting_accrual_snapshot`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '计提快照ID',
  `source_id` bigint NULL DEFAULT NULL COMMENT '来源表ID',
  `task_id` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '任务ID',
  `billing_date` date NOT NULL COMMENT '计费日期',
  `business_code` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '业务单号',
  `business_type` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '业务类型',
  `warehouse_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '仓库编码',
  `biz_type_level1` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '一级业务类型',
  `biz_type_level2` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '二级业务类型',
  `biz_type_level3` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '三级业务类型',
  `status` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'PENDING' COMMENT '状态 SUCCESS/PENDING/FAILED',
  `total_amount` decimal(18, 4) NULL DEFAULT 0.0000 COMMENT '计提总金额',
  `currency` varchar(8) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '币种',
  `rule_version` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '价卡或规则版本号',
  `source_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '来源类型 IMS/RENT/MANUAL',
  `calc_time` datetime NULL DEFAULT NULL COMMENT '完成时间',
  `issue_flag` int NULL DEFAULT NULL COMMENT '异常标记 0正常 1异常',
  `issue_type` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '异常类型',
  `remark` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `created_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `created_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '修改人',
  `updated_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  `archive_status` tinyint NOT NULL DEFAULT 0 COMMENT '归档状态：0-正常, 1-待归档, 2-已归档',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 129162 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '待计提数据宽表主表' ROW_FORMAT = Dynamic;

SET FOREIGN_KEY_CHECKS = 1;
