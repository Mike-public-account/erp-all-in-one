package com.erp.module.system.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.common.constant.GlobalConstant;
import com.erp.common.exception.BusinessException;
import com.erp.common.utils.PageConvertUtil;
import com.erp.module.system.dto.RolePageDTO;
import com.erp.module.system.dto.RoleSaveDTO;
import com.erp.module.system.entity.SysRole;
import com.erp.module.system.entity.SysRolePermission;
import com.erp.module.system.mapper.SysRoleMapper;
import com.erp.module.system.mapper.SysRolePermissionMapper;
import com.erp.module.system.service.RoleService;
import com.erp.module.system.vo.RoleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements RoleService {

    private final SysRoleMapper roleMapper;
    private final SysRolePermissionMapper rolePermMapper;

    @Override
    public Page<RoleVO> getRolePage(RolePageDTO dto) {
        Page<SysRole> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysRole::getIsDeleted, GlobalConstant.NOT_DELETE);
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.like(SysRole::getRoleName, dto.getKeyword())
                    .or().like(SysRole::getRoleCode, dto.getKeyword());
        }
        wrapper.orderByDesc(SysRole::getCreateTime);
        Page<SysRole> entityPage = roleMapper.selectPage(page, wrapper);
        return PageConvertUtil.convert(entityPage, role -> BeanUtil.copyProperties(role, RoleVO.class));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addRole(RoleSaveDTO dto) {
        System.out.println("===== 开始执行新增角色方法 addRole =====");
        System.out.println("接收前端入参 RoleSaveDTO：" + dto);
        System.out.println("前端传入角色编码 roleCode：" + dto.getRoleCode());
        System.out.println("前端传入角色名称 roleName：" + dto.getRoleName());

        // 判断角色编码唯一
        LambdaQueryWrapper<SysRole> checkWrapper = new LambdaQueryWrapper<>();
        checkWrapper.eq(SysRole::getRoleCode, dto.getRoleCode());
        System.out.println("构建查询条件：根据roleCode查询角色，SQL条件：role_code = '" + dto.getRoleCode() + "'");
        SysRole exist = roleMapper.selectOne(checkWrapper);
        System.out.println("查询数据库返回已存在角色对象：" + exist);

        if (exist != null) {
            System.out.println("校验失败：数据库已存在相同编码角色，抛出业务异常");
            throw new BusinessException(GlobalConstant.PARAM_ERR, "角色编码已存在");
        }
        System.out.println("校验通过：角色编码不存在，可以新增");

        SysRole role = new SysRole();
        System.out.println("开始复制DTO属性到SysRole实体");
        BeanUtil.copyProperties(dto, role);
        System.out.println("复制完成后的SysRole实体：" + role);

        System.out.println("执行insert插入角色SQL");
        int insertCount = roleMapper.insert(role);
        System.out.println("插入数据库受影响行数：" + insertCount);
        System.out.println("插入后自增主键role.id：" + role.getId());
        System.out.println("===== 新增角色方法 addRole 执行结束 =====");
    }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignPermission(Long roleId, List<Long> permIdList) {
        // 删除原有权限关联
        LambdaQueryWrapper<SysRolePermission> delWrapper = new LambdaQueryWrapper<>();
        delWrapper.eq(SysRolePermission::getRoleId, roleId);
        rolePermMapper.delete(delWrapper);
        // 批量新增
        for (Long permId : permIdList) {
            SysRolePermission rp = new SysRolePermission();
            rp.setRoleId(roleId);
            rp.setPermissionId(permId);
            rolePermMapper.insert(rp);
        }
    }

    @Override
    public List<RoleVO> listAllRole() {
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysRole::getIsDeleted, GlobalConstant.NOT_DELETE);
        List<SysRole> list = roleMapper.selectList(wrapper);
        return list.stream()
                .map(role -> BeanUtil.copyProperties(role, RoleVO.class))
                .collect(Collectors.toList());
    }

    @Override
    public List<Long> getRolePermissions(Long roleId) {
        LambdaQueryWrapper<SysRolePermission> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysRolePermission::getRoleId, roleId);
        List<SysRolePermission> list = rolePermMapper.selectList(wrapper);
        return list.stream()
                .map(SysRolePermission::getPermissionId)
                .collect(Collectors.toList());
    }
}