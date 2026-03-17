package org.bsq.tms.fee.modules.base.controller;

import org.bsq.tms.fee.modules.base.domain.dto.BaseTransportModeQueryParam;
import org.bsq.tms.fee.modules.base.domain.dto.BaseTransportModeSaveParam;
import org.bsq.tms.fee.modules.base.domain.dto.BaseTransportModeStatusUpdateParam;
import org.bsq.tms.fee.modules.base.domain.entity.BaseTransportMode;
import org.bsq.tms.fee.modules.base.domain.vo.TransportModeVO;
import org.bsq.tms.fee.modules.base.service.IBaseTransportModeService;
import org.jeecg.common.api.vo.Result;
import org.springframework.web.bind.annotation.*;

import com.baomidou.mybatisplus.core.metadata.IPage;

import cn.hutool.core.bean.BeanUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

/**
 * 运输方式 Controller
 */
@Slf4j
@RestController
@RequestMapping("/baseTransportMode")
@Tag(name = "运输方式管理", description = "运输方式管理相关接口")
public class BaseTransportModeController {

    @Resource
    private IBaseTransportModeService baseTransportModeService;

    /**
     * 保存运输方式（创建或编辑） 如果transportId为空则创建，否则编辑
     */
    @PostMapping("/save")
    @Operation(summary = "保存运输方式", description = "保存运输方式(transportId为空时创建,不为空时编辑),会校验运输方式名称是否已存在")
    public Result<Long> saveTransportMode(
        @Parameter(description = "运输方式信息", required = true) @Valid @RequestBody BaseTransportModeSaveParam param) {

        // 校验运输方式名称是否已存在
        if (baseTransportModeService.checkTransportNameExists(param.getTransportName(), param.getTransportId())) {
            log.warn("运输方式名称已存在: {}", param.getTransportName());
            return Result.error("运输方式已存在");
        }

        // 校验运输方式编码是否已存在
        if (baseTransportModeService.checkTransportCodeExists(param.getTransportCode(), param.getTransportId())) {
            log.warn("运输方式编码已存在: {}", param.getTransportCode());
            return Result.error("运输方式编码已存在");
        }

        Long transportId = baseTransportModeService.saveTransportMode(param);
        log.info("运输方式保存成功，运输方式ID: {}", transportId);
        return Result.ok(transportId);
    }

    /**
     * 运输方式分页列表
     */
    @Operation(operationId = "baseTransportMode_list", summary = "运输方式列表",
        description = "分页查询运输方式列表,支持运输方式名称(精确匹配)、归属大类、状态等多条件搜索")
    @PostMapping("/list")
    public Result<IPage<TransportModeVO>>
        list(@Parameter(description = "查询参数", required = true) @Valid @RequestBody BaseTransportModeQueryParam param) {
        log.info("查询运输方式列表 - 页码: {}, 每页: {}, 状态: {}", param.getPageNo(), param.getPageSize(), param.getStatus());
        try {
            IPage<TransportModeVO> page = baseTransportModeService.queryList(param);
            int recordSize = (page != null && page.getRecords() != null) ? page.getRecords().size() : 0;
            log.info("查询运输方式列表成功 - 总数: {}, 当前页记录数: {}", page.getTotal(), recordSize);
            return Result.ok(page);
        } catch (IllegalArgumentException e) {
            log.warn("查询运输方式列表失败(参数错误)- 原因: {}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("查询运输方式列表失败 - 参数: pageNo={}, pageSize={}", param.getPageNo(), param.getPageSize(), e);
            return Result.error("系统繁忙,请稍后重试");
        }
    }

    /**
     * 根据ID查询运输方式
     */
    @GetMapping("/get")
    @Operation(summary = "查询运输方式", description = "根据运输方式ID查询运输方式详情")
    public Result<TransportModeVO>
        getTransportMode(@Parameter(description = "运输方式ID", required = true) @RequestParam Long transportId) {

        log.info("查询运输方式，运输方式ID: {}", transportId);
        BaseTransportMode transportMode = baseTransportModeService.getByTransportId(transportId);

        if (transportMode == null) {
            return Result.error("未找到对应的运输方式");
        }
        TransportModeVO transportModeVO = BeanUtil.copyProperties(transportMode, TransportModeVO.class);
        return Result.OK(transportModeVO);
    }

    /**
     * 更新运输方式状态（启用/禁用）
     */
    @Operation(operationId = "baseTransportMode_updateStatus", summary = "更新运输方式状态",
        description = "更新运输方式状态(0:不可用,1:启用中)")
    @PostMapping("/updateStatus")
    public Result<String> updateStatus(@Parameter(description = "状态更新参数",
        required = true) @Valid @RequestBody BaseTransportModeStatusUpdateParam param) {
        log.info("更新运输方式状态 - 运输方式ID: {}, 目标状态: {}", param.getTransportId(), param.getStatus());
        try {
            baseTransportModeService.updateStatus(param);
            log.info("运输方式状态更新成功 - 运输方式ID: {}", param.getTransportId());
            return Result.ok("状态更新成功");
        } catch (IllegalArgumentException e) {
            log.warn("更新运输方式状态失败(参数错误) - 原因: {}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("更新运输方式状态失败 - 运输方式ID: {}, 状态: {}", param.getTransportId(), param.getStatus(), e);
            return Result.error("系统繁忙,请稍后重试");
        }
    }

}
