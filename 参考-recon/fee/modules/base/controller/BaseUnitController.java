package org.bsq.tms.fee.modules.base.controller;/*package org.bsq.tms.modules.base.controller;

import org.bsq.tms.modules.base.domain.dto.BaseUnitQueryParam;
import org.bsq.tms.modules.base.domain.dto.BaseUnitSaveParam;
import org.bsq.tms.modules.base.domain.dto.BaseUnitStatusUpdateParam;
import org.bsq.tms.modules.base.domain.entity.BaseUnit;
import org.bsq.tms.modules.base.service.IBaseUnitService;
import org.jeecg.common.api.vo.Result;
import org.springframework.web.bind.annotation.*;

import com.baomidou.mybatisplus.core.metadata.IPage;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

*//**
    * 计费单位 Controller
    */
/*
@Slf4j
@RestController
@RequestMapping("/baseUnit")
@Tag(name = "计费单位管理", description = "计费单位管理相关接口")
public class BaseUnitController {

 @Resource
 private IBaseUnitService baseUnitService;

 *//**
     * 保存计费单位（创建或编辑） 如果unitId为空则创建，否则编辑
     */
/*
@PostMapping("/save")
@Operation(summary = "保存计费单位", description = "保存计费单位(unitId为空时创建,不为空时编辑),会校验单位名称是否已存在")
public Result<Long>
 saveUnit(@Parameter(description = "计费单位信息", required = true) @Valid @RequestBody BaseUnitSaveParam param) {

 log.info("开始保存计费单位,单位ID: {}, 单位名称: {}", param.getUnitId(), param.getUnitName());

 // 校验单位名称是否已存在
 if (baseUnitService.checkUnitNameExists(param.getUnitName(), param.getUnitId())) {
     log.warn("单位名称已存在: {}", param.getUnitName());
     return Result.error("单位名称已存在");
 }

 Long unitId = baseUnitService.saveUnit(param);
 log.info("计费单位保存成功，单位ID: {}", unitId);
 return Result.ok(unitId);
}

*//**
    * 计费单位分页列表
    */
/*
@Operation(operationId = "baseUnit_list", summary = "计费单位列表", description = "分页查询计费单位列表,支持单位名称(精确匹配)、状态等多条件搜索")
@PostMapping("/list")
public Result<IPage<BaseUnit>>
 list(@Parameter(description = "查询参数", required = true) @Valid @RequestBody BaseUnitQueryParam param) {
 log.info("查询计费单位列表 - 页码: {}, 每页: {}, 状态: {}", param.getPageNo(), param.getPageSize(), param.getStatus());
 try {
     IPage<BaseUnit> page = baseUnitService.queryList(param);
     int recordSize = (page != null && page.getRecords() != null) ? page.getRecords().size() : 0;
     log.info("查询计费单位列表成功 - 总数: {}, 当前页记录数: {}", page.getTotal(), recordSize);
     return Result.ok(page);
 } catch (IllegalArgumentException e) {
     log.warn("查询计费单位列表失败(参数错误)- 原因: {}", e.getMessage());
     return Result.error(e.getMessage());
 } catch (Exception e) {
     log.error("查询计费单位列表失败 - 参数: pageNo={}, pageSize={}", param.getPageNo(), param.getPageSize(), e);
     return Result.error("系统繁忙,请稍后重试");
 }
}

*//**
    * 根据ID查询计费单位
    */
/*
@GetMapping("/get")
@Operation(summary = "查询计费单位", description = "根据单位ID查询计费单位详情")
public Result<BaseUnit> getUnit(@Parameter(description = "单位ID", required = true) @RequestParam Long unitId) {

 log.info("查询计费单位，单位ID: {}", unitId);
 BaseUnit unit = baseUnitService.getByUnitId(unitId);

 if (unit == null) {
     return Result.error("未找到对应的计费单位");
 }

 return Result.OK(unit);
}

*//**
    * 更新计费单位状态（启用/禁用）
    *//*
      @Operation(operationId = "baseUnit_updateStatus", summary = "更新计费单位状态", description = "更新计费单位状态(0:不可用,1:启用中)")
      @PostMapping("/updateStatus")
      public Result<String> updateStatus(
      @Parameter(description = "状态更新参数", required = true) @Valid @RequestBody BaseUnitStatusUpdateParam param) {
      log.info("更新计费单位状态 - 单位ID: {}, 目标状态: {}", param.getUnitId(), param.getStatus());
      try {
          baseUnitService.updateStatus(param);
          log.info("计费单位状态更新成功 - 单位ID: {}", param.getUnitId());
          return Result.ok("状态更新成功");
      } catch (IllegalArgumentException e) {
          log.warn("更新计费单位状态失败(参数错误) - 原因: {}", e.getMessage());
          return Result.error(e.getMessage());
      } catch (Exception e) {
          log.error("更新计费单位状态失败 - 单位ID: {}, 状态: {}", param.getUnitId(), param.getStatus(), e);
          return Result.error("系统繁忙,请稍后重试");
      }
      }
      
      }*/
