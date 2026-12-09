package com.webelement.taskapp.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.webelement.taskapp.dto.RoleResponse;
import com.webelement.taskapp.entity.RoleEntity;
import com.webelement.taskapp.entity.UserLoginEntity;

public interface RoleRepository extends JpaRepository<RoleEntity, Integer> {

	@Query("SELECT new com.webelement.taskapp.dto.RoleResponse(r.roleId, r.name) "
			+ "FROM RoleEntity r WHERE r.status = 1")
	List<RoleResponse> findActiveRoles();

	boolean existsByNameIgnoreCaseAndRoleIdNot(String trim, int excludeId);

	boolean existsByNameIgnoreCaseAndRoleIdNotAndStatusNot(String name, Integer roleId, Integer status);

	@EntityGraph(attributePaths = "permissions")
	@Query("SELECT r FROM RoleEntity r WHERE r.roleId = :roleId")
	Optional<RoleEntity> findWithPermissions(@Param("roleId") Integer roleId);

	// paged list: deliberately NO entity graph (see note below)
	@Query(value = "SELECT r FROM RoleEntity r " + " " + "WHERE  (:statusIndex = 0 OR r.status = :statusIndex) "
			+ "AND (:search = '' OR LOWER(r.name) LIKE LOWER(CONCAT('%', :search, '%'))) " + "ORDER BY r.status,r.sequence,r.name ASC")
	Page<RoleEntity> findBasicRoleInfo(Pageable pageable, @Param("statusIndex") int statusIndex,
			@Param("search") String search);

	@Query("SELECT u FROM RoleEntity u WHERE u.roleId = :roleId ")
	RoleEntity getRoleById(@Param("roleId") int roleId);

	@Query(value = "SELECT DISTINCT i_roleid " + "FROM t_userlogin " + "WHERE i_roleid IS NOT NULL "
			+ "AND i_roleid = :roleId", nativeQuery = true)
	List<Integer> findDistinctRoleIds(@Param("roleId") Integer roleId);
}
