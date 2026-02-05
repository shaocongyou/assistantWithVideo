package com.mycompany.myapp.service.dto;

import java.util.List;

/**
 * 上传分析响应 DTO
 */
public class AnalyzeUploadResponse {

    private List<DuplicateInfo> duplicates;
    private DirectoryPlan directoryPlan;
    private String suggestions;

    public static class DuplicateInfo {

        private String fileName;
        private Long existingNodeId;
        private String existingPath;
        private Double confidence;

        public String getFileName() {
            return fileName;
        }

        public void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public Long getExistingNodeId() {
            return existingNodeId;
        }

        public void setExistingNodeId(Long existingNodeId) {
            this.existingNodeId = existingNodeId;
        }

        public String getExistingPath() {
            return existingPath;
        }

        public void setExistingPath(String existingPath) {
            this.existingPath = existingPath;
        }

        public Double getConfidence() {
            return confidence;
        }

        public void setConfidence(Double confidence) {
            this.confidence = confidence;
        }
    }

    public static class DirectoryPlan {

        private List<FolderToCreate> foldersToCreate;
        private List<ExistingFolder> existingFolders;

        public List<FolderToCreate> getFoldersToCreate() {
            return foldersToCreate;
        }

        public void setFoldersToCreate(List<FolderToCreate> foldersToCreate) {
            this.foldersToCreate = foldersToCreate;
        }

        public List<ExistingFolder> getExistingFolders() {
            return existingFolders;
        }

        public void setExistingFolders(List<ExistingFolder> existingFolders) {
            this.existingFolders = existingFolders;
        }
    }

    public static class FolderToCreate {

        private String name;
        private String parentPath;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getParentPath() {
            return parentPath;
        }

        public void setParentPath(String parentPath) {
            this.parentPath = parentPath;
        }
    }

    public static class ExistingFolder {

        private String name;
        private Long nodeId;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Long getNodeId() {
            return nodeId;
        }

        public void setNodeId(Long nodeId) {
            this.nodeId = nodeId;
        }
    }

    public List<DuplicateInfo> getDuplicates() {
        return duplicates;
    }

    public void setDuplicates(List<DuplicateInfo> duplicates) {
        this.duplicates = duplicates;
    }

    public DirectoryPlan getDirectoryPlan() {
        return directoryPlan;
    }

    public void setDirectoryPlan(DirectoryPlan directoryPlan) {
        this.directoryPlan = directoryPlan;
    }

    public String getSuggestions() {
        return suggestions;
    }

    public void setSuggestions(String suggestions) {
        this.suggestions = suggestions;
    }
}
