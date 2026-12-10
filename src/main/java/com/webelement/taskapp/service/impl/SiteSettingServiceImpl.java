package com.webelement.taskapp.service.impl;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collector;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.webelement.taskapp.Exceptions.ApiException;
import com.webelement.taskapp.Exceptions.ResourceNotFoundException;
import com.webelement.taskapp.dto.CategoryDto;
import com.webelement.taskapp.dto.ServiceCategorySelectionDto;
import com.webelement.taskapp.dto.SiteSettingDto;
import com.webelement.taskapp.dto.SiteSettingRequest;
import com.webelement.taskapp.dto.TaskCategoryDTO;
import com.webelement.taskapp.entity.SettingEntity;
import com.webelement.taskapp.entity.TaskCategoryEntity;
import com.webelement.taskapp.repo.SettingRepository;
import com.webelement.taskapp.repo.TaskCategoryRepository;
import com.webelement.taskapp.service.SiteSettingService;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class SiteSettingServiceImpl implements SiteSettingService {
	private static final TypeReference<List<ServiceCategorySelectionDto>> SELECTION_TYPE = new TypeReference<List<ServiceCategorySelectionDto>>() {
	};
	private static final ObjectMapper MAPPER = new ObjectMapper();
	private final TaskCategoryRepository taskCategoryRepository;
	private final SettingRepository settingRepository;

	public List<TaskCategoryEntity> getTaskCategories(Integer serviceId) {
		return taskCategoryRepository.findByTaskCategoryService(serviceId == null ? 0 : serviceId);
	}

	@Override
	@Transactional(readOnly = true)
	public List<SiteSettingDto> getTaskCategoriesWithActiveService(Integer serviceId) {
		List<TaskCategoryEntity> list = getTaskCategories(serviceId);
		if (list.isEmpty()) {
			throw new ResourceNotFoundException("No task categories found with an active service.");
		}
		Map<Integer, List<TaskCategoryEntity>> grouped = list.stream().collect(
				Collectors.groupingBy(TaskCategoryEntity::getServiceId, LinkedHashMap::new, Collectors.toList()));

		List<SiteSettingDto> result = new ArrayList<>();
		for (List<TaskCategoryEntity> group : grouped.values()) {
			result.add(toSiteSettingDto(group));
		}
		return result;
	}

	private SiteSettingDto toSiteSettingDto(List<TaskCategoryEntity> group) {
		List<CategoryDto> categories = group.stream()
				.map(tc -> CategoryDto.builder().taskcategoryId(tc.getTaskcategoryId()).name(tc.getName()).build())
				.collect(Collectors.toList());

		TaskCategoryEntity first = group.get(0);
		return SiteSettingDto.builder().serviceId(first.getServiceId()).serviceName(first.getService().getName())
				.categories(categories).build();
	}

	@Override
	public Integer save(SiteSettingRequest request) {
		if (request.getSelections() == null || request.getSelections().isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Select at least one service and category.");
		}

		// serviceId -> normalized "16,17,18" (duplicates of a service are merged)
		Map<Integer, String> byService = new LinkedHashMap<>();
		for (ServiceCategorySelectionDto sel : request.getSelections()) {
			if (sel.getServiceId() == null) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "Service is required.");
			}
			String ids = normalize(sel.getCategoryIds());
			byService.merge(sel.getServiceId(), ids, (a, b) -> normalize(a + "," + b));
		}

		validateCategoriesBelongToService(byService);

		List<ServiceCategorySelectionDto> toStore = new ArrayList<>();
		for (Map.Entry<Integer, String> e : byService.entrySet()) {
			toStore.add(new ServiceCategorySelectionDto(e.getKey(), e.getValue()));
		}

		SettingEntity entity;
		if (request.getSiteSettingId() == null || request.getSiteSettingId() == 0) {
			entity = new SettingEntity(); // ADD
		} else {
			entity = settingRepository.findById(request.getSiteSettingId()) // UPDATE
					.orElseThrow(() -> new ResourceNotFoundException("Site setting not found."));
		}

		entity.setCategory(toJson(toStore));
		// set your other fields from the request here
		return settingRepository.save(entity).getSettingId();
	}

	private String normalize(String csv) {
		return parseIds(csv).stream().map(String::valueOf).collect(Collectors.joining(","));
	}

	private List<Integer> parseIds(String csv) {
		Set<Integer> ids = new LinkedHashSet<>();
		if (csv == null || csv.trim().isEmpty()) {
			return new ArrayList<>(ids);
		}
		for (String part : csv.split(",")) {
			String p = part.trim();
			if (p.isEmpty())
				continue;
			try {
				ids.add(Integer.valueOf(p));
			} catch (NumberFormatException ex) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid category id: " + p);
			}
		}
		return new ArrayList<>(ids);
	}

	private void validateCategoriesBelongToService(Map<Integer, String> byService) {
		List<Integer> allIds = new ArrayList<>();
		for (String csv : byService.values()) {
			allIds.addAll(parseIds(csv));
		}
		Map<Integer, TaskCategoryEntity> found = new HashMap<>();
		for (TaskCategoryEntity tc : taskCategoryRepository.findAllById(allIds)) {
			found.put(tc.getTaskcategoryId(), tc);
		}
		for (Map.Entry<Integer, String> e : byService.entrySet()) {
			for (Integer id : parseIds(e.getValue())) {
				TaskCategoryEntity tc = found.get(id);
				if (tc == null || !e.getKey().equals(tc.getServiceId())) {
					throw new ApiException(HttpStatus.BAD_REQUEST,
							"Category " + id + " does not belong to service " + e.getKey() + ".");
				}
			}
		}
	}

	private String toJson(List<ServiceCategorySelectionDto> list) {
		try {
			return MAPPER.writeValueAsString(list);
		} catch (JsonProcessingException e) {
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to save categories.");
		}
	}

	private List<ServiceCategorySelectionDto> fromJson(String json) {
		if (json == null || json.trim().isEmpty()) {
			return new ArrayList<>();
		}
		try {
			return MAPPER.readValue(json, SELECTION_TYPE);
		} catch (IOException e) {
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Stored categories are corrupted.");
		}
	}

	@Override
	@Transactional(readOnly = true)
	public List<SiteSettingDto> getSelectionsById(Integer siteSettingId) {
		SettingEntity entity = settingRepository.findById(siteSettingId)
				.orElseThrow(() -> new ResourceNotFoundException("Site setting not found."));

		List<ServiceCategorySelectionDto> selections = fromJson(entity.getCategory());
		if (selections.isEmpty()) {
			return new ArrayList<>();
		}

		List<Integer> allIds = new ArrayList<>();
		for (ServiceCategorySelectionDto s : selections) {
			allIds.addAll(parseIds(s.getCategoryIds()));
		}
		Map<Integer, TaskCategoryEntity> categoryMap = new HashMap<>();
		for (TaskCategoryEntity tc : taskCategoryRepository.findAllById(allIds)) {
			categoryMap.put(tc.getTaskcategoryId(), tc);
		}
		List<SiteSettingDto> result = new ArrayList<>();

		for (ServiceCategorySelectionDto s : selections) {
			List<CategoryDto> categories = new ArrayList<>();
			String serviceName = null;
			for (Integer id : parseIds(s.getCategoryIds())) {
				TaskCategoryEntity tc = categoryMap.get(id);
				if (tc == null)
					continue;
				if (serviceName == null && tc.getService() != null) {
					serviceName = tc.getService().getName();
				}
				categories.add(CategoryDto.builder().taskcategoryId(tc.getTaskcategoryId()).name(tc.getName()).build());
			}
			result.add(SiteSettingDto.builder().serviceId(s.getServiceId()).serviceName(serviceName)
					.categories(categories).build());
		}
		return result;
	}

}
