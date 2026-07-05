package com.erp.module.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.erp.module.system.dto.RolePageDTO;
import com.erp.module.system.dto.RoleSaveDTO;
import com.erp.module.system.entity.SysRole;
import com.erp.module.system.vo.RoleVO;
import java.util.List;

public interface RoleService extends IService<SysRole> {
    Page<RoleVO> getRolePage(RolePageDTO dto);
    void addRole(RoleSaveDTO dto);
    void assignPermission(Long roleId, List<Long> permIdList);
    List<RoleVO> listAllRole();
    List<Long> getRolePermissions(Long roleId);
}