package com.webelement.taskapp.dto;

public class ReportingPersonDTO {
    private Integer userId;
    private String name;
    private Integer designationId;
    private String designationName;

    public ReportingPersonDTO(Integer userId, String name,
                              Integer designationId, String designationName) {
        this.userId = userId;
        this.name = name;
        this.designationId = designationId;
        this.designationName = designationName;
    }
    // getters/setters (or Lombok @Data)
}
