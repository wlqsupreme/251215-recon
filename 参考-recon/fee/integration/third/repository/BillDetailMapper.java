package org.bsq.tms.fee.integration.third.repository;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.integration.third.entity.BillDetailHj;
import org.springframework.stereotype.Repository;

import java.util.List;


/**
 * 恒健作业费账单明细数据访问接口
 * 
 * 
 * 
 */
@Mapper
@Repository
public interface BillDetailMapper {

    /**
     * 插入新恒健作业费账单明细
     * 
     * @param billDetail 恒健作业费账单明细对象
     * @return 影响的行数
     */
    int insert(BillDetailHj billDetail);

    /**
     * 批量插入恒健作业费账单明细
     * 
     * @param billDetails 恒健作业费账单明细列表
     * @return 影响的行数
     */
    int batchInsert(@Param("list") List<BillDetailHj> billDetails);
} 