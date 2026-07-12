package com.erp.module.base.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.common.exception.BusinessException;
import com.erp.common.utils.ExcelUtil;
import com.erp.common.utils.PageConvertUtil;
import com.erp.module.base.dto.BasMaterialSupplierDTO;
import com.erp.module.base.dto.MaterialBatchDTO;
import com.erp.module.base.dto.MaterialPageDTO;
import com.erp.module.base.dto.MaterialSaveDTO;
import com.erp.module.base.entity.BasMaterial;
import com.erp.module.base.entity.BasWarehouse;
import com.erp.module.base.mapper.BasMaterialMapper;
import com.erp.module.base.mapper.BasWarehouseMapper;
import com.erp.module.base.service.BasMaterialService;
import com.erp.module.base.service.BasMaterialSupplierService;
import com.erp.module.base.vo.BasMaterialSupplierVO;
import com.erp.module.base.vo.BasMaterialVO;
import com.erp.module.base.vo.MaterialPriceTrendVO;
import com.erp.module.base.vo.MaterialStockSummaryVO;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BasMaterialServiceImpl extends ServiceImpl<BasMaterialMapper, BasMaterial> implements BasMaterialService {
    @Resource
    private BasWarehouseMapper warehouseMapper;
    @Resource
    private BasMaterialSupplierService materialSupplierService;

    @Override
    public Page<BasMaterialVO> pageList(MaterialPageDTO dto) {
        LambdaQueryWrapper<BasMaterial> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.and(w -> w.like(BasMaterial::getMaterialCode, dto.getKeyword())
                    .or().like(BasMaterial::getMaterialName, dto.getKeyword()));
        }
        if (dto.getMaterialType() != null) {
            wrapper.eq(BasMaterial::getMaterialType, dto.getMaterialType());
        }
        if (dto.getStatus() != null) {
            wrapper.eq(BasMaterial::getStatus, dto.getStatus());
        }
        wrapper.orderByDesc(BasMaterial::getCreateTime);
        Page<BasMaterial> entityPage = page(new Page<>(dto.getPageNum(), dto.getPageSize()), wrapper);
        return PageConvertUtil.convertWithBeanUtils(entityPage, BasMaterialVO.class);
    }

    @Override
    public BasMaterialVO getDetail(Long id) {
        BasMaterial material = getById(id);
        if (material == null) {
            throw new BusinessException("物料不存在");
        }
        BasMaterialVO vo = new BasMaterialVO();
        BeanUtils.copyProperties(material, vo);

        List<BasMaterialSupplierVO> supplierList = materialSupplierService.listSupplierByMaterialId(id);
        vo.setSupplierList(supplierList);

        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addMaterial(MaterialSaveDTO dto) {
        long existCount = count(new LambdaQueryWrapper<BasMaterial>()
                .eq(BasMaterial::getMaterialCode, dto.getMaterialCode()));
        if (existCount > 0) {
            throw new BusinessException("物料编码已存在");
        }
        BasMaterial material = new BasMaterial();
        BeanUtils.copyProperties(dto, material);
        save(material);

        if (!CollectionUtils.isEmpty(dto.getSupplierList())) {
            materialSupplierService.saveMaterialSupplier(material.getId(), dto.getSupplierList());
        }

        return material.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMaterial(Long id, MaterialSaveDTO dto) {
        BasMaterial material = getById(id);
        if (material == null) {
            throw new BusinessException("物料不存在");
        }
        if (!material.getMaterialCode().equals(dto.getMaterialCode())) {
            long existCount = count(new LambdaQueryWrapper<BasMaterial>()
                    .eq(BasMaterial::getMaterialCode, dto.getMaterialCode())
                    .ne(BasMaterial::getId, id));
            if (existCount > 0) {
                throw new BusinessException("物料编码已存在");
            }
        }
        BeanUtils.copyProperties(dto, material);
        material.setId(id);
        updateById(material);

        if (!CollectionUtils.isEmpty(dto.getSupplierList())) {
            materialSupplierService.saveMaterialSupplier(id, dto.getSupplierList());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMaterial(Long id) {
        materialSupplierService.deleteByMaterialId(id);
        removeById(id);
    }

    @Override
    public MaterialStockSummaryVO getStockSummary(Long id) {
        BasMaterial material = getById(id);
        if (material == null) {
            throw new BusinessException("物料不存在");
        }
        MaterialStockSummaryVO vo = new MaterialStockSummaryVO();
        BeanUtils.copyProperties(material, vo);

        vo.setCurrentStock(material.getCurrentStock());
        vo.setLockedStock(material.getLockedStock());

        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchSaveOrUpdate(MaterialBatchDTO batchDTO) {
        List<MaterialSaveDTO> itemList = batchDTO.getList();
        for (MaterialSaveDTO dto : itemList) {
            if (dto.getId() == null) {
                addMaterial(dto);
            } else {
                updateMaterial(dto.getId(), dto);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void importExcel(MultipartFile file) throws Exception {
        List<MaterialSaveDTO> dtoList = ExcelUtil.importExcel(file, MaterialSaveDTO.class);
        for (MaterialSaveDTO dto : dtoList) {
            addMaterial(dto);
        }
    }

    @Override
    public void exportExcel(MaterialPageDTO dto, HttpServletResponse response) throws IOException {
        Page<BasMaterialVO> voPage = pageList(dto);
        ExcelUtil.export(voPage.getRecords(), BasMaterialVO.class, "物料清单", response);
    }

    @Override
    public List<MaterialStockSummaryVO> getAllStockSummary(MaterialPageDTO dto) {
        LambdaQueryWrapper<BasMaterial> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.and(w -> w.like(BasMaterial::getMaterialCode, dto.getKeyword())
                    .or().like(BasMaterial::getMaterialName, dto.getKeyword()));
        }
        List<BasMaterial> list = list(wrapper);
        if (CollectionUtils.isEmpty(list)) {
            return new ArrayList<>();
        }
        return list.stream().map(item -> {
            MaterialStockSummaryVO vo = new MaterialStockSummaryVO();
            BeanUtils.copyProperties(item, vo);
            vo.setCurrentStock(item.getCurrentStock());
            vo.setLockedStock(item.getLockedStock());
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public List<MaterialPriceTrendVO> getPriceTrend(Long materialId) {
        // 根据物料类型选择不同的价格趋势查询
        BasMaterial material = getById(materialId);
        if (material == null) {
            return new ArrayList<>();
        }
        
        // 物料类型：1-原料，2-半成品，3-成品
        Integer materialType = material.getMaterialType();
        if (materialType != null && materialType == 3) {
            // 成品：查询销售订单历史
            return getBaseMapper().getSalesPriceTrend(materialId);
        } else {
            // 原料/半成品：查询采购订单历史
            return getBaseMapper().getPurchasePriceTrend(materialId);
        }
    }
}