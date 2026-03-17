package org.bsq.tms.fee.modules.accrual.domain.dto;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.io.Serializable;


/**
 * 费用待计提/IMS原始数据导出 DTO
 * 对应模版表：【导出】IMS原始数据导出
 *
 * @author tms
 * @since 2025-12-10
 */

@Data
@ColumnWidth(15)
public class FeeWaitingAccrualExportDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "单据类型", index = 0)
    @ColumnWidth(20)
    private String orderType;

    @ExcelProperty(value = "业务类型", index = 1)
    @ColumnWidth(20)
    private String businessType;

    @ExcelProperty(value = "VC单据类型", index = 2)
    @ColumnWidth(15)
    private String vcType;

    @ExcelProperty(value = "是否易仓履约", index = 3)
    @ColumnWidth(15)
    private String isDeliveryByEc;

    @ExcelProperty(value = "国家", index = 4)
    @ColumnWidth(10)
    private String countryCode;

    @ExcelProperty(value = "仓库代码", index = 5)
    @ColumnWidth(15)
    private String warehouseCode;

    @ExcelProperty(value = "调入仓", index = 6)
    @ColumnWidth(15)
    private String destinationWarehouseCode;

    @ExcelProperty(value = "调拨类型", index = 7)
    @ColumnWidth(15)
    private String transferType;

    @ExcelProperty(value = "销售渠道", index = 8)
    @ColumnWidth(15)
    private String channelCode;

    @ExcelProperty(value = "计费时间", index = 9)
    @ColumnWidth(20)
    private String billingDate;

    @ExcelProperty(value = "店铺编码", index = 10)
    @ColumnWidth(20)
    private String shopCode;

    @ExcelProperty(value = "币种", index = 11)
    @ColumnWidth(10)
    private String currencyCode;

    @ExcelProperty(value = "关键业务单号", index = 12)
    @ColumnWidth(25)
    private String businessCode;

    @ExcelProperty(value = "海外仓单号", index = 13)
    @ColumnWidth(25)
    private String overseasOrderCode;

    @ExcelProperty(value = "平台订单号", index = 14)
    @ColumnWidth(25)
    private String platformOrderCode;

    @ExcelProperty(value = "跟踪号", index = 15)
    @ColumnWidth(25)
    private String trackingNumber;

    @ExcelProperty(value = "ARN号", index = 16)
    @ColumnWidth(20)
    private String arn;

    @ExcelProperty(value = "柜数", index = 17)
    @ColumnWidth(10)
    private Integer cabinetQuantity;

    @ExcelProperty(value = "柜型", index = 18)
    @ColumnWidth(15)
    private String cabinetType;

    @ExcelProperty(value = "物流服务商", index = 19)
    @ColumnWidth(20)
    private String logisticsSupplier;

    @ExcelProperty(value = "物流承运商", index = 20)
    @ColumnWidth(20)
    private String carrierCode;

    @ExcelProperty(value = "运输方式", index = 21)
    @ColumnWidth(20)
    private String shippingMethod;

    @ExcelProperty(value = "运输渠道", index = 22)
    @ColumnWidth(20)
    private String shippingChannel;

    @ExcelProperty(value = "预计提货时间", index = 23)
    @ColumnWidth(20)
    private String estimatedArrivalTime;

    @ExcelProperty(value = "客户付款时间", index = 24)
    @ColumnWidth(20)
    private String paidTime;

    @ExcelProperty(value = "海外仓出库时间", index = 25)
    @ColumnWidth(20)
    private String outboundTime;

    @ExcelProperty(value = "FC code", index = 26)
    @ColumnWidth(15)
    private String fcCode;

    @ExcelProperty(value = "海外仓SKU", index = 27)
    @ColumnWidth(20)
    private String overseasSku;

    @ExcelProperty(value = "item", index = 28)
    @ColumnWidth(20)
    private String item;

    @ExcelProperty(value = "数量", index = 29)
    @ColumnWidth(10)
    private Integer quantity;

    @ExcelProperty(value = "产品标", index = 30)
    @ColumnWidth(10)
    private Integer productLabel;

    @ExcelProperty(value = "外箱标", index = 31)
    @ColumnWidth(10)
    private Integer boxLabel;

    @ExcelProperty(value = "外箱数", index = 32)
    @ColumnWidth(10)
    private Integer boxQuantity;

    @ExcelProperty(value = "托盘标", index = 33)
    @ColumnWidth(10)
    private Integer palletLabel;

    @ExcelProperty(value = "托盘数", index = 34)
    @ColumnWidth(10)
    private Integer palletQuantity;

    @ExcelProperty(value = "超长托盘数", index = 35)
    @ColumnWidth(15)
    private Integer extraPalletQuantity;

    /**
     * 明细ID（用于游标分页，不导出到Excel）
     */
    @ExcelIgnore
    private Long detailId;
}
