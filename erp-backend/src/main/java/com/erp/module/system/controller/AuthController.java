package com.erp.module.system.controller;

import com.erp.common.annotation.OperationLog;
import com.erp.common.result.R;
import com.erp.module.system.dto.LoginDTO;
import com.erp.module.system.service.UserService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import javax.annotation.Resource;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    @Resource
    private UserService userService;

    @PostMapping("/login")
    @OperationLog(module = "认证模块", operation = "用户登录")
    public R<String> login(@RequestBody LoginDTO dto) {
        String token = userService.login(dto);
        return R.ok(token);
    }
}