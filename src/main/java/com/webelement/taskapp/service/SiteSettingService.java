package com.webelement.taskapp.service;

import java.util.List;

import com.webelement.taskapp.dto.SiteSettingDto;
import com.webelement.taskapp.dto.SiteSettingRequest;
import com.webelement.taskapp.entity.TaskCategoryEntity;

public interface SiteSettingService {
	List<SiteSettingDto> getTaskCategoriesWithActiveService(Integer clientId);
	
	Integer save(SiteSettingRequest request);
	List<SiteSettingDto> getSelectionsByClientId(Integer siteSettingId);
	  String getAccessTypes(Integer clientId);
}
