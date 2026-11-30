package com.webelement.taskapp.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.webelement.taskapp.dto.RoleResponse;
import com.webelement.taskapp.entity.RoleEntity;

public interface RoleRepository extends JpaRepository<RoleEntity, Integer>{
	
	@Query("SELECT new com.webelement.taskapp.dto.RoleResponse(r.roleId, r.name) "
	         + "FROM RoleEntity r WHERE r.status = 1")
	    List<RoleResponse> findActiveRoles();

}
