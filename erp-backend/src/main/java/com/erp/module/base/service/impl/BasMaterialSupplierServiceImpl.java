package com.erp.module.base.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.module.base.dto.BasMaterialSupplierDTO;
import com.erp.module.base.entity.BasMaterialSupplier;
import com.erp.module.base.mapper.BasMaterialSupplierMapper;
import com.erp.module.base.service.BasMaterialSupplierService;
import com.erp.module.base.vo.BasMaterialSupplierVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BasMaterialSupplierServiceImpl extends ServiceImpl<BasMaterialSupplierMapper, BasMaterialSupplier> implements BasMaterialSupplierService {

    @Override
    public List<BasMaterialSupplierVO> listSupplierByMaterialId(Long materialId) {
        return baseMapper.listSupplierByMaterialId(materialId);
    }

    @Override
    public List<BasMaterialSupplierVO> listMaterialBySupplierId(Long supplierId) {
        return baseMapper.listMaterialBySupplierId(supplierId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveMaterialSupplier(Long materialId, List<BasMaterialSupplierDTO> supplierList) {
        baseMapper.deleteByMaterialId(materialId);
        if (!CollectionUtils.isEmpty(supplierList)) {
            List<BasMaterialSupplier> insertList = supplierList.stream().map(dto -> {
                BasMaterialSupplier item = new BasMaterialSupplier();
                item.setMaterialId(materialId);
                item.setSupplierId(dto.getSupplierId());
                item.setLeadDay(dto.getLeadDay());
                item.setMinOrderQty(dto.getMinOrderQty());
                item.setIsMain(dto.getIsMain());
                item.setRemark(dto.getRemark());
                return item;
            }).collect(Collectors.toList());
            baseMapper.insertBatch(insertList);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByMaterialId(Long materialId) {
        baseMapper.deleteByMaterialId(materialId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBySupplierId(Long supplierId) {
        baseMapper.deleteBySupplierId(supplierId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveSupplierMaterial(Long supplierId, List<BasMaterialSupplierDTO> materialList) {
        baseMapper.deleteBySupplierId(supplierId);
        if (!CollectionUtils.isEmpty(materialList)) {
            List<BasMaterialSupplier> insertList = materialList.stream().map(dto -> {
                BasMaterialSupplier item = new BasMaterialSupplier();
                item.setSupplierId(supplierId);
                item.setMaterialId(dto.getMaterialId());
                item.setMinOrderQty(dto.getMinOrderQty());
                return item;
            }).collect(Collectors.toList());
            baseMapper.insertBatch(insertList);
        }
    }

    @Override
    public BasMaterialSupplierVO getSupplierPrice(Long materialId, Long supplierId) {
        List<BasMaterialSupplierVO> list = baseMapper.listSupplierByMaterialId(materialId);
        return list.stream()
                .filter(item -> item.getSupplierId().equals(supplierId))
                .findFirst()
                .orElse(null);
    }
}