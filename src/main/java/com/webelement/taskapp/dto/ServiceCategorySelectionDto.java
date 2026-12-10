package com.webelement.taskapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter 
@NoArgsConstructor 
@AllArgsConstructor
public class ServiceCategorySelectionDto {
	private Integer serviceId;
	private String categoryIds; 
}
