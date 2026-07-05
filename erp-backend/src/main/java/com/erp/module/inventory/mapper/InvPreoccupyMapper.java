package com.erp.module.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.erp.module.inventory.entity.InvPreoccupy;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;


public interface InvPreoccupyMapper extends BaseMapper<InvPreoccupy> {
    //TODO 缺少对应的xml文件
    List<InvPreoccupy> selectTimeoutPurchasePreoccupy(@Param("now") LocalDateTime now);

    @Select("<script>" +
            "SELECT * FROM inv_preoccupy " +
            "WHERE ref_type = #{refType} AND preoccupy_status = 1 " +
            "<if test='refIdList != null and !refIdList.isEmpty()'>" +
            "AND ref_id IN " +
            "<foreach collection='refIdList' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "</if>" +
            "</script>")
    List<InvPreoccupy> selectByRefIds(@Param("refType") String refType, @Param("refIdList") List<Long> refIdList);
}