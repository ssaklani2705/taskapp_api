package com.webelement.taskapp.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.webelement.taskapp.dto.RoleResponse;
import com.webelement.taskapp.repo.RoleRepository;
import com.webelement.taskapp.repo.TaskRepository;
import com.webelement.taskapp.repo.UserLoginRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RoleService {
	
	private final RoleRepository roleRepository;

	public List<RoleResponse> getActiveRoles() {
	    return roleRepository.findActiveRoles();
	}

}
