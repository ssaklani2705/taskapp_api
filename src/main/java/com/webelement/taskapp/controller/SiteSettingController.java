package com.webelement.taskapp.controller;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webelement.taskapp.dto.SiteSettingRequest;
import com.webelement.taskapp.service.SiteSettingService;
import org.springframework.web.bind.annotation.*;

import lombok.AllArgsConstructor;

@RestController
@AllArgsConstructor
@RequestMapping("/admin/site-setting")
public class SiteSettingController {
	private SiteSettingService service;
	
	@GetMapping("/service-list")
	public ResponseEntity<Map<String, Object>> getTaskCategoryServiceList( @RequestParam(defaultValue = "0") Integer clientId) {
		Map<String, Object> response = new HashMap<>();
		response.put("success", true);
		response.put("data", service.getTaskCategoriesWithActiveService(clientId));
		return ResponseEntity.ok(response);
	}
	
	@PostMapping("/save")
	public ResponseEntity<Map<String, Object>> save(@RequestBody SiteSettingRequest request) {
		Integer id = service.save(request);
		Map<String, Object> response = new HashMap<>();
		response.put("success", true);
		response.put("data", id);
		response.put("message", "Mail to Society Office Bearers saved successfully.");
		return ResponseEntity.ok(response);
	}
	
	@GetMapping("/view/{clientId}")
	public ResponseEntity<Map<String, Object>> view(@PathVariable Integer clientId) {
	    Map<String, Object> data = new LinkedHashMap<>();
	    data.put("accessTypes", service.getAccessTypes(clientId));
	    data.put("services", service.getSelectionsByClientId(clientId));

	    Map<String, Object> response = new HashMap<>();
	    response.put("success", true);
	    response.put("data", data);
	    return ResponseEntity.ok(response);
	}
	
}
