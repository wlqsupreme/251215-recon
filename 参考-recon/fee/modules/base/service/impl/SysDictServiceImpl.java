package org.bsq.tms.fee.modules.base.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.base.service.ISysDictItemService;
import org.bsq.tms.fee.modules.base.domain.entity.SysDict;
import org.bsq.tms.fee.modules.base.domain.entity.SysDictItem;
import org.bsq.tms.fee.modules.base.mapper.SysDictMapper;
import org.bsq.tms.fee.modules.base.service.ISysDictService;
import org.jeecg.common.util.RedisUtil;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 字典表 Service 实现
 */
@Service
@DS("jeecg-boot")
@Slf4j
@Primary
public class SysDictServiceImpl extends ServiceImpl<SysDictMapper, SysDict> implements ISysDictService {

    @Resource
    private RedisUtil redisUtil;

    @Resource
    private ISysDictItemService sysDictItemService;

    private static final String DICT_VALUES_CACHE_KEY = "sys:dict:values:";
    private static final String DICT_CODES_CACHE_KEY = "sys:dict:codes:";
    private static final String DICT_CODE_TEXT_CACHE_KEY = "sys:dict:values:code_text_map";
    private static final String DICT_CODE_VALUE_MAP_CACHE_KEY = "sys:dict:code_value_map:";
    private static final int DICT_CACHE_EXPIRE_SECONDS = 3600; // 1小时

