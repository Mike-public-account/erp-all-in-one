package com.erp.module.system.controller;

import com.erp.common.annotation.RequirePermission;
import com.erp.common.result.R;
import com.erp.module.system.dto.OperateLogQueryDTO;
import com.erp.module.system.service.OperationLogService;
import com.erp.module.system.vo.OperationLogVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@RestController
@RequestMapping("/api/v1/system/logs")
public class LogController {
    @Resource
    private OperationLogService operationLogService;

    @GetMapping
    @RequirePermission("system:log:list")
    public R<Page<OperationLogVO>> page(OperateLogQueryDTO dto) {
        return R.ok(operationLogService.page(dto));
    }
}