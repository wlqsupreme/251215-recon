package org.bsq.tms.fee.modules.warehouseOrder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.accrual.domain.dto.CarrierInfoDTO;
import org.bsq.tms.fee.modules.warehouseOrder.entity.WarehouseOrder;

import org.bsq.tms.fee.modules.accrual.domain.dto.IsaOrderDetailDTO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 仓库单据主表 Mapper 接口
 */
@Mapper
public interface WarehouseOrderMapper extends BaseMapper<WarehouseOrder> {

    /**
     * 批量插入或更新仓库单据（使用 ON DUPLICATE KEY UPDATE）
     * @param orderList 仓库单据列表
     * @return 影响行数
     */
    int insertOrUpdateBatch(@Param("orderList") List<WarehouseOrder> orderList);

    /**
     * 查询出入库数据用于费用计提
     *
     * <p>查询逻辑：
     * <ul>
     *   <li>关联 warehouse_order 和 warehouse_order_detail</li>
     *   <li>关联维表获取服务商、仓库、商品信息</li>
     *   <li>按计费日期和更新时间范围过滤</li>
     *   <li>支持按仓库过滤</li>
     * </ul>
     *
     * @param billingDate   计费日期
     * @param startTime     开始时间（最早计提时间）
     * @param endTime       结束时间（当前时间）
     * @param warehouseCode 仓库代码（可选）
     * @return 出入库数据列表
     */
    List<Map<String, Object>> queryOutboundDataForAccrual(
            @Param("billingDate") LocalDate billingDate,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("warehouseCode") String warehouseCode
    );

    /**
     * 查询指定日期的最早计提时间
     * 用于确定数据抽取的起始时间点
     *
     * @param billingDate 计费日期
     * @return 最早计提时间，如果当天没有计提记录则返回null
     */
    LocalDateTime getEarliestAccrualTime(@Param("billingDate") LocalDate billingDate);

    /**
     * 根据ISA号查询订单明细
     * 关联warehouse_order和warehouse_order_detail表，并关联维表获取商品信息
     * 
     * <p>返回字段包括：
     * <ul>
     *   <li>item - 产品编号</li>
     *   <li>overseasSku - 海外仓SKU</li>
     *   <li>quantity - 数量</li>
     *   <li>lengthCm/widthCm/heightCm - 长宽高(cm)</li>
     *   <li>volumeCbm - 体积(m³)</li>
     *   <li>weightKg - 重量(kg)</li>
     *   <li>isa - ISA单号</li>
     *   <li>businessCode - 业务单号</li>
     * </ul>
     *
     * @param isa ISA单号
     * @return ISA订单明细列表
     */
    List<IsaOrderDetailDTO> queryOrderDetailsByIsa(@Param("queryStr") String queryStr, @Param("queryType")Integer queryType);

    CarrierInfoDTO getSupplerInfoByWarehouseCode(@Param("warehouseCode")String warehouseCode);

    /**
     * 批量查询服务商 & 付款公司信息（按 storeCode 批量查询）
     *
     * @param warehouseCodes 仓库代码列表
     * @return 服务商信息列表（包含 warehouseCode）
     */
    List<CarrierInfoDTO> batchGetSupplerInfoByWarehouseCodes(@Param("warehouseCodes") List<String> warehouseCodes);

    /**
     * 统计符合条件的唯一订单数量（按 business_code 去重）
     *
     * @param billingDate   计费日期
     * @param startTime     开始时间
     * @param endTime       结束时间
     * @param warehouseCode 仓库代码（可选）
     * @return 唯一订单数量
     */
    int countDistinctBusinessOrders(
            @Param("billingDate") LocalDate billingDate,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("warehouseCode") String warehouseCode,
            @Param("businessCodeList") List<String> businessCodeList
    );

    /**
     * 分批查询出入库数据用于费用计提
     * 按 business_code 维度分页
     *
     * @param billingDate   计费日期
     * @param startTime     开始时间
     * @param endTime       结束时间
     * @param warehouseCode 仓库代码（可选）
     * @param offset        偏移量（从第几个订单开始）
     * @param limit         每批订单数量
     * @return 出入库数据列表（包含明细）
     */
    List<Map<String, Object>> queryOutboundDataForAccrualBatch(
            @Param("billingDate") LocalDate billingDate,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("warehouseCode") String warehouseCode,
            @Param("businessCodeList") List<String> businessCodeList,
            @Param("offset") int offset,
            @Param("limit") int limit
    );
}