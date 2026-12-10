package com.webelement.taskapp.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SiteSettingDto {
	private Integer serviceId;
	private String serviceName;
	private List<CategoryDto> categories;
}
