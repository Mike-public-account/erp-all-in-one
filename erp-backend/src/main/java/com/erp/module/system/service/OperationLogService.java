package com.erp.module.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.erp.module.system.dto.OperateLogQueryDTO;
import com.erp.module.system.entity.SysOperationLog;
import com.erp.module.system.vo.OperationLogVO;

public interface OperationLogService extends IService<SysOperationLog> {
    Page<OperationLogVO> page(OperateLogQueryDTO dto);
}