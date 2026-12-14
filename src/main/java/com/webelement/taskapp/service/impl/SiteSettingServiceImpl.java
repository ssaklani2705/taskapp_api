package com.webelement.taskapp.service.impl;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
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
import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.dto.CategoryDto;
import com.webelement.taskapp.dto.ServiceCategorySelectionDto;
import com.webelement.taskapp.dto.SiteSettingDto;
import com.webelement.taskapp.dto.SiteSettingRequest;
import com.webelement.taskapp.dto.TaskCategoryDTO;
import com.webelement.taskapp.entity.ClientEntity;
import com.webelement.taskapp.entity.SettingEntity;
import com.webelement.taskapp.entity.TaskCategoryEntity;
import com.webelement.taskapp.repo.ClientRepository;
import com.webelement.taskapp.repo.ReimbursementRepository;
import com.webelement.taskapp.repo.SettingRepository;
import com.webelement.taskapp.repo.SmtpRepo;
import com.webelement.taskapp.repo.TaskCategoryRepository;
import com.webelement.taskapp.service.MailService;
import com.webelement.taskapp.service.SiteSettingService;

import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SiteSettingServiceImpl implements SiteSettingService {
	
	  private final TaskCategoryRepository taskCategoryRepository;
	    private final ClientRepository clientRepository;

	    @Override
	    @Transactional(readOnly = true)
	    public List<SiteSettingDto> getTaskCategoriesWithActiveService(Integer clientId) {
	        return toDtoList(getAllowedCategories(clientId));
	    }

	    @Override
	    @Transactional
	    public Integer save(SiteSettingRequest request) {
	        ClientEntity client = getClient(request.getClientId());

	        if (request.getSelections() == null || request.getSelections().isEmpty()) {
	            throw new ApiException(HttpStatus.BAD_REQUEST, "Select at least one service and category.");
	        }

	        // only categories this client is allowed to see (CRM / Accounts flags)
	        Map<Integer, TaskCategoryEntity> allowed = getAllowedCategories(client.getClientId()).stream()
	                .collect(Collectors.toMap(TaskCategoryEntity::getTaskcategoryId, tc -> tc));

	        Set<Integer> categoryIds = new LinkedHashSet<>();
	        for (ServiceCategorySelectionDto sel : request.getSelections()) {
	            for (Integer id : parseIds(sel.getCategoryIds())) {
	                TaskCategoryEntity tc = allowed.get(id);
	                if (tc == null || !tc.getServiceId().equals(sel.getServiceId())) {
	                    throw new ApiException(HttpStatus.BAD_REQUEST, "Category " + id + " is not allowed.");
	                }
	                categoryIds.add(id);
	            }
	        }
	        if (categoryIds.isEmpty()) {
	            throw new ApiException(HttpStatus.BAD_REQUEST, "Select at least one category.");
	        }

	        Set<Integer> accessTypes = parseIds(request.getAccessTypes());
	        if (!Arrays.asList(1, 2, 3).containsAll(accessTypes)) {
	            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid access type.");
	        }

	        client.setServiceWithTaskCategoryId(toCsv(categoryIds));
	        client.setEmailSentTo(toCsv(accessTypes));
	        clientRepository.save(client);
	        return client.getClientId();
	    }

	    @Override
	    @Transactional(readOnly = true)
	    public List<SiteSettingDto> getSelectionsByClientId(Integer clientId) {
	        Set<Integer> savedIds = parseIds(getClient(clientId).getServiceWithTaskCategoryId());

	        List<TaskCategoryEntity> saved = getAllowedCategories(clientId).stream()
	                .filter(tc -> savedIds.contains(tc.getTaskcategoryId()))
	                .collect(Collectors.toList());
	        return toDtoList(saved);
	    }

	    @Override
	    @Transactional(readOnly = true)
	    public String getAccessTypes(Integer clientId) {
	        String value = getClient(clientId).getEmailSentTo();
	        return value == null ? "" : value;
	    }

	    private ClientEntity getClient(Integer clientId) {
	        if (clientId == null || clientId <= 0) {
	            throw new ApiException(HttpStatus.BAD_REQUEST, "Client is required.");
	        }
	        return clientRepository.findById(clientId)
	                .orElseThrow(() -> new ResourceNotFoundException("Client not found."));
	    }

	    private List<TaskCategoryEntity> getAllowedCategories(Integer clientId) {
	        return taskCategoryRepository.findByTaskCategoryService(clientId == null ? 0 : clientId);
	    }

	    private List<SiteSettingDto> toDtoList(List<TaskCategoryEntity> list) {
	        return list.stream()
	                .collect(Collectors.groupingBy(TaskCategoryEntity::getServiceId,
	                        LinkedHashMap::new, Collectors.toList()))
	                .values().stream()
	                .map(this::toSiteSettingDto)
	                .collect(Collectors.toList());
	    }

	    private SiteSettingDto toSiteSettingDto(List<TaskCategoryEntity> group) {
	        List<CategoryDto> categories = group.stream()
	                .map(tc -> CategoryDto.builder()
	                        .taskcategoryId(tc.getTaskcategoryId())
	                        .name(tc.getName())
	                        .build())
	                .collect(Collectors.toList());

	        TaskCategoryEntity first = group.get(0);
	        return SiteSettingDto.builder()
	                .serviceId(first.getServiceId())
	                .serviceName(first.getService().getName())
	                .categories(categories)
	                .build();
	    }

	    private Set<Integer> parseIds(String csv) {
	        Set<Integer> ids = new LinkedHashSet<>();
	        if (csv == null || csv.trim().isEmpty()) {
	            return ids;
	        }
	        for (String part : csv.split(",")) {
	            if (part.trim().isEmpty()) {
	                continue;
	            }
	            try {
	                ids.add(Integer.valueOf(part.trim()));
	            } catch (NumberFormatException ex) {
	                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid id: " + part);
	            }
	        }
	        return ids;
	    }

	    private String toCsv(Set<Integer> ids) {
	        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
	    }
	
	
	
}