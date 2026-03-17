package org.bsq.tms.fee.modules.pricecard.domain.dto;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.util.List;

@Data
@ChangeObject
public class PriceCardSaveCompareDTO {

    /**
     * 主键ID（编辑时必传）
     */
    private Long id;

    /**
     * 价卡名称
     */
    @ChangeField(name = "价卡名称", compare = true, order = 3)
    private String priceCardName;

    /**
     * 价卡类型：仓库价卡/TOB价卡
     */
    private String cardType;

    /**
     * 价卡版本号
     */
    @ChangeField(name = "价卡版本号", compare = true, order = 99)
    private String cardVersion;

    /**
     * 国家二字码
     */
    @ChangeField(name = "国家二字码", compare = true, order = 4)
    private String countryCode;

    /**
     * 币种
     */
    @ChangeField(name = "币种", compare = true, order = 5)
    private String currency;

    /**
     * 关联仓库/服务商ID列表
     */
    @ChangeField(name = "服务商列表", compare = true, order = 6)
    private List<WarehouseItemDTO> referenceIds;

    private Integer status;

    @ChangeField(name = "上传文件", display = true,htmlTag = "a-link",linkTextField = "originFileName", order = 1)
    private String ossFilePath;

    @ChangeField(name = "文件名称", htmlTag = "a-text", order = 2)
    private String originFileName;

    @Data
    @ChangeObject
    public static class WarehouseItemDTO {
        @ChangeField(name = "服务商ID", primaryKey = true, order = 1)
        private Long id;
        private String code;
        @ChangeField(name = "服务商名称", compare = true, order = 3)
        private String name;
    }
}
