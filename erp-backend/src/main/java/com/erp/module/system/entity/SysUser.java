package com.erp.module.system.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.erp.common.entity.BaseEntity;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SysUser extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String salt;

    private String realName;

    private String phone;

    private String email;

    private Integer status;

    private LocalDateTime lastLoginTime;

    private String lastLoginIp;

    @TableLogic(value = "0", delval = "1")
    private Integer isDeleted;
}