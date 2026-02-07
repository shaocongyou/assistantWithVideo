package com.mycompany.myapp.service.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 应用 AI 目录优化方案请求
 */
public class DirectoryOptimizeApplyRequest {

    private List<DirectoryOptimizeOperationDTO> operations = new ArrayList<>();

    public List<DirectoryOptimizeOperationDTO> getOperations() {
        return operations;
    }

    public void setOperations(List<DirectoryOptimizeOperationDTO> operations) {
        this.operations = operations;
    }
}
