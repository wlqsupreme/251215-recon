package org.bsq.tms.fee.modules.base.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.bsq.tms.fee.modules.base.service.ISysDictItemService;
import org.bsq.tms.fee.modules.base.domain.entity.SysDictItem;
import org.bsq.tms.fee.modules.base.mapper.SysDictItemMapper;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

/**
 * 字典项表 Service 实现
 */
@Service
@DS("jeecg-boot")
@Primary
public class SysDictItemServiceImpl extends ServiceImpl<SysDictItemMapper, SysDictItem> implements ISysDictItemService {

}

