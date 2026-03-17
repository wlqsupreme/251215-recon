package org.bsq.tms.fee.modules.pricecard.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardConditionDict;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardConditionDictMapper;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardConditionDictService;
import org.jeecg.common.util.RedisUtil;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 价卡计费条件字典 Service 实现类
 */
@Service
@Slf4j
public class PriceCardConditionDictServiceImpl extends ServiceImpl<PriceCardConditionDictMapper, PriceCardConditionDict> 
        implements IPriceCardConditionDictService {

    @Resource
    private RedisUtil redisUtil;

    // Redis缓存key常量
    private static final String CACHE_KEY_ALL_ENABLED = "price_card:condition_dict:all_enabled";
    private static final String CACHE_KEY_BY_CODE_PREFIX = "price_card:condition_dict:code:";
    private static final String CACHE_KEY_CN_TO_CODE_MAP = "price_card:condition_dict:cn_to_code_map";
    
    // 缓存过期时间（秒）
    private static final int CACHE_EXPIRE_SECONDS = 3600; // 1小时
    
    @Override
    public List<PriceCardConditionDict> listAllEnabled() {
        log.debug("查询所有启用的计费条件字典列表");
        
        // 先从Redis缓存获取
        try {
            List<PriceCardConditionDict> cachedList = (List<PriceCardConditionDict>) redisUtil.get(CACHE_KEY_ALL_ENABLED);
            if (cachedList != null && !cachedList.isEmpty()) {
                log.debug("从Redis缓存获取到计费条件字典列表，数量: {}", cachedList.size());
                return cachedList;
            }
        } catch (Exception e) {
            log.warn("从Redis缓存获取计费条件字典列表失败: {}", e.getMessage());
        }
        
        // 缓存未命中，从数据库查询
        List<PriceCardConditionDict> list = this.lambdaQuery()
                .eq(PriceCardConditionDict::getEnabled, 1)
                .orderByAsc(PriceCardConditionDict::getId)
                .list();
        
        // 存入Redis缓存
        try {
            redisUtil.set(CACHE_KEY_ALL_ENABLED, list, CACHE_EXPIRE_SECONDS);
            log.debug("计费条件字典列表已存入Redis缓存，数量: {}", list.size());
        } catch (Exception e) {
            log.warn("存储计费条件字典列表到Redis缓存失败: {}", e.getMessage());
        }
        
        return list;
    }
    
    @Override
    public Set<String> getAllEnabledConditionCodes() {
        // 复用listAllEnabled方法的缓存逻辑
        List<PriceCardConditionDict> list = listAllEnabled();
        return list.stream()
                .map(PriceCardConditionDict::getConditionCode)
                .collect(Collectors.toSet());
    }
    
    @Override
    public PriceCardConditionDict getByConditionCode(String conditionCode) {
        log.debug("根据条件编码查询计费条件字典，conditionCode: {}", conditionCode);
        
        if (conditionCode == null || conditionCode.trim().isEmpty()) {
            return null;
        }
        
        String cacheKey = CACHE_KEY_BY_CODE_PREFIX + conditionCode;
        
        // 先从Redis缓存获取
        try {
            PriceCardConditionDict cached = (PriceCardConditionDict) redisUtil.get(cacheKey);
            if (cached != null) {
                log.debug("从Redis缓存获取到计费条件字典，conditionCode: {}", conditionCode);
                return cached;
            }
        } catch (Exception e) {
            log.warn("从Redis缓存获取计费条件字典失败，conditionCode: {}, error: {}", conditionCode, e.getMessage());
        }
        
        // 缓存未命中，从数据库查询
        PriceCardConditionDict dict = this.lambdaQuery()
                .eq(PriceCardConditionDict::getConditionCode, conditionCode)
                .one();
        
        // 存入Redis缓存（包括null值，避免缓存穿透）
        try {
            redisUtil.set(cacheKey, dict, CACHE_EXPIRE_SECONDS);
            log.debug("计费条件字典已存入Redis缓存，conditionCode: {}, found: {}", conditionCode, dict != null);
        } catch (Exception e) {
            log.warn("存储计费条件字典到Redis缓存失败，conditionCode: {}, error: {}", conditionCode, e.getMessage());
        }
        
        return dict;
    }
    
    @Override
    public Map<String, List<PriceCardConditionDict>> listByConditionCodes(List<String> conditionCodes) {
        log.debug("批量查询计费条件字典，conditionCodes: {}", conditionCodes);
        
        if (conditionCodes == null || conditionCodes.isEmpty()) {
            return Map.of();
        }
        
        // 对于批量查询，使用单个查询方法复用缓存逻辑
        Map<String, List<PriceCardConditionDict>> result = conditionCodes.stream()
                .distinct()
                .collect(Collectors.toMap(
                        code -> code,
                        code -> {
                            PriceCardConditionDict dict = getByConditionCode(code);
                            return dict != null ? List.of(dict) : List.of();
                        }
                ));
        
        return result;
    }
    
    /**
     * 获取中文名称到条件编码的映射
     * 用于支持中文名称查询
     */
    public Map<String, String> getCnToCodeMap() {
        log.debug("获取中文名称到条件编码的映射");
        
        // 先从Redis缓存获取
        try {
            Map<String, String> cachedMap = (Map<String, String>) redisUtil.get(CACHE_KEY_CN_TO_CODE_MAP);
            if (cachedMap != null && !cachedMap.isEmpty()) {
                log.debug("从Redis缓存获取到中文名称映射，数量: {}", cachedMap.size());
                return cachedMap;
            }
        } catch (Exception e) {
            log.warn("从Redis缓存获取中文名称映射失败: {}", e.getMessage());
        }
        
        // 缓存未命中，从已缓存的列表构建映射
        List<PriceCardConditionDict> list = listAllEnabled();
        Map<String, String> cnToCodeMap = list.stream()
                .collect(Collectors.toMap(
                        PriceCardConditionDict::getConditionNameCn,
                        PriceCardConditionDict::getConditionCode,
                        (v1, v2) -> v1 // 如果有重复，保留第一个
                ));
        
        // 存入Redis缓存
        try {
            redisUtil.set(CACHE_KEY_CN_TO_CODE_MAP, cnToCodeMap, CACHE_EXPIRE_SECONDS);
            log.debug("中文名称映射已存入Redis缓存，数量: {}", cnToCodeMap.size());
        } catch (Exception e) {
            log.warn("存储中文名称映射到Redis缓存失败: {}", e.getMessage());
        }
        
        return cnToCodeMap;
    }
    
    /**
     * 根据条件名称（中文或code）获取计费条件配置
     * 优化版本，支持Redis缓存
     */
    public PriceCardConditionDict getConditionDictByName(String conditionName) {
        if (conditionName == null || conditionName.trim().isEmpty()) {
            return null;
        }
        
        // 先尝试按code查询
        PriceCardConditionDict dict = getByConditionCode(conditionName);
        if (dict != null) {
            return dict;
        }
        
        // 如果按code查询不到，尝试按中文名称查询
        Map<String, String> cnToCodeMap = getCnToCodeMap();
        String code = cnToCodeMap.get(conditionName);
        if (code != null) {
            return getByConditionCode(code);
        }
        
        return null;
    }
    
    /**
     * 清除所有相关缓存
     * 用于数据更新后清理缓存
     */
    public void clearCache() {
        try {
            redisUtil.del(CACHE_KEY_ALL_ENABLED);
            redisUtil.del(CACHE_KEY_CN_TO_CODE_MAP);
            
            // 清除所有按code缓存的数据（通过模式匹配）
            redisUtil.removeAll(CACHE_KEY_BY_CODE_PREFIX + "*");

            log.info("已清除所有计费条件字典相关缓存");
        } catch (Exception e) {
            log.error("清除计费条件字典缓存失败: {}", e.getMessage(), e);
        }
    }
}
