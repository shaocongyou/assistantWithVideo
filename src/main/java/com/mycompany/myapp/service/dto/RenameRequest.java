package com.mycompany.myapp.service.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 重命名请求 DTO
 */
public class RenameRequest {

    @NotBlank(message = "新名称不能为空")
    private String newName;

    public String getNewName() {
        return newName;
    }

    public void setNewName(String newName) {
        this.newName = newName;
    }
}
