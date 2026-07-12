package com.erp.module.base.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.erp.module.base.dto.BasMaterialSupplierDTO;
import com.erp.module.base.entity.BasMaterialSupplier;
import com.erp.module.base.vo.BasMaterialSupplierVO;
import java.util.List;

public interface BasMaterialSupplierService extends IService<BasMaterialSupplier> {

    List<BasMaterialSupplierVO> listSupplierByMaterialId(Long materialId);

    List<BasMaterialSupplierVO> listMaterialBySupplierId(Long supplierId);

    void saveMaterialSupplier(Long materialId, List<BasMaterialSupplierDTO> supplierList);

    void deleteByMaterialId(Long materialId);

    void deleteBySupplierId(Long supplierId);

    void saveSupplierMaterial(Long supplierId, List<BasMaterialSupplierDTO> materialList);

    BasMaterialSupplierVO getSupplierPrice(Long materialId, Long supplierId);
}