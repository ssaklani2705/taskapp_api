package com.webelement.taskapp.dto;

import java.sql.Timestamp;
import java.util.List;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

import com.webelement.taskapp.entity.TransactionEntity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleRequest {
    private Integer roleId;
    private String name;
    private String admin;
    private Integer status;
    private Integer createdBy;
    private Integer sequence;
    private List<ModulePermissionDTO> module;
    private List<TransactionEntity> transactionHistory;
}
