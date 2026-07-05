package com.erp.common.utils;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.BeanUtils;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

public class PageConvertUtil {

    public static <E, V> Page<V> convert(Page<E> entityPage, Class<V> voClass) {
        Page<V> voPage = new Page<>();
        voPage.setCurrent(entityPage.getCurrent());
        voPage.setSize(entityPage.getSize());
        voPage.setTotal(entityPage.getTotal());
        
        List<V> voList = entityPage.getRecords().stream()
                .map(entity -> BeanCopyUtil.copy(entity, voClass))
                .collect(Collectors.toList());
        
        voPage.setRecords(voList);
        return voPage;
    }

    public static <E, V> Page<V> convert(Page<E> entityPage, Function<E, V> converter) {
        Page<V> voPage = new Page<>();
        voPage.setCurrent(entityPage.getCurrent());
        voPage.setSize(entityPage.getSize());
        voPage.setTotal(entityPage.getTotal());
        
        List<V> voList = entityPage.getRecords().stream()
                .map(converter)
                .collect(Collectors.toList());
        
        voPage.setRecords(voList);
        return voPage;
    }

    public static <E, V> Page<V> convertWithBeanUtils(Page<E> entityPage, Class<V> voClass) {
        Page<V> voPage = new Page<>();
        voPage.setCurrent(entityPage.getCurrent());
        voPage.setSize(entityPage.getSize());
        voPage.setTotal(entityPage.getTotal());
        
        List<V> voList = entityPage.getRecords().stream()
                .map(entity -> {
                    try {
                        V vo = voClass.getDeclaredConstructor().newInstance();
                        BeanUtils.copyProperties(entity, vo);
                        return vo;
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to convert entity to VO", e);
                    }
                })
                .collect(Collectors.toList());
        
        voPage.setRecords(voList);
        return voPage;
    }
}