package com.webelement.taskapp.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.webelement.taskapp.dto.RoleResponse;
import com.webelement.taskapp.repo.RoleRepository;

@Service
public class RoleService {
	
	@Autowired
	private RoleRepository roleRepository;

	public List<RoleResponse> getActiveRoles() {
	    return roleRepository.findActiveRoles();
	}

}
