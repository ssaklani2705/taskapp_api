package com.webelement.taskapp.dto;

public class ApprovalRequest {
    private Short status;   // 1 = approve, 2 = reject
    private String remarks;
    private Integer userId;

    public Short getStatus() { return status; }
    public void setStatus(Short status) { this.status = status; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
}