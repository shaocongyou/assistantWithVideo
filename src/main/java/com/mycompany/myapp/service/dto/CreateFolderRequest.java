package com.mycompany.myapp.service.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 创建文件夹请求 DTO
 */
public class CreateFolderRequest {

    @NotBlank(message = "文件夹名称不能为空")
    private String name;

    private Long parentId; // null 表示根目录

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }
}
