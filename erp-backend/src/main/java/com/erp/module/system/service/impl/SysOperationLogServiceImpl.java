package com.erp.module.system.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.erp.common.utils.PageConvertUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.module.system.dto.OperateLogQueryDTO;
import com.erp.module.system.entity.SysOperationLog;
import com.erp.module.system.mapper.SysOperationLogMapper;
import com.erp.module.system.service.OperationLogService;
import com.erp.module.system.vo.OperationLogVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysOperationLogServiceImpl extends ServiceImpl<SysOperationLogMapper, SysOperationLog> implements OperationLogService {

    private final SysOperationLogMapper logMapper;

    @Override
    public Page<OperationLogVO> page(OperateLogQueryDTO dto) {
        Page<SysOperationLog> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(dto.getUsername())) {
            wrapper.like(SysOperationLog::getUsername, dto.getUsername());
        }
        if (StringUtils.hasText(dto.getModule())) {
            wrapper.like(SysOperationLog::getModule, dto.getModule());
        }
        if (dto.getStart() != null) {
            wrapper.ge(SysOperationLog::getCreateTime, dto.getStart());
        }
        if (dto.getEnd() != null) {
            wrapper.le(SysOperationLog::getCreateTime, dto.getEnd());
        }

        wrapper.orderByDesc(SysOperationLog::getCreateTime);
        Page<SysOperationLog> entityPage = logMapper.selectPage(page, wrapper);
        return PageConvertUtil.convert(entityPage, log -> BeanUtil.copyProperties(log, OperationLogVO.class));
    }
}