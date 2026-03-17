package org.bsq.tms.fee.integration.third.repository;


import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.integration.third.entity.StorageBillDetailHj;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 恒健仓储费账单明细数据访问接口
 * 
 * 
 * 
 */
@Mapper
@Repository
public interface StorageBillDetailMapper {

    /**
     * 插入新恒健仓储费账单明细
     * 
     * @param billDetail 恒健仓储费账单明细对象
     * @return 影响的行数
     */
    int insert(StorageBillDetailHj billDetail);

    /**
     * 批量插入恒健仓储费账单明细
     * 
     * @param billDetails 恒健仓储费账单明细列表
     * @return 影响的行数
     */
    int batchInsert(@Param("list") List<StorageBillDetailHj> billDetails);

    /**
     * 查询所有恒健仓储费账单明细
     * 
     * @return 恒健仓储费账单明细列表
     */
    List<StorageBillDetailHj> selectAll();

    /**
     * 分页查询恒健仓储费账单明细
     * 
     * @param offset 偏移量
     * @param limit 每页记录数
     * @return 恒健仓储费账单明细列表
     */
    List<StorageBillDetailHj> selectByPage(@Param("offset") int offset, @Param("limit") int limit);

    /**
     * 查询恒健仓储费账单明细总数
     * 
     * @return 总记录数
     */
    long selectCount();

    /**
     * 查询当天更新的恒健仓储费账单明细总数
     * 
     * @param startDate 开始日期时间（当天00:00:00）
     * @param endDate 结束日期时间（第二天00:00:00）
     * @return 总记录数
     */
    long selectCountByUpdatedAt(@Param("startDate") java.time.LocalDateTime startDate, @Param("endDate") java.time.LocalDateTime endDate);

    /**
     * 分页查询当天更新的恒健仓储费账单明细
     * 
     * @param startDate 开始日期时间（当天00:00:00）
     * @param endDate 结束日期时间（第二天00:00:00）
     * @param offset 偏移量
     * @param limit 每页记录数
     * @return 恒健仓储费账单明细列表
     */
    List<StorageBillDetailHj> selectByUpdatedAtPage(@Param("startDate") java.time.LocalDateTime startDate, @Param("endDate") java.time.LocalDateTime endDate, @Param("offset") int offset, @Param("limit") int limit);
} 