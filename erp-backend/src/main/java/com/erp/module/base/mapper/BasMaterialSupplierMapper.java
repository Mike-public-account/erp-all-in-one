package com.erp.module.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.erp.module.base.entity.BasMaterialSupplier;
import com.erp.module.base.vo.BasMaterialSupplierVO;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface BasMaterialSupplierMapper extends BaseMapper<BasMaterialSupplier> {

    List<BasMaterialSupplierVO> listSupplierByMaterialId(@Param("materialId") Long materialId);

    List<BasMaterialSupplierVO> listMaterialBySupplierId(@Param("supplierId") Long supplierId);

    void insertBatch(@Param("list") List<BasMaterialSupplier> list);

    void deleteByMaterialId(@Param("materialId") Long materialId);

    void deleteBySupplierId(@Param("supplierId") Long supplierId);
}