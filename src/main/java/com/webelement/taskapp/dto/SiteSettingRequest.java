package com.webelement.taskapp.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class SiteSettingRequest {
	private Integer clientId;
	  private String accessTypes;  
	private Integer siteSettingId; // null or 0 = add, otherwise update
	private List<ServiceCategorySelectionDto> selections;

}
