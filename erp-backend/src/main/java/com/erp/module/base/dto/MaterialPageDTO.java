package com.erp.module.base.dto;


import lombok.Data;
import javax.validation.constraints.NotNull;

@Data
public class MaterialPageDTO {
    @NotNull(message = "页码不能为空")
    private Integer pageNum = 1;

    @NotNull(message = "每页条数不能为空")
    private Integer pageSize = 10;

    private String keyword;

    private Integer materialType;

    private Integer status;
}