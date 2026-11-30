package com.webelement.taskapp.dto;

import lombok.Data;

@Data
public class RoleResponse {

    private Integer roleId;
    private String name;

    public RoleResponse(Integer roleId, String name) {
        this.roleId = roleId;
        this.name = name;
    }
}