    /**
     * 批量获取字典值映射
     * <p>
     * 注意：使用 NOT_SUPPORTED 传播级别，暂停外部事务，确保可以切换数据源
     *
     * @param dictCodes 字典代码列表
     * @return 字典值映射 Map<dictCode, Set<itemText>>
     */
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public Map<String, Set<String>> getDictValuesMap(List<String> dictCodes) {
        if (dictCodes == null || dictCodes.isEmpty()) {
            return new HashMap<>();
        }

        try {
            // 手动推送数据源到 jeecg-boot，确保后续数据库操作使用正确的数据源
            DynamicDataSourceContextHolder.push("jeecg-boot");
            log.debug("数据源已切换至: jeecg-boot");

            // 生成缓存key
            String cacheKey = DICT_VALUES_CACHE_KEY + String.join(",", dictCodes);

            // 先从Redis获取
            Object cacheObj = redisUtil.get(cacheKey);
            if (cacheObj != null) {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Set<String>> cachedData = (Map<String, Set<String>>) cacheObj;
                    log.debug("从Redis获取字典值缓存成功，key: {}", cacheKey);
                    return cachedData;
                } catch (Exception e) {
                    log.warn("Redis缓存数据解析失败，将重新从数据库加载", e);
                }
            }

            // 缓存未命中，从数据库查询
            log.info("开始从数据库加载字典值，dictCodes: {}", dictCodes);
            Map<String, Set<String>> dictValuesMap = loadDictValuesFromDB(dictCodes, Boolean.FALSE);

            // 存入Redis缓存
            if (!dictValuesMap.isEmpty()) {
                redisUtil.set(cacheKey, dictValuesMap, DICT_CACHE_EXPIRE_SECONDS);
                log.info("字典值已缓存到Redis，key: {}, 字典数量: {}", cacheKey, dictValuesMap.size());
            }

            return dictValuesMap;
        } finally {
            // 清理数据源上下文
            DynamicDataSourceContextHolder.poll();
        }
    }

    /**
     * 批量获取字典code到value的映射
     * <p>
     * 注意：使用 NOT_SUPPORTED 传播级别，暂停外部事务，确保可以切换数据源
     *
     * @param dictCodes 字典代码列表
     * @return 字典code到value的映射 Map<dictCode, Map<itemText, itemValue>>
     */
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public Map<String, Map<String, String>> getDictCodeToValueMap(List<String> dictCodes) {
        if (dictCodes == null || dictCodes.isEmpty()) {
            return new HashMap<>();
        }

        try {
            // 手动推送数据源到 jeecg-boot，确保后续数据库操作使用正确的数据源
            DynamicDataSourceContextHolder.push("jeecg-boot");
            log.debug("数据源已切换至: jeecg-boot");

            // 生成缓存key
            String cacheKey = DICT_CODE_VALUE_MAP_CACHE_KEY + String.join(",", dictCodes);

            // 先从Redis获取
            Object cacheObj = redisUtil.get(cacheKey);
            if (cacheObj != null) {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Map<String, String>> cachedData = (Map<String, Map<String, String>>) cacheObj;
                    log.debug("从Redis获取字典code-value映射缓存成功，key: {}", cacheKey);
                    return cachedData;
                } catch (Exception e) {
                    log.warn("Redis缓存数据解析失败，将重新从数据库加载", e);
                }
            }

            // 缓存未命中，从数据库查询
            log.info("开始从数据库加载字典code-value映射，dictCodes: {}", dictCodes);
            Map<String, Map<String, String>> dictCodeToValueMap = loadDictCodeToValueMapFromDB(dictCodes, Boolean.FALSE);

            // 存入Redis缓存
            if (!dictCodeToValueMap.isEmpty()) {
                redisUtil.set(cacheKey, dictCodeToValueMap, DICT_CACHE_EXPIRE_SECONDS);
                log.info("字典code-value映射已缓存到Redis，key: {}, 字典数量: {}", cacheKey, dictCodeToValueMap.size());
            }

            return dictCodeToValueMap;
        } finally {
            // 清理数据源上下文
            DynamicDataSourceContextHolder.poll();
        }
    }

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public Map<String, Map<String, String>> getDictTextMap(List<String> dictCodes) {
        if (dictCodes == null || dictCodes.isEmpty()) {
            return new HashMap<>();
        }

        try {
            // 手动推送数据源到 jeecg-boot，确保后续数据库操作使用正确的数据源
            DynamicDataSourceContextHolder.push("jeecg-boot");
            log.debug("数据源已切换至: jeecg-boot");

            // 生成缓存key
            String cacheKey = DICT_CODE_TEXT_CACHE_KEY + String.join(",", dictCodes);

            // 先从Redis获取
            Object cacheObj = redisUtil.get(cacheKey);
            if (cacheObj != null) {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Map<String, String>> cachedData = (Map<String, Map<String, String>>) cacheObj;
                    log.debug("从Redis获取字典code-value映射缓存成功，key: {}", cacheKey);
                    return cachedData;
                } catch (Exception e) {
                    log.warn("Redis缓存数据解析失败，将重新从数据库加载", e);
                }
            }

            // 缓存未命中，从数据库查询
            log.info("开始从数据库加载字典code-value映射，dictCodes: {}", dictCodes);
            Map<String, Map<String, String>> dictCodeToValueMap = loadDictCodeToValueMapFromDB(dictCodes, Boolean.TRUE);

            // 存入Redis缓存
            if (!dictCodeToValueMap.isEmpty()) {
                redisUtil.set(cacheKey, dictCodeToValueMap, DICT_CACHE_EXPIRE_SECONDS);
                log.info("字典code-value映射已缓存到Redis，key: {}, 字典数量: {}", cacheKey, dictCodeToValueMap.size());
            }

            return dictCodeToValueMap;
        } finally {
            // 清理数据源上下文
            DynamicDataSourceContextHolder.poll();
        }
    }

    /**
     * 从数据库加载字典值
     */
    @DS("jeecg-boot")
    public Map<String, Set<String>> loadDictValuesFromDB(List<String> dictCodes, Boolean useReverse) {
        Map<String, Set<String>> dictValuesMap = new HashMap<>();

        // 1. 查询所有需要的SysDict
        List<SysDict> sysDicts = this.lambdaQuery()
                .in(SysDict::getDictCode, dictCodes)
                .list();

        if (sysDicts.isEmpty()) {
            log.warn("未查询到任何字典，dictCodes: {}", dictCodes);
            return dictValuesMap;
        }

        // 2. 获取所有dict_id
        List<String> dictIds = sysDicts.stream().map(SysDict::getId).collect(Collectors.toList());

        // 3. 查询所有SysDictItem
        List<SysDictItem> allDictItems = sysDictItemService.lambdaQuery()
                .in(SysDictItem::getDictId, dictIds)
                .list();

        // 4. 按dict_id分组
        Map<String, List<SysDictItem>> dictItemsMap = allDictItems.stream()
                .collect(Collectors.groupingBy(SysDictItem::getDictId));

        // 5. 构建dictCode -> Set<itemText>映射
        for (SysDict sysDict : sysDicts) {
            String dictCode = sysDict.getDictCode();
            String dictId = sysDict.getId();

            List<SysDictItem> items = dictItemsMap.get(dictId);
            if (items != null && !items.isEmpty()) {
                Set<String> values;
                if (useReverse) {
                    values = items.stream()
                            .map(SysDictItem::getItemValue)
                            .collect(Collectors.toSet());
                } else {
                    values = items.stream()
                            .map(SysDictItem::getItemText)
                            .collect(Collectors.toSet());
                }
                dictValuesMap.put(dictCode, values);
                log.debug("字典 {} 加载了 {} 个值", dictCode, values.size());
            }
        }

        return dictValuesMap;
    }

    /**
     * 从数据库加载字典code到value的映射
     */
    @DS("jeecg-boot")
    public Map<String, Map<String, String>> loadDictCodeToValueMapFromDB(List<String> dictCodes, boolean useReverse) {
        Map<String, Map<String, String>> result = new HashMap<>();

        // 1. 查询所有需要的SysDict
        List<SysDict> sysDicts = this.lambdaQuery()
                .in(SysDict::getDictCode, dictCodes)
                .list();

        if (sysDicts.isEmpty()) {
            log.warn("未查询到任何字典，dictCodes: {}", dictCodes);
            return result;
        }

        // 2. 获取所有dict_id
        List<String> dictIds = sysDicts.stream().map(SysDict::getId).collect(Collectors.toList());

        // 3. 查询所有SysDictItem
        List<SysDictItem> allDictItems = sysDictItemService.lambdaQuery()
                .in(SysDictItem::getDictId, dictIds)
                .list();

        // 4. 按dict_id分组
        Map<String, List<SysDictItem>> dictItemsMap = allDictItems.stream()
                .collect(Collectors.groupingBy(SysDictItem::getDictId));

        // 5. 构建dictCode -> Map<itemText, itemValue>映射
        for (SysDict sysDict : sysDicts) {
            String dictCode = sysDict.getDictCode();
            String dictId = sysDict.getId();

            List<SysDictItem> items = dictItemsMap.get(dictId);
            if (items != null && !items.isEmpty()) {
                Map<String, String> codeMap;
                if (useReverse) {
                    codeMap = items.stream()
                            .collect(Collectors.toMap(
                                    SysDictItem::getItemValue,  // key: 中文
                                    SysDictItem::getItemText,  // value: code
                                    (v1, v2) -> v1  // 如果有重复，保留第一个
                            ));
                } else {
                    codeMap = items.stream()
                            .collect(Collectors.toMap(
                                    SysDictItem::getItemText,  // key: 中文
                                    SysDictItem::getItemValue,  // value: code
                                    (v1, v2) -> v1  // 如果有重复，保留第一个
                            ));
                }

                result.put(dictCode, codeMap);
                log.debug("字典 {} 加载了 {} 个映射", dictCode, codeMap.size());
            }
        }

        return result;
    }



    /**
     * 确保字典项存在，如果不存在则新增
     * <p>
     * 注意：使用 NOT_SUPPORTED 传播级别，暂停外部事务，确保可以切换数据源
     *
     * @param dictCode   字典code
     * @param feeItemMap 费用项映射 Map<feeItemCode, feeItemText>
     * @return 新增的字典项数量
     */
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public int ensureDictItemsExist(String dictCode, Map<String, String> feeItemMap) {
        if (feeItemMap == null || feeItemMap.isEmpty()) {
            log.info("没有需要检查的字典项数据");
            return 0;
        }

        try {
            // 手动推送数据源到 jeecg-boot
            DynamicDataSourceContextHolder.push("jeecg-boot");
            log.debug("数据源已切换至: jeecg-boot，准备检查字典项: {}", dictCode);

            // 1. 查询字典的 ID
            SysDict dict = this.lambdaQuery()
                    .eq(SysDict::getDictCode, dictCode)
                    .one();

            if (dict == null) {
                log.error("字典 {} 不存在，请先创建该字典", dictCode);
                return 0;
            }

            String dictId = dict.getId();
            log.info("找到字典: {}, dictId: {}", dictCode, dictId);
            log.info("需要检查的字典项数量: {}", feeItemMap.size());

            // 2. 查询已存在的字典项
            List<String> allFeeItemCodes = new ArrayList<>(feeItemMap.keySet());
            List<SysDictItem> existingItems = sysDictItemService.lambdaQuery()
                    .eq(SysDictItem::getDictId, dictId)
                    .in(SysDictItem::getItemValue, allFeeItemCodes)
                    .list();

            Set<String> existingCodes = existingItems.stream()
                    .map(SysDictItem::getItemValue)
                    .collect(Collectors.toSet());

            log.info("已存在的字典项数量: {}", existingCodes.size());

            // 3. 找出不存在的项，需要新增
            List<SysDictItem> newItems = new ArrayList<>();
            int sortOrder = 1;

            for (Map.Entry<String, String> entry : feeItemMap.entrySet()) {
                String itemCode = entry.getKey();
                String itemText = entry.getValue();

                if (!existingCodes.contains(itemCode)) {
                    SysDictItem newItem = new SysDictItem();
                    newItem.setDictId(dictId);
                    newItem.setItemText(itemText);   // 中文名称
                    newItem.setItemValue(itemCode);  // code值
                    newItem.setStatus(1);            // 启用状态
                    newItem.setSortOrder(sortOrder++);
                    newItem.setCreateTime(new Date());

                    newItems.add(newItem);
                    log.info("需要新增字典项: [{}] code: [{}]", itemText, itemCode);
                }
            }

            // 4. 批量插入新的字典项
            if (CollUtil.isEmpty(newItems)) {
                log.info("没有需要新增的字典项");
                return 0;
            }
            // 删除费用项字典缓存
            redisUtil.removeAll(DICT_VALUES_CACHE_KEY + "*");
            redisUtil.removeAll(DICT_CODES_CACHE_KEY + "*");

            sysDictItemService.saveBatch(newItems);
            log.info("批量新增字典项完成，数量: {}", newItems.size());
            return newItems.size();

        } finally {
            // 清理数据源上下文
            DynamicDataSourceContextHolder.poll();
            log.debug("数据源已恢复");
        }
    }

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public Map<String, Set<String>> getDictCodesMap(List<String> dictCodes) {
        if (dictCodes == null || dictCodes.isEmpty()) {
            return new HashMap<>();
        }

        try {
            // 手动推送数据源到 jeecg-boot，确保后续数据库操作使用正确的数据源
            DynamicDataSourceContextHolder.push("jeecg-boot");
            log.debug("数据源已切换至: jeecg-boot");

            // 生成缓存key
            String cacheKey = DICT_CODES_CACHE_KEY + String.join(",", dictCodes);

            // 先从Redis获取
            Object cacheObj = redisUtil.get(cacheKey);
            if (cacheObj != null) {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Set<String>> cachedData = (Map<String, Set<String>>) cacheObj;
                    log.debug("从Redis获取字典值缓存成功，key: {}", cacheKey);
                    return cachedData;
                } catch (Exception e) {
                    log.warn("Redis缓存数据解析失败，将重新从数据库加载", e);
                }
            }

            // 缓存未命中，从数据库查询
            log.info("开始从数据库加载字典值，dictCodes: {}", dictCodes);
            Map<String, Set<String>> dictValuesMap = loadDictValuesFromDB(dictCodes, Boolean.TRUE);

            // 存入Redis缓存
            if (!dictValuesMap.isEmpty()) {
                redisUtil.set(cacheKey, dictValuesMap, DICT_CACHE_EXPIRE_SECONDS);
                log.info("字典值已缓存到Redis，key: {}, 字典数量: {}", cacheKey, dictValuesMap.size());
            }

            return dictValuesMap;
        } finally {
            // 清理数据源上下文
            DynamicDataSourceContextHolder.poll();
        }
    }

}

