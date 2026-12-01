package com.webelement.taskapp.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.dto.RoleRequest;
import com.webelement.taskapp.dto.RoleResponse;
import com.webelement.taskapp.dto.UserInfo;
import com.webelement.taskapp.entity.DepartmentEntity;
import com.webelement.taskapp.entity.UserLoginEntity;
import com.webelement.taskapp.repo.RoleRepository;
import com.webelement.taskapp.repo.TaskRepository;
import com.webelement.taskapp.repo.UserLoginRepository;

import lombok.RequiredArgsConstructor;

public interface RoleService {
	public List<RoleResponse> getActiveRoles();
	public Page<RoleRequest> roleList(int page, int size, int statusIndex, String search);
	public ResponseEntity<ResponseApi<String>> deleteRole(Integer roleId,Integer createdBy);
	public ResponseEntity<?> saveRoles(RoleRequest request);
	ResponseEntity<?> getRoleById(Integer roleId);
	
	
}
