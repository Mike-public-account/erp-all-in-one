package com.erp.module.purchase.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.common.exception.BusinessException;
import com.erp.module.inventory.dto.StockOccupyDTO;
import com.erp.module.inventory.service.StockService;
import com.erp.module.purchase.dto.PurAuditDTO;
import com.erp.module.purchase.entity.PurOrder;
import com.erp.module.purchase.entity.PurOrderAudit;
import com.erp.module.purchase.entity.PurOrderItem;
import com.erp.module.purchase.mapper.PurOrderAuditMapper;
import com.erp.module.purchase.mapper.PurOrderItemMapper;
import com.erp.module.purchase.mapper.PurOrderMapper;
import com.erp.module.purchase.service.PurAuditService;
import com.erp.module.system.util.LoginUserUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PurAuditServiceImpl extends ServiceImpl<PurOrderAuditMapper, PurOrderAudit>
        implements PurAuditService {
    private final PurOrderMapper orderMapper;
    private final PurOrderItemMapper orderItemMapper;
    private final StockService stockService;
    private final LoginUserUtil loginUserUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditOrder(PurAuditDTO dto) {
        PurOrder order = orderMapper.selectById(dto.getOrderId());
        if (order == null) throw new BusinessException("采购单不存在");
        if (!order.getOrderStatus().equals(2)) throw new BusinessException("仅待审批单据可审核");

        // 获取当前登录用户ID
        Long auditorId = loginUserUtil.getLoginUserId();
        if (auditorId == null) {
            throw new BusinessException("无法获取当前登录用户");
        }

        // 保存审批记录
        PurOrderAudit audit = new PurOrderAudit();
        audit.setOrderId(dto.getOrderId());
        audit.setAuditorId(auditorId);
        audit.setOperatorId(auditorId); // 操作人ID，与审批人一致
        audit.setAuditStatus(dto.getAuditStatus());
        audit.setAuditRemark(dto.getAuditRemark());
        audit.setAuditTime(LocalDateTime.now());
        save(audit);

        // 更新单据状态
        if (dto.getAuditStatus() == 1) {
            order.setOrderStatus(3);
            
            // 审批通过后预占库存
            List<PurOrderItem> itemList = orderItemMapper.selectList(
                    new LambdaQueryWrapper<PurOrderItem>().eq(PurOrderItem::getOrderId, dto.getOrderId())
            );
            for (PurOrderItem item : itemList) {
                StockOccupyDTO occupyDTO = new StockOccupyDTO();
                occupyDTO.setMaterialId(item.getMaterialId());
                occupyDTO.setWarehouseId(order.getWarehouseId());
                occupyDTO.setQty(item.getPlanQty());
                occupyDTO.setRefType("PUR_ORDER");
                occupyDTO.setRefId(order.getId());
                stockService.preOccupy(occupyDTO);
            }
        } else {
            order.setOrderStatus(6);
        }
        order.setApproverId(auditorId);
        order.setApproveTime(LocalDateTime.now());
        order.setApproveRemark(dto.getAuditRemark());
        orderMapper.updateById(order);
    }

    @Override
    public List<PurOrderAudit> getAuditList(Long orderId) {
        return baseMapper.selectByOrderId(orderId);
    }
}