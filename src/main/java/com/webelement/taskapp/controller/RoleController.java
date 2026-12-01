package com.webelement.taskapp.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.dto.RoleRequest;
import com.webelement.taskapp.dto.RoleResponse;
import com.webelement.taskapp.entity.RoleEntity;
import com.webelement.taskapp.entity.UserLoginEntity;
import com.webelement.taskapp.service.CompanyService;
import com.webelement.taskapp.service.RoleService;
import com.webelement.taskapp.service.UserManagementService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/admin/role")
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@RequiredArgsConstructor
public class RoleController {

	private final RoleService roleService;
	private final UserManagementService userService;

	@GetMapping("/list")
	public Map<String, Object> roleList(@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size, @RequestParam(defaultValue = "0") int statusIndex,
			@RequestParam(defaultValue = "") String search) {

		Page<RoleRequest> rolePage = roleService.roleList(page, size, statusIndex, search);

		Map<String, Object> response = new HashMap<>();
		response.put("data", rolePage.getContent());
		response.put("totalElements", rolePage.getTotalElements());
		return response;
	}

	@GetMapping("/get/{roleId}")
	public ResponseEntity<?> getRole(@PathVariable Integer roleId) {
		return roleService.getRoleById(roleId);
	}

	@GetMapping("/active")
	public List<RoleResponse> getActiveRoles() {
		return roleService.getActiveRoles();
	}

	@PostMapping("/save-roles")
	public ResponseEntity<?> saveRoles(@RequestBody RoleRequest request) {
		return roleService.saveRoles(request);
	}
	
	
	@DeleteMapping("/delete/{roleId}/{userId}")
	public ResponseEntity<ResponseApi<String>> deleteRole(@PathVariable Integer roleId,
	                                                      @RequestParam(defaultValue = "0") Integer createdBy) {
	    return roleService.deleteRole(roleId, createdBy);
	}
	
	
	@GetMapping("/getUserManagementDetails/{roleId}")
	public ResponseEntity<?> getUserById(@PathVariable int roleId) {
		RoleEntity user = userService.getRoleById(roleId);
		if (user != null) {
			return ResponseEntity.ok(user);
		} else {
			return ResponseEntity.notFound().build();
		}
	}

}
