package org.bsq.tms.fee.modules.pricecard.service;

import java.util.Collection;
import java.util.List;

import org.bsq.tms.fee.modules.pricecard.domain.dto.ModelInfoDTO;
import org.bsq.tms.fee.modules.pricecard.domain.dto.PriceCardSaveParam;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCard;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateRequest;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateResponse;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateWithItemsRequest;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateWithItemsResponse;
import org.bsq.tms.fee.modules.pricecard.domain.vo.TobPriceCalculateRequest;
import org.bsq.tms.fee.modules.pricecard.domain.vo.TobPriceCalculateResponse;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 价卡主表 Service 接口
 */
public interface IPriceCardService extends IService<PriceCard> {

    /**
     * 新增价卡
     *
     * @param param 价卡信息
     * @return
     */
    Long addPriceCard(PriceCardSaveParam param);

    /**
     * 编辑价卡
     * @param param 价卡信息
     */
    void updatePriceCard(PriceCardSaveParam param, boolean logFlag);

    /**
     * 价卡计算
     * @param request 计算请求
     * @return 计算响应
     */
    PriceCalculateResponse calculate(PriceCalculateRequest request);

    /**
     * 多商品项价卡计算
     * 支持传入多个item商品信息和产品尺寸明细
     * 每个item分别匹配表达式并计算费用，同时使用总尺寸信息计算总体费用项
     *
     * @param request 多商品项计算请求
     * @return 多商品项计算响应
     */
    PriceCalculateWithItemsResponse calculateWithItems(PriceCalculateWithItemsRequest request);

    /**
     * TOB价卡计算
     * @param request TOB价卡计算请求
     * @return TOB价卡计算响应
     */
    TobPriceCalculateResponse tobCalculate(TobPriceCalculateRequest request);

    /**
     * TOB价卡计算
     * @param request TOB价卡计算请求
     * @return TOB价卡计算响应
     */
    TobPriceCalculateResponse tobCalculateByPriceCard(TobPriceCalculateRequest request, Long priceCardId);

    /**
     * 查询Model
     * @return 计算响应
     */
    List<ModelInfoDTO> queryModel(String model);

    /**
     * 根据ID查询价卡
     * 
     * @param id 价卡ID
     * @return 价卡信息
     */
    List<PriceCard> getListById(Collection<Long> id);

    /**
     * 根据ID查询价卡
     *
     * @param cardVersion 价卡ID
     * @return 价卡信息
     */
    List<PriceCard> getListByVersion(Collection<String> cardVersion);
}
