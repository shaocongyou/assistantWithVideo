package com.mycompany.myapp.service.dto;

/**
 * 移动节点请求 DTO
 */
public class MoveRequest {

    private Long newParentId; // null 表示移动到根目录

    public Long getNewParentId() {
        return newParentId;
    }

    public void setNewParentId(Long newParentId) {
        this.newParentId = newParentId;
    }
}
