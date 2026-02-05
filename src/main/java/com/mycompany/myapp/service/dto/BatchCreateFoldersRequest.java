package com.mycompany.myapp.service.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 批量创建文件夹请求 DTO
 */
public class BatchCreateFoldersRequest {

    /**
     * 要创建的文件夹列表
     */
    @NotNull
    private List<FolderInfo> folders;

    public List<FolderInfo> getFolders() {
        return folders;
    }

    public void setFolders(List<FolderInfo> folders) {
        this.folders = folders;
    }

    /**
     * 单个文件夹信息
     */
    public static class FolderInfo {

        private String name;
        private Long parentId;

        public FolderInfo() {}

        public FolderInfo(String name, Long parentId) {
            this.name = name;
            this.parentId = parentId;
        }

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
}
