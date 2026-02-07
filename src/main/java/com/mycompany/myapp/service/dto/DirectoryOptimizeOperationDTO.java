package com.mycompany.myapp.service.dto;

/**
 * AI 目录优化操作
 */
public class DirectoryOptimizeOperationDTO {

    /**
     * 操作类型：CREATE_FOLDER / MOVE / RENAME
     */
    private String action;

    /**
     * MOVE / RENAME 需要
     */
    private Long nodeId;

    /**
     * CREATE_FOLDER 可选：供后续操作引用该新建目录
     */
    private String refId;

    /**
     * CREATE_FOLDER / RENAME 需要
     */
    private String name;

    /**
     * CREATE_FOLDER / MOVE 需要，null 表示根目录
     */
    private Long targetParentId;

    /**
     * CREATE_FOLDER / MOVE 可选：引用前序 CREATE_FOLDER 的 refId
     */
    private String targetParentRef;

    /**
     * 可选说明
     */
    private String reason;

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

    public String getRefId() {
        return refId;
    }

    public void setRefId(String refId) {
        this.refId = refId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getTargetParentId() {
        return targetParentId;
    }

    public void setTargetParentId(Long targetParentId) {
        this.targetParentId = targetParentId;
    }

    public String getTargetParentRef() {
        return targetParentRef;
    }

    public void setTargetParentRef(String targetParentRef) {
        this.targetParentRef = targetParentRef;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
