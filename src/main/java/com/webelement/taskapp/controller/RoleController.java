package com.webelement.taskapp.controller;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webelement.taskapp.dto.RoleResponse;
import com.webelement.taskapp.service.CompanyService;
import com.webelement.taskapp.service.RoleService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/admin/role")
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@RequiredArgsConstructor
public class RoleController {
	
	private final RoleService roleService;

	@GetMapping("/active")
	public List<RoleResponse> getActiveRoles() {
	    return roleService.getActiveRoles();
	}
	
}
