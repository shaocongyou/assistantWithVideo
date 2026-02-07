package com.mycompany.myapp.service.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 应用 AI 目录优化方案响应
 */
public class DirectoryOptimizeApplyResponse {

    private int successCount;

    private int failedCount;

    private List<ApplyResultItem> results = new ArrayList<>();

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public int getFailedCount() {
        return failedCount;
    }

    public void setFailedCount(int failedCount) {
        this.failedCount = failedCount;
    }

    public List<ApplyResultItem> getResults() {
        return results;
    }

    public void setResults(List<ApplyResultItem> results) {
        this.results = results;
    }

    public static class ApplyResultItem {

        private String action;
        private Long nodeId;
        private boolean success;
        private String message;
        private Long createdNodeId;

        public String getAction() {
            return action;
        }

        public void setAction(String action) {
            this.action = action;
        }

        public Long getNodeId() {
            return nodeId;
        }

        public void setNodeId(Long nodeId) {
            this.nodeId = nodeId;
        }

        public boolean isSuccess() {
            return success;
        }

        public void setSuccess(boolean success) {
            this.success = success;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public Long getCreatedNodeId() {
            return createdNodeId;
        }

        public void setCreatedNodeId(Long createdNodeId) {
            this.createdNodeId = createdNodeId;
        }
    }
}
