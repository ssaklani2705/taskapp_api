package com.webelement.taskapp.common;


import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExecutiveResponse {
    private Integer clientId;
    private Integer serviceId;
    private Integer executiveId; // null if none assigned
    private String executiveName; // add as the last field
}