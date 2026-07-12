package com.erp.module.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.common.constant.CacheKey;
import com.erp.common.constant.GlobalConstant;
import com.erp.common.exception.BusinessException;
import com.erp.common.utils.BeanCopyUtil;
import com.erp.common.utils.JwtUtil;
import com.erp.common.utils.Md5Util;
import com.erp.common.utils.PageConvertUtil;
import com.erp.module.system.dto.LoginDTO;
import com.erp.module.system.dto.UserPageDTO;
import com.erp.module.system.dto.UserSaveDTO;
import com.erp.module.system.entity.SysPermission;
import com.erp.module.system.entity.SysRole;
import com.erp.module.system.entity.SysUser;
import com.erp.module.system.entity.SysUserRole;
import com.erp.module.system.mapper.SysPermissionMapper;
import com.erp.module.system.mapper.SysUserMapper;
import com.erp.module.system.mapper.SysUserRoleMapper;
import com.erp.module.system.service.RoleService;
import com.erp.module.system.service.UserService;
import com.erp.module.system.vo.MenuTreeVO;
import com.erp.module.system.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import com.erp.module.system.entity.SysRolePermission;
import com.erp.module.system.mapper.SysRolePermissionMapper;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements UserService {
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysPermissionMapper permissionMapper;
    private final RoleService roleService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final SysRolePermissionMapper sysRolePermissionMapper;

    @Override
    public Page<UserVO> getUserPage(UserPageDTO dto) {
        Page<SysUser> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getIsDeleted, GlobalConstant.NOT_DELETE);
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.like(SysUser::getUsername, dto.getKeyword())
                    .or().like(SysUser::getRealName, dto.getKeyword());
        }
        if (dto.getStatus() != null) {
            wrapper.eq(SysUser::getStatus, dto.getStatus());
        }
        Page<SysUser> entityPage = userMapper.selectPage(page, wrapper);
        
        return PageConvertUtil.convert(entityPage, user -> {
            UserVO vo = BeanCopyUtil.copy(user, UserVO.class);
            List<Long> roleIds = getRoleIdsByUserId(user.getId());
            if (!roleIds.isEmpty()) {
                List<SysRole> roles = roleService.listByIds(roleIds);
                if (roles != null && !roles.isEmpty()) {
                    String roleNames = roles.stream()
                            .map(SysRole::getRoleName)
                            .filter(StringUtils::hasText)
                            .collect(Collectors.joining(", "));
                    vo.setRoleName(roleNames);
                }
            }
            return vo;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addUser(UserSaveDTO dto) {
        String salt = Md5Util.generateSalt();
        String encryptPwd = Md5Util.encrypt(dto.getPassword(), salt);
        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setRealName(dto.getRealName());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        user.setSalt(salt);
        user.setPassword(encryptPwd);
        userMapper.insert(user);
        assignRoles(user.getId(), List.of(dto.getRoleId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editUser(Long id, UserSaveDTO dto) {
        SysUser user = this.getById(id);
        if (user == null || user.getIsDeleted().equals(GlobalConstant.DELETED)) {
            throw new BusinessException(400, "用户不存在");
        }
        user.setUsername(dto.getUsername());
        user.setRealName(dto.getRealName());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        if (dto.getStatus() != null) {
            user.setStatus(dto.getStatus());
        }
        this.updateById(user);
        assignRoles(id, List.of(dto.getRoleId()));
    }

    @Override
    public UserVO getUserInfo(Long id) {
        SysUser user = this.getById(id);
        if (user == null || user.getIsDeleted().equals(GlobalConstant.DELETED)) {
            throw new BusinessException(404, "用户不存在");
        }

        UserVO userVO = BeanCopyUtil.copy(user, UserVO.class);
        
        List<Long> roleIds = getRoleIdsByUserId(user.getId());
        if (!roleIds.isEmpty()) {
            List<SysRole> roles = roleService.listByIds(roleIds);
            if (roles != null && !roles.isEmpty()) {
                String roleNames = roles.stream()
                        .map(SysRole::getRoleName)
                        .filter(StringUtils::hasText)
                        .collect(Collectors.joining(", "));
                userVO.setRoleName(roleNames);
            }
            userVO.setRoleId(roleIds.get(0));
        }
        
        Set<String> permSet = getUserPermSet(id);
        userVO.setPermissions(new ArrayList<>(permSet));
        
        return userVO;
    }

    @Override
    public void deleteUser(Long id) {
        this.removeById(id);
    }

    @Override
    public SysUser getUserByUsername(String username) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getUsername, username)
                .eq(SysUser::getIsDeleted, GlobalConstant.NOT_DELETE);
        return userMapper.selectOne(wrapper);
    }

    @Override
    public Set<String> getUserPermSet(Long userId) {
        if (userId == null) {
            return new HashSet<>();
        }

        String permCacheKey = CacheKey.USER_PERM + userId;

        Object cached = redisTemplate.opsForValue().get(permCacheKey);
        if (cached instanceof Set) {
            @SuppressWarnings("unchecked")
            Set<String> permSet = (Set<String>) cached;
            return new HashSet<>(permSet);
        }

        List<Long> roleIds = getRoleIdsByUserId(userId);
        System.out.println("DEBUG - getUserPermSet: userId=" + userId + ", roleIds.size()=" + roleIds.size());

        Set<String> permSet = new HashSet<>();
        if (!roleIds.isEmpty()) {
            // ========== 改成 MP 两步查询 ==========
            // 1. 根据角色ID查角色权限关联表，拿到权限ID列表
            LambdaQueryWrapper<SysRolePermission> rpWrapper = new LambdaQueryWrapper<>();
            rpWrapper.in(SysRolePermission::getRoleId, roleIds);
            List<SysRolePermission> rpList = sysRolePermissionMapper.selectList(rpWrapper);
            System.out.println("DEBUG - getUserPermSet: rpList.size()=" + (rpList != null ? rpList.size() : 0));

            if (rpList != null && !rpList.isEmpty()) {
                // 提取所有权限ID，去重
                List<Long> permIds = rpList.stream()
                        .map(SysRolePermission::getPermissionId)
                        .distinct()
                        .collect(Collectors.toList());
                System.out.println("DEBUG - getUserPermSet: permIds.size()=" + permIds.size());

                // 2. 根据权限ID批量查询权限表
                List<SysPermission> permissions = permissionMapper.selectBatchIds(permIds);
                System.out.println("DEBUG - getUserPermSet: permissions.size()=" + (permissions != null ? permissions.size() : 0));

                if (permissions != null && !permissions.isEmpty()) {
                    permSet = permissions.stream()
                            .map(SysPermission::getPermCode)
                            .filter(StringUtils::hasText)
                            .collect(Collectors.toSet());
                    
                    // 打印菜单级权限
                    List<String> listPerms = permSet.stream().filter(p -> p.endsWith(":list") || p.endsWith(":view")).sorted().collect(Collectors.toList());
                    System.out.println("DEBUG - getUserPermSet: menu-level perms=" + listPerms);
                }
            }
            // ========== 修改结束 ==========
        }
        System.out.println("DEBUG - getUserPermSet: final permSet.size()=" + permSet.size());

        redisTemplate.opsForValue().set(permCacheKey, permSet, CacheKey.PERM_EXPIRE, TimeUnit.SECONDS);

        return permSet;
    }
    
    private List<Long> getRoleIdsByUserId(Long userId) {
        LambdaQueryWrapper<SysUserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserRole::getUserId, userId);
        List<SysUserRole> userRoles = userRoleMapper.selectList(wrapper);
        
        if (userRoles == null || userRoles.isEmpty()) {
            return new ArrayList<>();
        }
        
        return userRoles.stream()
                .map(SysUserRole::getRoleId)
                .distinct()
                .collect(Collectors.toList());
    }
    
    /** 分配角色 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignRoles(Long userId, List<Long> roleIdList) {
        LambdaQueryWrapper<SysUserRole> delWrapper = new LambdaQueryWrapper<>();
        delWrapper.eq(SysUserRole::getUserId, userId);
        userRoleMapper.delete(delWrapper);
        for (Long rid : roleIdList) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(rid);
            userRoleMapper.insert(ur);
        }
        redisTemplate.delete(CacheKey.USER_PERM + userId);
    }

    /** 重置密码 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public String resetPassword(Long userId) {
        SysUser user = this.getById(userId);
        String tempPwd = UUID.randomUUID().toString().substring(0, 8);
        String newSalt = Md5Util.generateSalt();
        user.setSalt(newSalt);
        user.setPassword(Md5Util.encrypt(tempPwd, newSalt));
        this.updateById(user);
        redisTemplate.delete(CacheKey.USER_TOKEN + userId);
        return tempPwd;
    }

    /** 登录逻辑 */
    @Override
    public String login(LoginDTO dto) {
        SysUser user = getUserByUsername(dto.getUsername());
        if (user == null) {
            throw new BusinessException(400, "用户名或密码错误");
        }
        System.out.println("输入的加盐md5密码=" + Md5Util.encrypt(dto.getPassword(), user.getSalt()));
        System.out.println("数据库密码=" + user.getPassword());
        boolean match = Md5Util.match(dto.getPassword(), user.getSalt(), user.getPassword());
        System.out.println();
        if (!match) {
            throw new BusinessException(400, "用户名或密码错误");
        }
        if (user.getStatus() == 0) {
            throw new BusinessException(403, "账号已禁用");
        }
        String token = JwtUtil.createToken(user.getId());
        String redisKey = CacheKey.USER_TOKEN + user.getId();
        redisTemplate.opsForValue().set(redisKey, token, CacheKey.TOKEN_EXPIRE, TimeUnit.SECONDS);
        System.out.println("[Login] 生成token: " + token);
        System.out.println("[Login] token存入Redis, key: " + redisKey + ", value: " + token);
        
        getUserPermSet(user.getId());
        
        return token;
    }

    /** 获取用户菜单树 */
    @Override
    public List<MenuTreeVO> getUserMenuTree(Long userId) {
        // 根据用户角色查询菜单权限，组装树形
        return new ArrayList<>();
    }
}