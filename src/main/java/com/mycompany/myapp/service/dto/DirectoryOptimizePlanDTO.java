package com.mycompany.myapp.service.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * AI 目录优化方案
 */
public class DirectoryOptimizePlanDTO {

    private String summary;

    private List<DirectoryOptimizeOperationDTO> operations = new ArrayList<>();

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public List<DirectoryOptimizeOperationDTO> getOperations() {
        return operations;
    }

    public void setOperations(List<DirectoryOptimizeOperationDTO> operations) {
        this.operations = operations;
    }
}
