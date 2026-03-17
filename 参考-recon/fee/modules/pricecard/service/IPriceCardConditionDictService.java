package org.bsq.tms.fee.modules.pricecard.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardConditionDict;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 价卡计费条件字典 Service 接口
 */
public interface IPriceCardConditionDictService extends IService<PriceCardConditionDict> {
    
    /**
     * 查询所有启用的计费条件字典列表（按排序字段排序）
     * @return 计费条件字典列表
     */
    List<PriceCardConditionDict> listAllEnabled();
    
    /**
     * 获取所有启用的计费条件code集合
     * @return 计费条件code集合
     */
    Set<String> getAllEnabledConditionCodes();
    
    /**
     * 根据计费条件code获取详情
     * @param conditionCode 条件code
     * @return 计费条件字典
     */
    PriceCardConditionDict getByConditionCode(String conditionCode);
    
    /**
     * 批量获取计费条件
     * @param conditionCodes 条件code列表
     * @return 计费条件字典列表
     */
    Map<String, List<PriceCardConditionDict>> listByConditionCodes(List<String> conditionCodes);
    
    /**
     * 获取中文名称到条件编码的映射
     * @return 中文名称到条件编码的映射
     */
    Map<String, String> getCnToCodeMap();
    
    /**
     * 根据条件名称（中文或code）获取计费条件配置
     * @param conditionName 条件名称（中文或code）
     * @return 计费条件字典
     */
    PriceCardConditionDict getConditionDictByName(String conditionName);
    
    /**
     * 清除所有相关缓存
     */
    void clearCache();
}
