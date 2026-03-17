package org.bsq.tms.fee.modules.base.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.base.domain.entity.SysDict;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 字典表 Service
 */
public interface ISysDictService extends IService<SysDict> {

    /**
     * 获取字典值集合（带Redis缓存）
     * @param dictCodes 字典code列表
     * @return Map<dictCode, Set<itemText>>
     */
    Map<String, Set<String>> getDictValuesMap(List<String> dictCodes);

    /**
     * 获取字典code到value的映射（带Redis缓存）
     * 用于将中文字典项转换为code
     * @param dictCodes 字典code列表
     * @return Map<dictCode, Map<itemText(中文), itemValue(code)>>
     */
    Map<String, Map<String, String>> getDictCodeToValueMap(List<String> dictCodes);

    /**
     * 获取字典code到value的映射（带Redis缓存）
     * 用于将中文字典项转换为code
     * @param dictCodes 字典code列表
     * @return Map<dictCode, Map<itemText(code), itemValue(中文)>>
     */
    Map<String, Map<String, String>> getDictTextMap(List<String> dictCodes);

    /**
     * 确保字典项存在，如果不存在则新增
     * <p>
     * 该方法会自动处理数据源切换到 jeecg-boot
     *
     * @param dictCode     字典code
     * @param feeItemMap   费用项映射 Map<feeItemCode, feeItemText>
     * @return 新增的字典项数量
     */
    int ensureDictItemsExist(String dictCode, Map<String, String> feeItemMap);

    Map<String, Set<String>> getDictCodesMap(List<String> dictCodes);
}

