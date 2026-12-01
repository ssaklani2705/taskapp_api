package com.webelement.taskapp.service.impl;

import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.transaction.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.webelement.taskapp.Exceptions.ApiException;
import com.webelement.taskapp.Mapper.RoleMapper;
import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.dto.ModulePermissionDTO;
import com.webelement.taskapp.dto.RoleRequest;
import com.webelement.taskapp.dto.RoleResponse;
import com.webelement.taskapp.entity.PermissionEntity;
import com.webelement.taskapp.entity.RoleEntity;
import com.webelement.taskapp.repo.PermissionRepo;
import com.webelement.taskapp.repo.RoleRepository;
import com.webelement.taskapp.service.RoleService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {
	private final RoleRepository roleRepository;
	private HttpServletRequest httpRequest;
	private final CommonFunction commonFunction;
	private final PermissionRepo permissionRepo;

	private final RoleMapper roleMapper;

	@Override
	public List<RoleResponse> getActiveRoles() {
		return roleRepository.findActiveRoles();

	}

	@Override
	public Page<RoleRequest> roleList(int page, int size, int statusIndex, String search) {
		String text = search == null ? "" : search.trim();

		Page<RoleEntity> pageData = roleRepository.findBasicRoleInfo(PageRequest.of(page, size), statusIndex, text);

		return pageData.map(roleMapper::toRequest);
	}

	@Override
	public ResponseEntity<ResponseApi<String>> deleteRole(Integer roleId, Integer createdBy) {

		System.err.println("roleId => " + roleId + "" + "createdBy " + createdBy);

		RoleEntity role = roleRepository.findById(roleId)
				.filter(r -> !Integer.valueOf(3).equals(r.getStatus()))
				.orElseThrow(() -> ApiException.notFound("Role not found"));

		List<Integer> roleIds = roleRepository.findDistinctRoleIds(roleId);

		if (!roleRepository.findDistinctRoleIds(roleId).isEmpty()) {
			throw ApiException.conflictedException("This role is in use.");
		}

		roleRepository.save(role.toBuilder().status(3).moddate(new Timestamp(System.currentTimeMillis())).build());

		commonFunction.createHistoryAccess(createdBy, commonFunction.resolveClientIp(httpRequest),
				commonFunction.getLocalIp(), "Delete Role", 23, roleId, -1);

		return ResponseEntity.ok(new ResponseApi<>(true, "Success", "Role deleted successfully"));
	}

	@Override
	@Transactional
	public ResponseEntity<?> saveRoles(RoleRequest request) {

		if (request.getName() == null || request.getName().trim().isEmpty()) {
			return ResponseEntity.badRequest().body(new ResponseApi<>(false, "Role name is required", "Invalid"));
		}

		boolean isEdit = request.getRoleId() != null && request.getRoleId() > 0;
		int excludeId = isEdit ? request.getRoleId() : 0;

		if (roleRepository.existsByNameIgnoreCaseAndRoleIdNotAndStatusNot(request.getName().trim(), excludeId, 3)) {
			throw ApiException.conflictedException(
					isEdit ? "Role name already used by another role" : "Role already exists");
		}

		RoleEntity role;
		if (isEdit) {
			RoleEntity existing = roleRepository.findById(request.getRoleId()).orElse(null);
			if (existing == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body(new ResponseApi<>(false, "Role not found", "NotFound"));
			}
			role = roleMapper.updateEntity(existing, request); // changed line
		} else {
			role = roleMapper.toEntity(request);
		}

		RoleEntity saved = roleRepository.save(role);

		permissionRepo.deleteByRoleId(saved.getRoleId());

		if (!"Y".equalsIgnoreCase(request.getAdmin()) && request.getModule() != null) {
			List<PermissionEntity> perms = request.getModule().stream().filter(roleMapper::hasAnyPermission)
					.map(m -> roleMapper.toPermissionEntity(saved.getRoleId(), m))
					.collect(java.util.stream.Collectors.toList());
			permissionRepo.saveAll(perms);
		}

		commonFunction.createHistoryAccess(request.getCreatedBy(), commonFunction.resolveClientIp(httpRequest),
				commonFunction.getLocalIp(), isEdit ? "Update Role" : "Add Role", 23, saved.getRoleId(), -1);

		return ResponseEntity.ok(
				new ResponseApi<>(true, "Success", isEdit ? "Role updated successfully" : "Role added successfully"));
	}

	@Override
	public ResponseEntity<?> getRoleById(Integer roleId) {
		RoleEntity role = roleRepository.findWithPermissions(roleId).orElse(null);
		if (role == null) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(new ResponseApi<>(false, "Role not found", "NotFound"));
		}
		List<PermissionEntity> permissions = permissionRepo.findByRoleId(roleId);

		Map<String, Object> response = new HashMap<>();
		response.put("data", roleMapper.toRequestWithModules(role));
		return ResponseEntity.ok(response);

	}

}
