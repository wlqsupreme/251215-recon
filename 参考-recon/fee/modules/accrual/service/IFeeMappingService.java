package org.bsq.tms.fee.modules.accrual.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.bsq.tms.fee.modules.accrual.domain.dto.*;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMapping;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingListVO;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 费用映射 Service接口
 *
 * @author tms
 * @since 2025-11-18
 */
public interface IFeeMappingService extends IService<FeeAccrualFeeMapping> {

    /**
     * 分页查询费用映射列表
     *
     * @param param 查询参数
     * @return 分页结果
     */
    IPage<FeeMappingListVO> pageList(FeeMappingListQueryParam param);

    /**
     * 新建费用映射
     *
     * @param param 新建参数
     * @return 费用映射ID
     */
    Long createFeeMapping(FeeMappingCreateParam param);

    /**
     * 编辑费用映射
     *
     * @param param 编辑参数
     */
    void updateFeeMapping(FeeMappingUpdateParam param);

    /**
     * 查询费用映射详情
     *
     * @param id 费用映射ID
     * @return 详情VO
     */
    FeeMappingDetailVO getDetail(Long id);

    /**
     * 批量更新费用映射状态
     *
     * @param param 状态更新参数
     */
    void updateStatus(FeeMappingStatusUpdateParam param);

    /**
     * 根据spCode和feeCode查询费用映射
     * 
     * @param spCode
     * @param feeCode
     * @return
     */
    FeeAccrualFeeMapping getListBySpCodeAndFeeCode(String spCode, String feeCode);

    /**
     * 根据spCode查询费用映射
     * 
     * @param spCode
     * @return
     */
    List<FeeAccrualFeeMapping> getListBySpCode(Collection<String> spCode);

    /**
     * 保存费用映射操作日志（导入复用）
     *
     * @param id 费用映射ID
     * @param operationType 操作类型
     * @param before 修改前数据
     * @param after 修改后数据
     */
    void saveOperateLog(Long id, String operationType, FeeAccrualFeeMapping before, FeeAccrualFeeMapping after);

    /**
     * 根据唯一键查询费用映射
     * 用于判断是否存在重复数据
     *
     * @param spCode 服务商编码
     * @param chargeItem 收费项目
     * @param feeType 费用类型
     * @param feeName 费用名称
     * @param unit 计费单位
     * @param bsqFeeCode BSQ费用计提最小维度编码
     * @param financeCategoryCode BSQ财务分类最小维度编码
     * @return 费用映射实体，不存在返回null
     */
    FeeAccrualFeeMapping getByUniqueKey(String spCode, String chargeItem, String feeType, String feeName,
                                         String unit, String bsqFeeCode, String financeCategoryCode);



    int countManualEntriesByFeeCategoryCode(List<String> codeList);

    /**
     * 根据费用分类和费用项查询三级分类
     *
     * @param spCode 服务商编码
     * @param chargeItem 收费项目（费用分类，如"出库费"）
     * @param feeName 费用名称（费用项，如"拣货费"）
     * @return 三级分类DTO，如果未找到返回null
     */
    FeeCategoryLevelDTO queryFeeCategoryLevels(String feeType, String feeName);

    /**
     * 批量查询费项分类
     * 性能优化：一次性查询所有费用项的分类信息
     *
     * @param feeCategory 费用分类（如"出库费"）
     * @param feeItems 费用项列表（如["拣货费", "包装费"]）
     * @return Map<费用项, 三级分类DTO>
     */
    Map<String, FeeCategoryLevelDTO> batchQueryFeeCategoryLevels(String feeCategory, List<String> feeItems);
}

