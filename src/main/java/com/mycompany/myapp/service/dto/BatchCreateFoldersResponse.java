package com.mycompany.myapp.service.dto;

import java.util.List;

/**
 * 批量创建文件夹响应 DTO
 */
public class BatchCreateFoldersResponse {

    /**
     * 新创建的文件夹
     */
    private List<FileNodeDTO> created;

    /**
     * 已存在的文件夹（跳过创建）
     */
    private List<FileNodeDTO> existing;

    public BatchCreateFoldersResponse() {}

    public BatchCreateFoldersResponse(List<FileNodeDTO> created, List<FileNodeDTO> existing) {
        this.created = created;
        this.existing = existing;
    }

    public List<FileNodeDTO> getCreated() {
        return created;
    }

    public void setCreated(List<FileNodeDTO> created) {
        this.created = created;
    }

    public List<FileNodeDTO> getExisting() {
        return existing;
    }

    public void setExisting(List<FileNodeDTO> existing) {
        this.existing = existing;
    }
}
