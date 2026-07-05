package com.erp.module.system.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.module.system.entity.SysPermission;
import com.erp.module.system.mapper.SysPermissionMapper;
import com.erp.module.system.service.PermissionService;
import com.erp.module.system.vo.PermissionTreeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysPermissionServiceImpl extends ServiceImpl<SysPermissionMapper, SysPermission> implements PermissionService {

    private final SysPermissionMapper sysPermissionMapper;

    @Override
    public List<PermissionTreeVO> getPermissionTree() {
        // 1. 查询全部权限，按sortOrder升序，去掉isDeleted过滤
        List<SysPermission> allPermList = this.list(new LambdaQueryWrapper<SysPermission>()
                .orderByAsc(SysPermission::getSortOrder));
        // 实体转VO
        List<PermissionTreeVO> allTreeVO = BeanUtil.copyToList(allPermList, PermissionTreeVO.class);
        // 递归组装根节点 parentId=0
        return buildChildrenTree(allTreeVO, 0L);
    }

    /**
     * 递归构建子节点
     * @param all 全量权限VO
     * @param parentId 父ID
     * @return 树形节点
     */
    private List<PermissionTreeVO> buildChildrenTree(List<PermissionTreeVO> all, Long parentId) {
        // 筛选当前父节点下的直接子元素
        List<PermissionTreeVO> childrenNodes = all.stream()
                .filter(item -> parentId.equals(item.getParentId()))
                .collect(Collectors.toList());

        // 遍历当前层级节点，递归填充子菜单
        for (PermissionTreeVO node : childrenNodes) {
            List<PermissionTreeVO> childList = buildChildrenTree(all, node.getId());
            // 子节点为空则设为null，前端树形正常渲染
            node.setChildren(childList.isEmpty() ? null : childList);
        }
        return childrenNodes;
    }
}