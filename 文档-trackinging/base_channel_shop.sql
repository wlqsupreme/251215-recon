/*
 Navicat Premium Dump SQL

 Source Server         : 172.16.113.20_3306
 Source Server Type    : MySQL
 Source Server Version : 80040 (8.0.40)
 Source Host           : 172.16.113.20:3306
 Source Schema         : tms20260104

 Target Server Type    : MySQL
 Target Server Version : 80040 (8.0.40)
 File Encoding         : 65001

 Date: 25/01/2026 02:23:41
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for base_channel_shop
-- ----------------------------
DROP TABLE IF EXISTS `base_channel_shop`;
CREATE TABLE `base_channel_shop`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
  `channel_id` bigint(1) UNSIGNED ZEROFILL NULL DEFAULT NULL COMMENT '渠道id',
  `ns_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'ns店铺内部标识',
  `store_type` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '1' COMMENT '店铺类型（1：通用 2：其他平台）',
  `platform_id` bigint NULL DEFAULT 1 COMMENT '所属平台id',
  `platform_type` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '1' COMMENT '平台类型(1:亚马逊SC  2：Walmart 3:Newegg 4:Wayfair 5:贸易平台 6:亚马逊VC平台 17:Tiktok 18:Shein),对应oms.oms_platform的id',
  `platform_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'Amazon' COMMENT '平台名称',
  `registered_company` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '注册公司',
  `company` bigint NULL DEFAULT 23 COMMENT '所属公司id',
  `shop_no` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '店铺编号',
  `shop_name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '店铺名称',
  `station_id` bigint NULL DEFAULT NULL COMMENT '站点ID',
  `station` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '站点',
  `station_code` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '站点二字码',
  `marketplace` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '站点编码',
  `currency` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '币种',
  `vat_no` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '增值税编号',
  `eori` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'eori',
  `shop_radio` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '交易费比率',
  `seller_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'sellerId',
  `vc_seller_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'vc的销售SellerId',
  `secret_key` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '店铺密钥',
  `mws_token` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'MWS 授权令牌',
  `intranet_ip` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '内网IP',
  `time_zone` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '时区id',
  `approve_status` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '2' COMMENT '多渠道订单审批状态（1：开启 2：关闭）',
  `accredit_status` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '2' COMMENT '授权状态',
  `status` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '1' COMMENT '状态 1:已启用 2：已禁用',
  `merchant_code` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '商户编码',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '添加时间',
  `create_user` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `update_user` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更改人',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` int NOT NULL DEFAULT 0 COMMENT '删除 1 是,0 否',
  `create_by` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人id',
  `update_by` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更改人id',
  `shop_manager` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '店长',
  `shortened_form` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '刊登简称',
  `emp_number` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '工号',
  `user_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用户内部id',
  `account_type_id` int NULL DEFAULT NULL,
  `account_number` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `real_shop_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `shop_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '店铺代码',
  `channel_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '渠道code',
  `ec_user_account` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '易仓店铺名',
  `source_created_time` timestamp NULL DEFAULT NULL COMMENT '来源系统创建时间',
  `source_updated_time` timestamp NULL DEFAULT NULL COMMENT '来源系统更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `oms_channel_shop_marketplace_IDX`(`marketplace` ASC) USING BTREE,
  INDEX `oms_channel_shop_seller_id_IDX`(`seller_id` ASC) USING BTREE,
  INDEX `oms_channel_shop_station_id_IDX`(`station_id` ASC) USING BTREE,
  INDEX `oms_channel_shop_shop_code_IDX`(`shop_code` ASC) USING BTREE,
  INDEX `oms_channel_shop_channel_code_IDX`(`channel_code` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 898 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '店铺' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for base_shipping_method
-- ----------------------------
DROP TABLE IF EXISTS `base_shipping_method`;
CREATE TABLE `base_shipping_method`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `sm_id` int NOT NULL COMMENT '易仓运输方式ID',
  `sm_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '运输方式代码',
  `sm_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '运输方式名称',
  `sm_name_cn` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '运输方式中文名称',
  `sm_is_tracking` int NULL DEFAULT NULL COMMENT '是否可跟踪 ，1：是，0：否',
  `sm_code_clazz` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '运输方式代码分类',
  `sc_id` int NULL DEFAULT NULL COMMENT '易仓渠道Id',
  `sc_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '渠道代码',
  `sc_short_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '标签显示简码',
  `sc_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '渠道名称',
  `sc_name_en` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '渠道英文名称',
  `asp_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'API服务商产品代码',
  `sp_id` int NULL DEFAULT NULL COMMENT '易仓服务商ID',
  `carrier_id` bigint NOT NULL DEFAULT 0 COMMENT '承运商表主键-页面操作',
  `source_platform` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'EC' COMMENT '平台来源 EC,TMS,OMS,NS',
  `return_rate` decimal(5, 2) NULL DEFAULT 1.00 COMMENT '退货费用规则 (运费倍数）-页面操作',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态：-1已废弃,0不可用,1可用',
  `source_created_time` timestamp NULL DEFAULT NULL COMMENT '来源系统创建时间',
  `source_updated_time` timestamp NULL DEFAULT NULL COMMENT '来源系统更新时间',
  `created_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `updated_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT '删除标志（0=未删除，1=已删除）',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_sm_id`(`sm_id` ASC) USING BTREE,
  INDEX `idx_sp_id`(`sp_id` ASC) USING BTREE,
  INDEX `idx_sc_id`(`sc_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 309 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '渠道表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for base_warehouse
-- ----------------------------
DROP TABLE IF EXISTS `base_warehouse`;
CREATE TABLE `base_warehouse`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `refrence_id` int NOT NULL COMMENT '易仓仓库ID',
  `warehouse_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '仓库代码',
  `warehouse_desc` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '仓库名称',
  `warehouse_type` int NULL DEFAULT NULL COMMENT '仓库类型：0标准，1中转',
  `warehouse_status` int NULL DEFAULT NULL COMMENT '状态：-1已废弃,0不可用,1可用',
  `warehouse_virtual` int NULL DEFAULT NULL COMMENT '运营方式：0自营,1第三方',
  `warehouse_service` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '第三方仓储服务',
  `is_transfer` int NULL DEFAULT NULL COMMENT '是否需要头程（应用于库存成本是否包含头程费用）:0否,1是',
  `country_code` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '国家二字码',
  `country_id` int NULL DEFAULT NULL COMMENT '国家ID',
  `state` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '省份',
  `city` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '城市',
  `contacter` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系人',
  `company` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '公司名称',
  `phone_no` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '电话',
  `street_address1` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '地址1',
  `street_address2` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '地址2',
  `postcode` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮编',
  `street_number` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '门牌号',
  `warehouse_add_time` datetime NULL DEFAULT NULL COMMENT '添加时间',
  `warehouse_update_time` datetime NULL DEFAULT NULL COMMENT '最后更新时间',
  `source_platform` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'EC' COMMENT '平台来源 EC,TMS,OMS,NS',
  `created_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `updated_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `source_created_time` timestamp NULL DEFAULT NULL COMMENT '来源系统创建时间',
  `source_updated_time` timestamp NULL DEFAULT NULL COMMENT '来源系统更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT '删除标志（0=未删除，1=已删除）',
  `store_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'IMS仓库Code',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_refrence_id`(`refrence_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 130 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'TMS仓库表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for base_warehouse_time
-- ----------------------------
DROP TABLE IF EXISTS `base_warehouse_time`;
CREATE TABLE `base_warehouse_time`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `base_warehouse_id` bigint NOT NULL COMMENT '关联base_warehouse.id',
  `tz_winter` smallint NULL DEFAULT NULL COMMENT '冬令时小时偏移：加几H为正整数，减几H为负整数；NULL/0视为无偏移',
  `tz_summer` smallint NULL DEFAULT NULL COMMENT '夏令时小时偏移：加几H为正整数，减几H为负整数；NULL/0视为无偏移',
  `cutoff_time` varchar(5) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '截单时间(当地时间，HH:mm)，例如09:00/17:00；NULL表示未配置',
  `overtime_mask` tinyint UNSIGNED NOT NULL DEFAULT 0 COMMENT '加班日位图：0无 1周六 2周日 3周六+周日',
  `created_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `updated_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT '删除标志（0=未删除，1=已删除）',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_base_warehouse_id`(`base_warehouse_id` ASC) USING BTREE,
  INDEX `idx_updated_time`(`updated_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 50 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'TMS仓库扩展配置表(时间配置/加班配置)' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for tracking_abnormal_label
-- ----------------------------
DROP TABLE IF EXISTS `tracking_abnormal_label`;
CREATE TABLE `tracking_abnormal_label`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `tracking_outbound_order_id` bigint NOT NULL COMMENT '关联tracking_outbound_order.id',
  `exception_flag_level1` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '一级标签',
  `outbound_order_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '出库单编码(弃用)',
  `exception_flag_level2` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '二级标签',
  `trigger_time` datetime NOT NULL COMMENT '触发时间',
  `created_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `created_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `updated_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0/1',
  `rule_id` bigint NOT NULL DEFAULT 0 COMMENT '规则ID',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_order_label`(`exception_flag_level1` ASC, `exception_flag_level2` ASC, `rule_id` ASC, `tracking_outbound_order_id` ASC) USING BTREE,
  INDEX `idx_outbound_order_code`(`outbound_order_code` ASC) USING BTREE,
  INDEX `idx_label_type`(`exception_flag_level1` ASC) USING BTREE,
  INDEX `idx_tracking_outbound_order_id`(`tracking_outbound_order_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 13250 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '异常标签表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for tracking_logistics_track_detail
-- ----------------------------
DROP TABLE IF EXISTS `tracking_logistics_track_detail`;
CREATE TABLE `tracking_logistics_track_detail`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `tracking_outbound_order_id` bigint NOT NULL COMMENT '出库单主键ID',
  `tracking_number` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '跟踪号',
  `tracking_time_iso` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '轨迹时间ISO',
  `tracking_time_utc` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '轨迹时间UTC',
  `tracking_time` datetime NOT NULL COMMENT '轨迹时间',
  `tracking_description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '轨迹描述',
  `tracking_location` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '轨迹地点',
  `tracking_status_level1` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '轨迹状态',
  `tracking_status_level2` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '轨迹子状态',
  `api_type` tinyint NULL DEFAULT NULL COMMENT '数据来源(2:Fedex/1:17Track)',
  `created_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `created_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `updated_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0/1',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_outbound_order_code`(`tracking_outbound_order_id` ASC) USING BTREE,
  INDEX `idx_tracking_no`(`tracking_number` ASC) USING BTREE,
  INDEX `idx_track_time`(`tracking_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4010 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '物流轨迹明细表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for tracking_outbound_order
-- ----------------------------
DROP TABLE IF EXISTS `tracking_outbound_order`;
CREATE TABLE `tracking_outbound_order`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `output_order_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '出库单号',
  `tracking_number` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '跟踪号',
  `warehouse_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '仓库编码',
  `platform_order_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '平台订单号(参考号)',
  `business_order_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '海外仓单号/易仓单号',
  `shop_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '店铺编码',
  `channel_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '平台渠道(AMZ-sc, VC等)',
  `carrier_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '承运商名称',
  `shipping_method_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '运输方式编码',
  `shipping_method_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '运输方式名称',
  `is_multi_channel_order` tinyint NULL DEFAULT NULL COMMENT '是否多渠道单 0否 1是',
  `order_time` datetime NULL DEFAULT NULL COMMENT '下单时间',
  `paid_time` datetime NULL DEFAULT NULL COMMENT '付款时间',
  `verify_date` datetime NULL DEFAULT NULL COMMENT '审核完成时间',
  `outbound_time` datetime NULL DEFAULT NULL COMMENT '出库时间',
  `outbound_status` tinyint NULL DEFAULT 0 COMMENT '出库单状态 0 未发货 1 已出库 2已作废',
  `outbound_order_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '出库单类型',
  `vc_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'VC类型(PREPAID,COLLECT,DF)',
  `postal_code` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮编',
  `source_platform` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '数据来源 2:来自易仓,其余：来自oms',
  `source_id` bigint NULL DEFAULT NULL COMMENT '源数据ID',
  `created_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `created_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `updated_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0/1',
  `version` int NULL DEFAULT 0 COMMENT '版本号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_tracking_outbound_order`(`output_order_code` ASC, `shop_code` ASC) USING BTREE,
  INDEX `idx_tracking_no`(`tracking_number` ASC) USING BTREE,
  INDEX `idx_platform_order_code`(`platform_order_code` ASC) USING BTREE,
  INDEX `idx_business_order_code`(`business_order_code` ASC) USING BTREE,
  INDEX `idx_outbound_time`(`outbound_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 58644 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '出库单主表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for tracking_outbound_order_detail
-- ----------------------------
DROP TABLE IF EXISTS `tracking_outbound_order_detail`;
CREATE TABLE `tracking_outbound_order_detail` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tracking_outbound_order_id` bigint NOT NULL COMMENT '出库单主表ID',
  `output_order_code` varchar(50) NOT NULL COMMENT '出库单号',
  `tracking_number` varchar(500) DEFAULT NULL COMMENT '跟踪号',
  `order_assign_date` date DEFAULT NULL COMMENT '订单归属日期',
  `outbound_duration` decimal(10,1) DEFAULT NULL COMMENT '出库时长(H)',
  `online_time` datetime DEFAULT NULL COMMENT '上网时间',
  `online_duration` decimal(10,1) DEFAULT NULL COMMENT '上网时长(H)',
  `sign_time` datetime DEFAULT NULL COMMENT '签收时间',
  `sign_duration` decimal(10,1) DEFAULT NULL COMMENT '签收时长(H)',
  `estimate_arrival_time` datetime DEFAULT NULL COMMENT '预计到达时间',
  `tracking_last_update_time` datetime DEFAULT NULL COMMENT '物流轨迹最后更新时间',
  `archive_status` tinyint DEFAULT '0' COMMENT '归档状态 0-未归档 1-已归档',
  `logistics_status` varchar(50) DEFAULT NULL COMMENT '物流状态',
  `logistics_sub_status` varchar(50) DEFAULT NULL COMMENT '物流子状态',
  `abnormal_status` varchar(50) DEFAULT NULL COMMENT '异常状态',
  `abnormal_sub_status` varchar(50) DEFAULT NULL COMMENT '异常子状态',
  `api_type` tinyint DEFAULT '0' COMMENT '0 未查询 1： 17track,2： fedex',
  `created_by` varchar(128) DEFAULT NULL COMMENT '创建人',
  `created_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_by` varchar(128) DEFAULT NULL COMMENT '更新人',
  `note` varchar(500) DEFAULT NULL COMMENT '备注',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0/1',
  `updated_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `tracking_outbound_order_detail__udx` (`tracking_outbound_order_id`),
  KEY `idx_tracking_outbound_order_id` (`tracking_outbound_order_id`),
  KEY `idx_order_assign_date` (`order_assign_date`),
  KEY `idx_archive_status` (`archive_status`)
) ENGINE=InnoDB AUTO_INCREMENT=35862 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='出库单主表';

-- ----------------------------
-- Table structure for tracking_query_task
-- ----------------------------
DROP TABLE IF EXISTS `tracking_query_task`;
CREATE TABLE `tracking_query_task`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `outbound_order_id` bigint NOT NULL COMMENT '出库单ID',
  `tracking_no` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '跟踪号',
  `carrier_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '承运商编码',
  `task_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'PENDING' COMMENT '任务状态(PENDING,PROCESSING,SUCCESS,FAILED)',
  `query_source` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '查询源(Fedex/17Track)',
  `query_result` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '查询结果',
  `error_message` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '错误信息',
  `retry_count` int NULL DEFAULT 0 COMMENT '重试次数',
  `scheduled_time` datetime NULL DEFAULT NULL COMMENT '计划执行时间',
  `start_time` datetime NULL DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime NULL DEFAULT NULL COMMENT '结束时间',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_tracking_no`(`tracking_no` ASC) USING BTREE,
  INDEX `idx_task_status`(`task_status` ASC) USING BTREE,
  INDEX `idx_scheduled_time`(`scheduled_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5006 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '轨迹查询任务表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for tracking_rule_condition
-- ----------------------------
DROP TABLE IF EXISTS `tracking_rule_condition`;
CREATE TABLE `tracking_rule_condition`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `rule_id` bigint NULL DEFAULT NULL COMMENT '预警规则主键',
  `event` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '事件(订单付款后、订单审核完成后)',
  `timeout_value` int NULL DEFAULT NULL COMMENT '超时时长值',
  `timeout_unit` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '时间单位(自然日、工作日)：CALENDAR_DAY/ WORKING_DAY',
  `tracking_status` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '轨迹现状(未签收、未上网)：NOT_DELIVERY/ NOT_ONLINE',
  `exception_flag_level1` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '一级异常标签(签收超时、上网超时)：DELIVERY_DELAY/ ONLINE_DELAY',
  `exception_flag_level2` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '二级异常标签(未按平台要求送达、超24小时未上网)',
  `order` int NULL DEFAULT NULL COMMENT '规则排序',
  `created_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `created_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `updated_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0/1',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_rule_id`(`rule_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 90 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '预警规则条件表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for tracking_warn_rule
-- ----------------------------
DROP TABLE IF EXISTS `tracking_warn_rule`;
CREATE TABLE `tracking_warn_rule`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `rule_name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '规则名称',
  `country` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '站点编码（可多选，间隔)',
  `output_order_source` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '出库单来源（可多选，间隔)',
  `channel_code` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '渠道编码（可多选，间隔)',
  `vc_type` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'VC类型（可多选，间隔；DF,COLLECT,PREPAID）',
  `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '启用状态 0禁用  1 启用',
  `created_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `created_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人',
  `updated_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0/1',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 43 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '预警规则表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for trajectory_api_log
-- ----------------------------
DROP TABLE IF EXISTS `trajectory_api_log`;
CREATE TABLE `trajectory_api_log`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `api_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '' COMMENT 'API类型：fedex、track17',
  `api_url` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '' COMMENT 'API请求地址',
  `post_method` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '' COMMENT '请求方式',
  `tracking_number` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '跟踪号',
  `business_code` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '业务单号，如果没有暂时不存',
  `param_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '请求参数，json格式',
  `response_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '响应数据，json格式',
  `created_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人',
  `created_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_by` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '修改人',
  `updated_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  `is_deleted` int NOT NULL DEFAULT 0 COMMENT '删除标志',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1000 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '轨迹API记录表' ROW_FORMAT = Dynamic;

SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------
-- Table structure for station_time_zone_offset
-- ----------------------------
DROP TABLE IF EXISTS `station_time_zone_offset`;  
CREATE TABLE `station_time_zone_offset` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `station` varchar(20) NOT NULL DEFAULT '' COMMENT '站点',
  `type` tinyint NOT NULL DEFAULT '0' COMMENT '时差类型 1冬令时 2夏令时',
  `st` decimal(4,1) NOT NULL COMMENT '冬令时时差',
  `dst` decimal(4,1) NOT NULL COMMENT '夏令时时差',
  `created_by` varchar(255) DEFAULT 'system',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_by` varchar(255) DEFAULT 'system',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=21 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站点时差表';