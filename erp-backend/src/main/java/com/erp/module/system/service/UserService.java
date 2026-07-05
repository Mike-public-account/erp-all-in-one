package com.erp.module.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.erp.module.system.dto.UserPageDTO;
import com.erp.module.system.dto.UserSaveDTO;
import com.erp.module.system.entity.SysUser;
import com.erp.module.system.vo.UserVO;
import com.erp.module.system.dto.LoginDTO;
import com.erp.module.system.vo.MenuTreeVO;

import java.util.List;
import java.util.Set;

public interface UserService extends IService<SysUser> {
    Page<UserVO> getUserPage(UserPageDTO dto);
    void addUser(UserSaveDTO dto);
    void editUser(Long id, UserSaveDTO dto);
    UserVO getUserInfo(Long id);
    void deleteUser(Long id);
    SysUser getUserByUsername(String username);
    Set<String> getUserPermSet(Long userId);
    void assignRoles(Long userId, List<Long> roleIdList);
    String resetPassword(Long userId);
    String login(LoginDTO dto);
    List<MenuTreeVO> getUserMenuTree(Long userId);
}