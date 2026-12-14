package com.webelement.taskapp.service;

import java.util.List;

import com.webelement.taskapp.dto.SiteSettingDto;
import com.webelement.taskapp.dto.SiteSettingRequest;
import com.webelement.taskapp.entity.TaskCategoryEntity;

public interface SiteSettingService {
	List<SiteSettingDto> getTaskCategoriesWithActiveService(Integer serviceId);
	
	Integer save(SiteSettingRequest request);
	List<SiteSettingDto> getSelectionsById(Integer siteSettingId);
}
