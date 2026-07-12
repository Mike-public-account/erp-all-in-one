package com.erp.module.production.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.common.exception.BusinessException;
import com.erp.common.utils.PageConvertUtil;
import com.erp.module.base.entity.BasMaterial;
import com.erp.module.base.mapper.BasMaterialMapper;
import com.erp.module.production.dto.BomPageDTO;
import com.erp.module.production.dto.BomSaveDTO;
import com.erp.module.production.entity.ProBom;
import com.erp.module.production.mapper.ProBomMapper;
import com.erp.module.production.service.ProBomService;
import com.erp.module.production.vo.BomVO;
import com.erp.module.production.vo.ProductBomVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProBomServiceImpl extends ServiceImpl<ProBomMapper, ProBom>
        implements ProBomService {

    private final ProBomMapper bomMapper;
    private final BasMaterialMapper materialMapper;

    @Override
    public Page<BomVO> bomPage(BomPageDTO dto) {
        Page<ProBom> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        LambdaQueryWrapper<ProBom> wrapper = new LambdaQueryWrapper<>();
        if (dto.getProductId() != null) {
            wrapper.eq(ProBom::getProductId, dto.getProductId());
        }
        wrapper.eq(ProBom::getIsDeleted, 0);
        Page<ProBom> dataPage = bomMapper.selectPage(page, wrapper);
        return PageConvertUtil.convert(dataPage, this::convertToVO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveBom(BomSaveDTO dto) {
        // 1. 提取参数
        Long productId = dto.getProductId();
        Long materialId = dto.getMaterialId();
        BigDecimal qtyPerUnit = dto.getQtyPerUnit();
        BigDecimal lossRate = Optional.ofNullable(dto.getLossRate()).orElse(BigDecimal.ZERO);
        String remark = dto.getRemark();

        // 2. 基础参数非空校验
        if (productId == null || materialId == null || qtyPerUnit == null || qtyPerUnit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("成品ID、原料ID、单件消耗数量不能为空且必须大于0");
        }

        // 3. 查询成品、原料物料
        BasMaterial productMat = materialMapper.selectById(productId);
        BasMaterial rawMat = materialMapper.selectById(materialId);

        if (productMat == null) {
            throw new BusinessException("成品物料不存在");
        }
        if (rawMat == null) {
            throw new BusinessException("原料物料不存在");
        }

        // 4. 物料类型校验（常量替换硬编码，可读性更强）
        final Integer TYPE_PRODUCT = 3;
        final Integer TYPE_RAW = 1;
        if (!TYPE_PRODUCT.equals(productMat.getMaterialType())) {
            throw new BusinessException("仅成品物料可创建BOM配方");
        }
        if (!TYPE_RAW.equals(rawMat.getMaterialType())) {
            throw new BusinessException("BOM仅支持绑定原料类物料");
        }

        // 5. 校验同成品+原料BOM是否已存在（排除逻辑删除）
        LambdaQueryWrapper<ProBom> existWrapper = Wrappers.lambdaQuery();
        existWrapper.eq(ProBom::getProductId, productId)
                .eq(ProBom::getMaterialId, materialId)
                .eq(ProBom::getIsDeleted, 0);
        ProBom existBom = bomMapper.selectOne(existWrapper);
        if (existBom != null) {
            throw new BusinessException("该成品已存在此原料BOM记录，请勿重复添加");
        }

        // 6. 组装BOM实体并插入
        ProBom bom = new ProBom();
        bom.setProductId(productId);
        bom.setMaterialId(materialId);
        bom.setQtyPerUnit(qtyPerUnit);
        bom.setLossRate(lossRate);
        bom.setUnit(rawMat.getUnit());
        bom.setRemark(remark);
        bomMapper.insert(bom);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateBom(Long id, BomSaveDTO dto) {
        ProBom bom = bomMapper.selectById(id);
        if (bom == null || bom.getIsDeleted() == 1) {
            throw new BusinessException("BOM记录不存在");
        }

        Long rawMaterialId = dto.getMaterialId();
        BigDecimal perUnitQty = dto.getQtyPerUnit();
        BigDecimal lossRate = dto.getLossRate() == null ? BigDecimal.ZERO : dto.getLossRate();
        String remark = dto.getRemark();

        BasMaterial rawMat = materialMapper.selectById(rawMaterialId);
        if (rawMat == null) {
            throw new BusinessException("原料物料不存在");
        }

        bom.setMaterialId(rawMaterialId);
        bom.setQtyPerUnit(perUnitQty);
        bom.setLossRate(lossRate);
        bom.setUnit(rawMat.getUnit());
        bom.setRemark(remark);
        bomMapper.updateById(bom);
    }

    @Override
    public BomVO getBomInfo(Long id) {
        ProBom bom = bomMapper.selectById(id);
        if (bom == null || bom.getIsDeleted() == 1) {
            throw new BusinessException("BOM记录不存在");
        }
        return convertToVO(bom);
    }

    @Override
    public List<BomVO> getBomByProductId(Long productId) {
        LambdaQueryWrapper<ProBom> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProBom::getProductId, productId)
                .eq(ProBom::getIsDeleted, 0);
        List<ProBom> bomList = bomMapper.selectList(wrapper);
        if (CollectionUtils.isEmpty(bomList)) {
            return new ArrayList<>();
        }
        return bomList.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBom(Long id) {
        ProBom bom = getById(id);
        if (bom == null) {
            throw new BusinessException("该BOM记录不存在");
        }
        removeById(id);
    }

    @Override
    public BigDecimal calcProductBomCost(Long productId) {
        // 后续自行实现成本递归计算逻辑，此处占位
        return BigDecimal.ZERO;
    }

    @Override
    public List<ProductBomVO> listProductsWithBomStatus() {
        // 查询所有成品物料（materialType=3）
        LambdaQueryWrapper<BasMaterial> materialWrapper = new LambdaQueryWrapper<>();
        materialWrapper.eq(BasMaterial::getMaterialType, 3)
                .eq(BasMaterial::getIsDeleted, 0)
                .orderByDesc(BasMaterial::getCreateTime);
        List<BasMaterial> productList = materialMapper.selectList(materialWrapper);

        if (CollectionUtils.isEmpty(productList)) {
            return new ArrayList<>();
        }

        // 查询每个成品的BOM数量
        return productList.stream().map(product -> {
            ProductBomVO vo = new ProductBomVO();
            vo.setProductId(product.getId());
            vo.setProductCode(product.getMaterialCode());
            vo.setProductName(product.getMaterialName());

            // 查询该成品的BOM数量
            LambdaQueryWrapper<ProBom> bomWrapper = new LambdaQueryWrapper<>();
            bomWrapper.eq(ProBom::getProductId, product.getId())
                    .eq(ProBom::getIsDeleted, 0);
            long bomCount = bomMapper.selectCount(bomWrapper);

            vo.setBomCount(bomCount);
            vo.setHasBom(bomCount > 0);
            return vo;
        }).collect(Collectors.toList());
    }

    private BomVO convertToVO(ProBom bom) {
        BomVO vo = new BomVO();
        vo.setId(bom.getId());
        vo.setProductId(bom.getProductId());
        vo.setMaterialId(bom.getMaterialId());
        vo.setProductMaterialId(bom.getProductId());
        vo.setRawMaterialId(bom.getMaterialId());
        vo.setPerUnitQty(bom.getQtyPerUnit());
        vo.setLossRate(bom.getLossRate());
        vo.setRemark(bom.getRemark());
        vo.setCreateTime(bom.getCreateTime());
        vo.setUpdateTime(bom.getUpdateTime());

        BasMaterial rawMat = materialMapper.selectById(bom.getMaterialId());
        if (rawMat != null) {
            vo.setRawMaterialName(rawMat.getMaterialName());
            vo.setRawMaterialCode(rawMat.getMaterialCode());
        }
        BasMaterial productMat = materialMapper.selectById(bom.getProductId());
        if (productMat != null) {
            vo.setProductMaterialName(productMat.getMaterialName());
            vo.setProductMaterialCode(productMat.getMaterialCode());
        }
        return vo;
    }
}