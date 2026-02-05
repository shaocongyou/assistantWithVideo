package com.mycompany.myapp.service.dto;

import java.util.List;

/**
 * 上传分析请求 DTO
 */
public class AnalyzeUploadRequest {

    private List<FileInfo> files;
    private Long targetFolderId;

    public static class FileInfo {

        private String name;
        private Long size;
        private String relativePath;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Long getSize() {
            return size;
        }

        public void setSize(Long size) {
            this.size = size;
        }

        public String getRelativePath() {
            return relativePath;
        }

        public void setRelativePath(String relativePath) {
            this.relativePath = relativePath;
        }
    }

    public List<FileInfo> getFiles() {
        return files;
    }

    public void setFiles(List<FileInfo> files) {
        this.files = files;
    }

    public Long getTargetFolderId() {
        return targetFolderId;
    }

    public void setTargetFolderId(Long targetFolderId) {
        this.targetFolderId = targetFolderId;
    }
}
