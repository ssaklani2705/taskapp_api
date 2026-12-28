package com.webelement.taskapp.repo;

import java.sql.Timestamp;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import javax.transaction.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.webelement.taskapp.dto.ClientAssignmentUserDTO;
import com.webelement.taskapp.dto.ReportingPersonDTO;
import com.webelement.taskapp.dto.TaskCategoryDTO;
import com.webelement.taskapp.dto.UserActiveDTO;
import com.webelement.taskapp.dto.UserClientCountDTO;
import com.webelement.taskapp.dto.UserInfo;
import com.webelement.taskapp.entity.UserLoginEntity;

@Repository
public interface UserLoginRepository extends JpaRepository<UserLoginEntity, Integer> {
	
	boolean existsByGreatHrEmpIdIgnoreCase(String greatHrEmpId);
	boolean existsByGreatHrEmpIdIgnoreCaseAndUserIdNot(String greatHrEmpId, Integer userId);

	@Query("SELECT u.taskcategoryIds FROM UserLoginEntity u WHERE u.userId = :userId")
	String findTaskcategoryIdsByUserId(@Param("userId") Integer userId);

	@Query(value = "SELECT GROUP_CONCAT(DISTINCT tc.i_taskcategoryid) " + "FROM t_client c "
			+ "JOIN t_plan p ON p.i_planid = c.i_planid " + "JOIN t_taskcategory tc "
			+ "ON FIND_IN_SET(tc.i_serviceid, p.s_serviceids) > 0 " + "WHERE c.i_clientid = :clientId "
			+ "AND tc.i_status = 1", nativeQuery = true)
	String findTaskcategoryIdsByClientId(@Param("clientId") Integer clientId);


	@Query("SELECT new com.webelement.taskapp.dto.TaskCategoryDTO("
			+ "tc.taskcategoryId, tc.name, tc.departmentId, d.name, tc.duedatetime) " + "FROM TaskCategoryEntity tc "
			+ "LEFT JOIN DepartmentEntity d ON d.departmentId = tc.departmentId " + "WHERE tc.status = :status "
			+ "AND tc.taskcategoryId IN :ids " + "AND LOWER(TRIM(tc.name)) <> 'admin task'")
	List<TaskCategoryDTO> findByIdsWithDepartment(@Param("status") Integer status, @Param("ids") List<Integer> ids);

	@Query(value = "SELECT COUNT(*) FROM t_userlogin "
			+ "WHERE FIND_IN_SET(:departmentId, s_departmentids) > 0", nativeQuery = true)
	long countUsersByDepartmentId(@Param("departmentId") Integer departmentId);

	default boolean existsByDepartmentId(Integer departmentId) {
		return countUsersByDepartmentId(departmentId) > 0;
	}

	boolean existsByDesignationIdAndStatusNot(Integer designationId, Integer status);

	@Query(value = "SELECT " + "u.i_userid, " + "u.s_firstname, " + "u.s_email, " + "u.s_mobileno, "
			+ "CURRENT_DATE() <= u.d_expirydate AS d_expirydate, "
			+ "u.s_permission,u.s_taskcategoryIds AS taskcategoryIds, "
			+ "d.s_name AS designationName,u.s_ishod as isHod " + "FROM t_userlogin u "
			+ "LEFT JOIN t_designation d ON d.i_designationid = u.i_designationid " + "WHERE u.i_status = 1 "
			+ "AND u.s_email = :email " + "AND u.s_password = :password " + "AND ( "
			+ "    (:logintype = 'manager' AND u.i_designationid = 1) " + "    OR "
			+ "    (:logintype <> 'manager' AND u.i_designationid <> 1) " + ")", nativeQuery = true)
	List<Map<String, Object>> findActiveLogin(@Param("email") String email, @Param("password") String password,
			@Param("logintype") String logintype);

	@Query(value = "SELECT s_email, s_password FROM t_userlogin WHERE i_status = 1 AND s_email = :email", nativeQuery = true)
	List<Map<String, Object>> findLoginByEmail(@Param("email") String email);

	@EntityGraph(attributePaths = { "company", "companyShift","roles","services" })
	@Query("SELECT u FROM UserLoginEntity u WHERE u.userId = :userId")
	UserLoginEntity getUserById(@Param("userId") int userId);

	@Query("SELECT new com.webelement.taskapp.dto.UserInfo("
			+ "u.userId, u.firstName, u.email, u.mobileNo, u.status, u.permission, u.departmentIdsCsv, "
			+ "de.name, u.isHod, u.weeklyOff, c.companyName, c.companyId, cs.shiftName, cs.fromTime, cs.toTime, "
			+ "r.name, sv.name,rp.firstName,u.serviceId,u.expiryDate) "
			+ "FROM UserLoginEntity u " + "LEFT JOIN CompanyEntity c ON c.companyId = u.companyId "
			+ "LEFT JOIN CompanyShiftEntity cs ON cs.shiftId = u.shiftId "
			+ "LEFT JOIN DesignationEntity de ON de.designationId = u.designationId "
			+ "LEFT JOIN RoleEntity r ON r.roleId = u.roleId "
			+ "LEFT JOIN ServiceEntity sv ON sv.serviceId = u.serviceId " 
			 + "LEFT JOIN UserLoginEntity rp ON rp.userId = u.reportingPersonId "
			+ "WHERE u.userId > 0 "
			+ "AND (:companyId = 0 OR u.companyId = :companyId) " + "AND (:shiftId = 0 OR u.shiftId = :shiftId) "
			+ "AND (:roleId = 0 OR u.roleId = :roleId) "
			+ "AND (:serviceId = 0 OR u.serviceId = :serviceId) "
			+ "AND (:statusIndex = 0 OR u.status = :statusIndex) "
			+ "AND (:departmentId = 0 OR FIND_IN_SET(CAST(:departmentId AS string), u.departmentIdsCsv) > 0) "
			+ "AND (:designationId = 0 OR u.designationId = :designationId) "
			+ "AND (:reportingPersonId = 0 OR u.reportingPersonId = :reportingPersonId) "   // NEW
			+ "AND (:weeklyOff = 0 OR u.weeklyOff = :weeklyOff) " + "AND (:search IS NULL OR :search = '' "
			+ "OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(u.mobileNo) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR EXISTS (SELECT 1 FROM DepartmentEntity dx "
			+ "           WHERE FIND_IN_SET(CAST(dx.departmentId AS string), u.departmentIdsCsv) > 0 "
			+ "           AND LOWER(dx.name) LIKE LOWER(CONCAT('%', :search, '%')))) "
			+ "ORDER BY u.status, u.regDate DESC, u.firstName")
	Page<UserInfo> findBasicUserInfo(Pageable pageable, @Param("statusIndex") int statusIndex,
			@Param("search") String search, @Param("departmentId") int departmentId,
			@Param("designationId") int designationId, @Param("weeklyOff") int weeklyOff,
			@Param("companyId") Integer companyId, @Param("shiftId") Integer shiftId,
			@Param("roleId") Integer roleId, @Param("serviceId") Integer serviceId,
			@Param("reportingPersonId") Integer reportingPersonId);
	
	@Query("SELECT u.userId FROM UserLoginEntity u WHERE u.email = :email")
	Optional<Integer> findUserIdByEmail(@Param("email") String email); // fetch only userId

	@Query("SELECT u FROM UserLoginEntity u WHERE u.email = :email AND u.status NOT IN (2, 3) "
			+ "AND FIND_IN_SET('1', u.departmentIdsCsv) = 0 AND u.designationId <> 1")
	Optional<UserLoginEntity> findByEmailExcludeStatuses(@Param("email") String email);

	@Query("SELECT u FROM UserLoginEntity u WHERE u.email = :email AND u.status NOT IN (2, 3) "
			+ "AND FIND_IN_SET('1', u.departmentIdsCsv) > 0 AND u.designationId = 1 ORDER BY u.userId DESC")
	Optional<UserLoginEntity> findByEmailExcludeStatuses1(@Param("email") String email);

	@Query(value = "SELECT DATE_FORMAT(t.ts_regdate, '%d-%m-%Y %h:%i %p') AS entryDate, REPLACE(CONCAT_WS(' ', u.s_firstname), '  ', ' ') AS name, t.s_action AS action, t.i_userid AS userId, t.s_flag AS flag FROM t_transaction t LEFT JOIN t_userlogin u ON u.i_userid = t.i_userid WHERE t.i_moduleid = :moduleId AND t.s_action NOT LIKE '%Log%' AND (:recordId IS NULL OR t.i_recordid = :recordId)  order by t.ts_regdate desc", nativeQuery = true)
	List<Object[]> getTransactionLogs(@Param("moduleId") int moduleId, @Param("recordId") Integer recordId);

	@Transactional
	@Modifying
	@Query("UPDATE UserLoginEntity u " + "SET u.password = :password, " + "    u.sentLinkDate = :linksentdate, "
			+ "    u.modDate = CURRENT_TIMESTAMP " + "WHERE u.email = :username")
	int updateForgotPasswordLink(@Param("username") String username, @Param("password") String password,
			@Param("linksentdate") Timestamp linksentdate);

	@Query("SELECT u.userId FROM UserLoginEntity u " + "WHERE u.email = :email " + "AND u.userId = :userId "
			+ "AND u.status = 1 " + "AND u.sentLinkDate > CURRENT_TIMESTAMP")
	Optional<Integer> checkURLValidity(@Param("email") String email, @Param("userId") Integer userId);

	@Query("SELECT u.userId FROM UserLoginEntity u WHERE u.email = :email AND u.status = :status")
	Optional<Integer> findUserIdByEmailAndStatus(@Param("email") String email, @Param("status") int status);

	@Transactional
	@Modifying
	@Query("UPDATE UserLoginEntity u " + "SET u.password = :password, " + "    u.sentLinkDate = :linksentdate, "
			+ "    u.modDate = CURRENT_TIMESTAMP " + "WHERE u.userId = :userId")
	int updateForgotPassword(@Param("userId") Integer userId, @Param("password") String password,
			@Param("linksentdate") Timestamp linksentdate);

//	@Query(value = "SELECT M.i_moduleid, M.s_name, M.i_type, P1.s_add, P1.s_edit, P1.s_delete, P1.s_approve, P1.s_adminapprove, P1.s_view,P1.s_exportexcel  FROM t_module AS M \r\n"
//			+ "LEFT JOIN (SELECT P.i_moduleid, P.s_view, P.s_add, P.s_edit, P.s_delete, P.s_approve, P.s_adminapprove, P.i_userid,P.s_exportexcel FROM t_permisson AS P \r\n"
//			+ "WHERE i_userid = :userid ) AS P1 ON (M.i_moduleid = P1.i_moduleid) WHERE M.i_status = 1 ORDER BY M.i_type, M.i_sequence, M.s_name ", nativeQuery = true)
//	List<Map<String, Object>> getModuleListByName(@Param("userid") int userid);
	
	@Query(value = "SELECT M.i_moduleid, M.s_name, M.i_type, P1.s_add, P1.s_edit, P1.s_delete, P1.s_approve, P1.s_adminapprove, P1.s_view,P1.s_exportexcel,M.i_sequence  FROM t_module AS M \r\n"
			+ "LEFT JOIN (SELECT P.i_moduleid, P.s_view, P.s_add, P.s_edit, P.s_delete, P.s_approve, P.s_adminapprove, P.i_userid,P.s_exportexcel FROM t_permisson AS P \r\n"
			+ "WHERE i_roleid = :roleid ) AS P1 ON (M.i_moduleid = P1.i_moduleid) WHERE M.i_status = 1 ORDER BY M.i_type, M.i_sequence, M.s_name ", nativeQuery = true)
	List<Map<String, Object>> getModuleListByName(@Param("roleid") int roleid);

	@Query(value = "SELECT P1.i_userid AS userId, M.i_moduleid AS moduleId, M.s_name AS name, M.i_type AS type, P1.s_add AS addPer, P1.s_edit AS editPer, P1.s_delete AS deletePer, P1.s_approve AS approvePer, P1.s_adminapprove AS adminApprovePer, P1.s_view AS viewPer,P1.s_exportexcel AS exportExcel, M.i_sequence FROM t_module M LEFT JOIN (SELECT P.i_moduleid, P.i_userid, P.s_view, P.s_add, P.s_edit, P.s_delete, P.s_approve, P.s_adminapprove,P.s_exportexcel FROM t_permisson P WHERE P.i_userid = :userId) P1 ON M.i_moduleid = P1.i_moduleid WHERE M.i_status = 1 and  M.i_moduleid!=-1 ORDER BY M.i_type, M.i_sequence, M.s_name", nativeQuery = true)
	List<Object[]> getModulePermissions(@Param("userId") int userId);

	@Query(value = "SELECT  COUNT(*) as count FROM t_userlogin WHERE s_email = :email AND i_status IN (1,2) AND  (:userId = 0 OR i_userid != :userId)", nativeQuery = true)
	int checkDuplicacy(@Param("userId") int userId, @Param("email") String email);

	@Transactional
	@Modifying
	@Query("UPDATE UserLoginEntity u " + "SET u.status = :status " + "WHERE u.userId = :userId")
	int deleteUser(@Param("status") int status, @Param("userId") int userId);

	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName) "
			+ "FROM UserLoginEntity u WHERE u.status = 1 order by u.firstName asc")
	List<UserActiveDTO> findActiveUsers(int clientId);

//	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName) "
//			+ "FROM UserLoginEntity u WHERE u.status = 1 ORDER BY u.firstName ASC")
//	List<UserActiveDTO> findAllUsers();
	
	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName) "
	        + "FROM UserLoginEntity u "
	        + "LEFT JOIN DesignationEntity d ON u.designationId = d.designationId "
	        + "WHERE u.status = 1 "
	        + "ORDER BY "
//	        + "CASE WHEN d.sequence IS NULL THEN 1 ELSE 0 END ASC, "
	        + "d.sequence ASC, "
	        + "u.firstName ASC")
	List<UserActiveDTO> findAllUsers();

	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName, u.isHod) "
			+ "FROM UserLoginEntity u " + "WHERE u.status = 1 " + "AND ( " + "    ( " + "        :userType = 2 "
			+ "        AND u.userId = ( " + "            SELECT c.managerId " + "            FROM ClientEntity c "
			+ "            WHERE c.clientId = :clientId " + "        ) " + "    ) " + "    OR " + "    ( "
			+ "        (:userType = 1 OR :userType IS NULL) "
			+ "        AND (:systemFlag <> 1 OR u.isHod IS NULL OR u.isHod <> 'Y') "
			+ "        AND (u.weeklyOff IS NULL OR u.weeklyOff NOT IN (:weeklyOffDays)) " + "        AND ( "
			// route 1: this client's own manager
//        + "            u.userId = ( "
//        + "                SELECT c.managerId "
//        + "                FROM ClientEntity c "
//        + "                WHERE c.clientId = :clientId "
//        + "            ) "
			// route 1: this client's own manager (not for system-generated tasks)
			+ "            ( :systemFlag <> 1 " + "              AND u.userId = ( "
			+ "                SELECT c.managerId " + "                FROM ClientEntity c "
			+ "                WHERE c.clientId = :clientId " + "              ) " + "            ) "
			// route 2: category match, but NOT a manager of any client
			+ "            OR ( " + "                FUNCTION('FIND_IN_SET', :categoryId, u.taskcategoryIds) > 0 "
			+ "                AND FUNCTION('FIND_IN_SET', '1', u.departmentIdsCsv) = 0 "
			+ "                AND NOT EXISTS ( " + "                    SELECT 1 FROM ClientEntity c2 "
			+ "                    WHERE c2.managerId = u.userId " + "                ) " + "            ) "
			+ "        ) " + "        AND ( " + "            :userType IS NULL " + "            OR ( "
			+ "                :userType = 1 "
			+ "                AND (u.designationId IS NULL OR u.designationId <> 1) " + "            ) " + "        ) "
			+ "    ) " + ") " + "ORDER BY u.firstName ASC")
	List<UserActiveDTO> findActiveUsers(@Param("clientId") int clientId, @Param("categoryId") int categoryId,
			@Param("weeklyOffDays") Set<Short> weeklyOffDays, @Param("systemFlag") int systemFlag,
			@Param("userType") Integer userType);

	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName) "
			+ "FROM UserLoginEntity u WHERE u.status = 1 order by u.firstName asc")
	List<UserActiveDTO> findActiveUsers();

	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName) " + "FROM UserLoginEntity u "
			+ "WHERE " + " EXISTS ( " + "     SELECT 1 FROM TaskEntity t "
			+ "     LEFT JOIN ClientEntity c ON c.clientId = t.clientId " + "     WHERE (t.assignedTo = u.userId) "
			+ "     AND ( "

			// ---- HOD: tasks of own task categories ----
			+ "          ( " + "               :isHod = 'Y' " + "               AND EXISTS ( "
			+ "                    SELECT 1 FROM UserLoginEntity h " + "                    WHERE h.userId = :userId "
			+ "                    AND CONCAT(',', REPLACE(h.taskcategoryIds, ' ', ''), ',') "
			+ "                        LIKE CONCAT('%,', t.taskCategoryId, ',%') " + "               ) "
			+ "          ) "

			// ---- MANAGER ----
			+ "          OR ( " + "               :loginType = 'manager' " + "               AND ( "
			+ "                    t.assignedTo = :userId " + "                    OR t.addedBy = :userId "
			+ "                    OR c.managerId = :userId " + "               ) " + "          ) "

			// ---- ADMIN / OTHERS ----
			+ "          OR ( " + "               :loginType <> 'manager' " + "               AND ( "
			+ "                    :isAdmin = 'Y' " + "                    OR t.assignedTo = :userId "
			+ "                    OR t.addedBy = :userId OR t.buddyId = :userId " + "                    OR ( "
			+ "                         :isAdmin <> 'Y' "
			+ "                         AND (t.assignedTo = 0 OR t.assignedTo IS NULL) "
			+ "                         AND EXISTS ( "
			+ "                              SELECT 1 FROM UserLoginEntity ul "
			+ "                              WHERE ul.userId = :userId "
			+ "                              AND CONCAT(',', ul.taskcategoryIds, ',') "
			+ "                                  LIKE CONCAT('%,', t.taskCategoryId, ',%') "
			+ "                         ) " + "                    ) " + "               ) " + "          ) "
			+ "     ) " + ") " + "ORDER BY u.firstName ASC")
	List<UserActiveDTO> findActiveUsersForIndex(@Param("userId") Integer userId, @Param("loginType") String loginType,
			@Param("isAdmin") String isAdmin, @Param("isHod") String isHod);

	@Query("SELECT COUNT(t) " + "FROM TaskEntity t " + "LEFT JOIN ClientEntity c ON c.clientId = t.clientId "
			+ "WHERE (t.assignedTo = 0 OR t.assignedTo IS NULL) " + "AND ( " + "     ( :loginType = 'manager' "
			+ "       AND ( t.addedBy = :userId OR c.managerId = :userId ) ) " + "     OR "
			+ "     ( :loginType <> 'manager' " + "       AND ( " + "            :isAdmin = 'Y' "
			+ "            OR t.addedBy = :userId " + "            OR EXISTS ( "
			+ "                 SELECT 1 FROM UserLoginEntity ul " + "                 WHERE ul.userId = :userId "
			+ "                 AND CONCAT(',', ul.taskcategoryIds, ',') "
			+ "                     LIKE CONCAT('%,', t.taskCategoryId, ',%') " + "            ) " + "       ) ) "
			+ ")")
	long countUnassignedTasksForIndex(@Param("userId") Integer userId, @Param("loginType") String loginType,
			@Param("isAdmin") String isAdmin);

	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName) "
			+ "FROM UserLoginEntity u WHERE u.status = 1 " + "AND u.designationId = 1 " + "order by u.firstName asc")
	List<UserActiveDTO> findActiveManager();

	Optional<UserLoginEntity> findByEmailAndStatus(String email, int status);

	@Query("SELECT u.userId FROM UserLoginEntity u WHERE LOWER(TRIM(u.firstName)) = LOWER(TRIM(:name))")
	List<Integer> findIdsByName(@Param("name") String name);

	@Query("SELECT u.userId FROM UserLoginEntity u WHERE LOWER(u.email) = LOWER(:email)")
	Optional<Integer> findIdByEmail(@Param("email") String email);

	@Query("SELECT u.userId FROM UserLoginEntity u " + "WHERE LOWER(u.email) = LOWER(:email) "
			+ "AND u.designationId = 1 " + "AND u.status = 1")
	Optional<Integer> findSocietyManagerIdByEmail(@Param("email") String email);

	@Query(value = "SELECT COUNT(*) FROM t_userlogin " + "WHERE i_status = 1 "
			+ "AND CONCAT(',', s_taskcategoryIds, ',') LIKE CONCAT('%,', :taskcategoryId, ',%')", nativeQuery = true)
	Integer countActiveUsersUsingTaskCategory(@Param("taskcategoryId") Integer taskcategoryId);

	@Query(value = "SELECT COUNT(*) FROM t_userlogin u WHERE u.i_status = 1 AND u.s_taskcategoryIds IS NOT NULL "
			+ "AND ( u.s_taskcategoryIds = :taskCategoryId OR u.s_taskcategoryIds LIKE CONCAT(:taskCategoryId, ',%') "
			+ "OR u.s_taskcategoryIds LIKE CONCAT('%,', :taskCategoryId) OR u.s_taskcategoryIds LIKE CONCAT('%,', :taskCategoryId, ',%') )", nativeQuery = true)
	long countEmployeesByTaskCategoryIdForTask(@Param("taskCategoryId") Integer taskCategoryId);

	@Query(value = "SELECT COUNT(*) FROM t_userlogin u " + "WHERE u.i_status = 1 "
			+ "AND (u.s_ishod IS NULL OR u.s_ishod <> 'Y') " + "AND u.s_taskcategoryIds IS NOT NULL " + "AND ( "
			+ "    u.s_taskcategoryIds = CAST(:taskCategoryId AS CHAR) "
			+ "    OR u.s_taskcategoryIds LIKE CONCAT(CAST(:taskCategoryId AS CHAR), ',%') "
			+ "    OR u.s_taskcategoryIds LIKE CONCAT('%,', CAST(:taskCategoryId AS CHAR)) "
			+ "    OR u.s_taskcategoryIds LIKE CONCAT('%,', CAST(:taskCategoryId AS CHAR), ',%') "
			+ ")", nativeQuery = true)
	long countEmployeesByTaskCategoryId(@Param("taskCategoryId") Integer taskCategoryId);

	@Query(value = "SELECT s_password FROM t_userlogin WHERE i_userid = :userId", nativeQuery = true)
	String findPasswordByUserId(Integer userId);

	@Query("SELECT u.userId FROM UserLoginEntity u WHERE u.email = :email AND u.userId = :userId AND u.status = 1")
	Optional<Integer> findUserIdByEmailAndStatusAndUserId(@Param("email") String email,
			@Param("userId") Integer userId);

	@Query(value = "SELECT u.i_userid, u.s_firstname, u.s_email, u.s_mobileno, "
			+ "CURRENT_DATE() <= u.d_expirydate AS d_expirydate, "
			+ "u.i_roleid AS i_roleid, "
			+ "r.s_admin AS s_permission, "
			+ "d.s_name AS designationName, "
			+ "u.s_password AS storedPassword,d.i_designationid AS i_designationid, u.i_serviceid AS i_serviceid,dp.s_name as departMentName "
			+ "FROM t_userlogin u "
			+ "LEFT JOIN t_designation d ON d.i_designationid = u.i_designationid "
			+ "LEFT JOIN t_department dp ON dp.i_departmentid = u.s_departmentids "
			+ "LEFT JOIN t_role r ON r.i_roleid = u.i_roleid AND r.i_status = 1 "
			+ "WHERE u.i_status = 1 AND u.s_email = :email", nativeQuery = true)
	List<Map<String, Object>> findActiveLoginByEmail(@Param("email") String email);

	
	@Query("SELECT u.reportingPersonId FROM UserLoginEntity u " + "WHERE u.userId = :userId "
			+ "AND u.designationId = :designationId " + "AND u.status = 1")
	Integer findReportingPersonId(@Param("userId") Integer userId, @Param("designationId") Integer designationId);

	@Modifying
	@Transactional
	@Query(value = "UPDATE t_userlogin SET s_password = :hash WHERE i_userid = :userId", nativeQuery = true)
	int updatePasswordHash(@Param("userId") int userId, @Param("hash") String hash);

	@Query(value = "SELECT u.i_userid, u.s_firstname, u.s_email, u.s_mobileno, "
			+ "FROM t_userlogin u LEFT JOIN t_designation d ON d.i_designationid = u.i_designationid "
			+ "WHERE u.i_status = 1 AND u.s_email = :email AND ( "
			+ "(:logintype = 'manager' AND u.i_designationid = 1) OR "
			+ "(:logintype <> 'manager' AND u.i_designationid <> 1) )", nativeQuery = true)
	List<Map<String, Object>> findActiveEmail(@Param("email") String email);
	
	
	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName) "
			+ "FROM UserLoginEntity u WHERE u.status = 1 AND u.designationId = :designationId "
			+ "AND (:serviceId = 0 OR u.serviceId = :serviceId) "
			+ "AND (:excludeUserId = 0 OR u.userId <> :excludeUserId) ORDER BY u.firstName ASC")
	List<UserActiveDTO> findReportingCandidates(@Param("designationId") Integer designationId,
			@Param("serviceId") Integer serviceId, @Param("excludeUserId") Integer excludeUserId);
	
	
	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName) " + "FROM UserLoginEntity u "
			+ "WHERE u.designationId = :designationId " + "AND u.status = 1 " + "ORDER BY u.firstName ASC")
	List<UserActiveDTO> getUsersByDesignation(@Param("designationId") Integer designationId);

	@Query("SELECT u.userId FROM UserLoginEntity u " + "WHERE LOWER(TRIM(u.email)) = LOWER(TRIM(:email)) "
			+ "AND u.designationId = :designationId " + "AND u.status = 1")
	Optional<Integer> findActiveUserIdByEmailAndDesignation(@Param("email") String email,
			@Param("designationId") Integer designationId);
	

	@Query(value = "SELECT i_userid FROM t_userlogin WHERE i_reportingpersonid = :id AND i_status = 1", nativeQuery = true)
	List<Integer> findUserIdsByReportingId(@Param("id") Integer id);

//	@Query(value = "SELECT i_userid FROM t_userlogin WHERE i_reportingpersonid IN (:ids) AND i_status = 1 ", nativeQuery = true)
//	List<Integer> findUserIdsByReportingIds(@Param("ids") Collection<Integer> ids);
	
	@Query(value = "SELECT u.i_userid "
	        + "FROM t_userlogin u "
	        + "LEFT JOIN t_designation d "
	        + "ON u.i_designationid = d.i_designationid "
	        + "WHERE u.i_reportingpersonid IN (:ids) "
	        + "AND u.i_status = 1 "
	        + "ORDER BY COALESCE(d.i_sequence, 999999) ASC, "
	        + "u.s_firstname ASC",
	        nativeQuery = true)
	List<Integer> findUserIdsByReportingIds(
	        @Param("ids") Collection<Integer> ids);
	
	
	// all active users that hold the given designation
	@Query("SELECT u.userId FROM UserLoginEntity u "
	     + "WHERE u.designationId = :designationId AND u.status = 1")
	List<Integer> findUserIdsByDesignationId(@Param("designationId") Integer designationId);
	
	@Query(value = "SELECT i_designationid FROM t_userlogin WHERE i_userid = :userId",
		       nativeQuery = true)
		Integer findDesignationIdByUserId(@Param("userId") Integer userId);
	
	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName) "
			+ "FROM UserLoginEntity u WHERE u.status = 1 AND u.designationId IN :designationIds "
			+ "ORDER BY u.firstName ASC")
	List<UserActiveDTO> findAllReportingCandidates(@Param("designationIds") Collection<Integer> designationIds);
	
//	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName) "
//		     + "FROM UserLoginEntity u "
//		     + "JOIN DesignationEntity d ON d.designationId = u.designationId "
//		     + "WHERE u.status = 1 AND u.designationId IN :designationIds "
//		     + "AND (:serviceId = 0 "
//		     + "     OR u.designationId IN :commonDesignationIds "
//		     + "     OR u.serviceId = :serviceId) "
//		     + "ORDER BY d.sequence ASC, u.firstName ASC")
//		List<UserActiveDTO> findAllReportingCandidates(
//		        @Param("designationIds") Collection<Integer> designationIds,
//		        @Param("commonDesignationIds") Collection<Integer> commonDesignationIds,
//		        @Param("serviceId") Integer serviceId);
	
	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName) "
		     + "FROM UserLoginEntity u "
		     + "JOIN DesignationEntity d ON d.designationId = u.designationId "
		     + "WHERE u.status = 1 AND u.designationId IN :designationIds "
		     + "AND (:serviceId = 0 "
		     + "     OR u.designationId IN :commonDesignationIds "
		     + "     OR (u.designationId = :directorDesignationId AND u.serviceId IN :directorServiceIds) "
		     + "     OR (u.designationId <> :directorDesignationId AND u.serviceId = :serviceId)) "
		     + "ORDER BY d.sequence ASC, u.firstName ASC")
		List<UserActiveDTO> findAllReportingCandidates(
		        @Param("designationIds") Collection<Integer> designationIds,
		        @Param("commonDesignationIds") Collection<Integer> commonDesignationIds,
		        @Param("directorDesignationId") Integer directorDesignationId,
		        @Param("directorServiceIds") Collection<Integer> directorServiceIds,
		        @Param("serviceId") Integer serviceId);
	
	
	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName) " + "FROM UserLoginEntity u "
			+ "WHERE u.designationId = :designationId " + "AND u.reportingPersonId = :reportingPersonId "
			+ "AND u.status = 1 " + "ORDER BY u.firstName ASC")
	List<UserActiveDTO> getExecutivesByTL(@Param("designationId") Integer designationId,
			@Param("reportingPersonId") Integer reportingPersonId);
	
	//New Added 09
	// Assigned To on Add Task
	@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName, u.isHod) "
		    + "FROM UserLoginEntity u WHERE u.status = 1 "
		    + "AND (u.weeklyOff IS NULL OR u.weeklyOff NOT IN (:weeklyOffDays)) "
		    + "AND ( (:tlId > 0 AND (u.userId = :tlId OR u.reportingPersonId = :tlId)) "
		    + "      OR (:tlId = 0 AND u.designationId IN :designationIds "
		    + "          AND FUNCTION('FIND_IN_SET', :categoryId, u.taskcategoryIds) > 0) ) "
		    + "ORDER BY u.firstName ASC")
		List<UserActiveDTO> findAssignableUsers(@Param("categoryId") int categoryId,
		        @Param("weeklyOffDays") Set<Short> weeklyOffDays, @Param("tlId") int tlId,
		        @Param("designationIds") Collection<Integer> designationIds);

		@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName, u.isHod) "
		    + "FROM UserLoginEntity u, TaskEntity t WHERE t.taskId = :taskId AND u.status = 1 "
		    + "AND u.userId <> COALESCE(t.assignedTo, 0) "
		    + "AND ( (:tlId > 0 AND (u.userId = :tlId OR u.reportingPersonId = :tlId)) "
		    + "      OR (:tlId = 0 AND u.designationId IN :designationIds "
		    + "          AND FUNCTION('FIND_IN_SET', t.taskCategoryId, u.taskcategoryIds) > 0) ) "
		    + "ORDER BY u.firstName ASC")
		List<UserActiveDTO> findReassignableUsers(@Param("taskId") Integer taskId, @Param("tlId") int tlId,
		        @Param("designationIds") Collection<Integer> designationIds);
		
		@Query(value = "SELECT " + "ts.s_name AS serviceName, " + "tu.s_firstname AS userName, "
				+ "COALESCE(t1.ct, 0) AS crmClientCount, " + "COALESCE(t2.ct, 0) AS accClientCount "
				+ "FROM t_userlogin tu " + "LEFT JOIN t_service ts ON tu.i_serviceid = ts.i_serviceid " + "LEFT JOIN ( "
				+ "    SELECT i_crm_tl, COUNT(*) AS ct " + "    FROM t_client " + "    WHERE i_status = 1 "
				+ "    GROUP BY i_crm_tl " + ") t1 ON tu.i_userid = t1.i_crm_tl " + "LEFT JOIN ( "
				+ "    SELECT i_acc_tl, COUNT(*) AS ct " + "    FROM t_client " + "    WHERE i_status = 1 "
				+ "    GROUP BY i_acc_tl " + ") t2 ON tu.i_userid = t2.i_acc_tl " + "WHERE tu.i_status = 1 "
				+ "AND tu.i_designationid IN (6, 8) " + "AND (:search IS NULL OR :search = '' "
				+ "OR LOWER(tu.s_firstname) LIKE LOWER(CONCAT('%', :search, '%'))) "
				+ "AND (:serviceId = 0 OR tu.i_serviceid = :serviceId) "
				+ "AND (:hasUserIds = FALSE OR tu.i_userid IN (:userIds)) " // new
				+ "ORDER BY tu.s_firstname", countQuery = "SELECT COUNT(*) " + "FROM t_userlogin tu "
						+ "WHERE tu.i_status = 1 " + "AND tu.i_designationid IN (6, 8) "
						+ "AND (:search IS NULL OR :search = '' "
						+ "OR LOWER(tu.s_firstname) LIKE LOWER(CONCAT('%', :search, '%'))) "
						+ "AND (:serviceId = 0 OR tu.i_serviceid = :serviceId) "
						+ "AND (:hasUserIds = FALSE OR tu.i_userid IN (:userIds))", // new
				nativeQuery = true)
		Page<UserClientCountDTO> findUserClientCounts(Pageable pageable, @Param("search") String search,
				@Param("serviceId") Integer serviceId, @Param("hasUserIds") boolean hasUserIds,
				@Param("userIds") List<Integer> userIds);
		
		// CRM TLs first, followed by Accounts TLs
		@Query("SELECT u.userId AS userId, u.firstName AS firstName " + "FROM UserLoginEntity u "
				+ "WHERE u.designationId IN (6, 8) " + "AND u.status = 1 "
				+ "ORDER BY CASE WHEN u.designationId = 6 THEN 0 ELSE 1 END, " + "u.firstName ASC")
		List<ClientAssignmentUserDTO> findAssignmentTeamLeaders();


		// Find selected TL
		Optional<UserLoginEntity> findByUserIdAndStatus(Integer userId, int status);


		// Find executives reporting to selected TL
		@Query("SELECT u.userId AS userId, u.firstName AS firstName " + "FROM UserLoginEntity u "
				+ "WHERE u.designationId = :executiveDesignationId " + "AND u.reportingPersonId = :tlId "
				+ "AND u.status = 1 " + "ORDER BY u.firstName ASC")
		List<ClientAssignmentUserDTO> findExecutivesByTl(@Param("tlId") Integer tlId,
				@Param("executiveDesignationId") Integer executiveDesignationId);
		
		@Query("SELECT new com.webelement.taskapp.dto.UserActiveDTO(u.userId, u.firstName, u.isHod) "
		        + "FROM UserLoginEntity u WHERE u.status = 1 "
		        + "AND (u.weeklyOff IS NULL OR u.weeklyOff NOT IN (:weeklyOffDays)) "
		        + "AND (u.userId = :directorId "
		        + "     OR u.reportingPersonId = :directorId "
		        + "     OR u.reportingPersonId IN (SELECT t.userId FROM UserLoginEntity t "
		        + "                                WHERE t.reportingPersonId = :directorId AND t.status = 1)) "
		        + "ORDER BY u.firstName ASC")
		List<UserActiveDTO> findDirectorTeam(@Param("directorId") int directorId,
		        @Param("weeklyOffDays") Set<Short> weeklyOffDays);
		
		
		@Query("SELECT u FROM UserLoginEntity u "
			     + "WHERE u.status = 1 "
			     + "AND u.designationId BETWEEN 3 AND 11 "
			     + "ORDER BY u.designationId, u.firstName")
			List<UserLoginEntity> findActiveDirectorTlExecutives();
		
		// loginRepository
		List<UserLoginEntity> findByReportingPersonIdAndDesignationIdAndStatusAndUserIdNot(
				Integer reportingPersonId, Integer designationId, int status, Integer userId);

		List<UserLoginEntity> findByReportingPersonIdAndStatus(Integer reportingPersonId, int status);
		
		
		//CHANGES FOR DELETED USER
		// Paste inside the UserLoginRepository interface.
		//
		// New imports for the top of the file:
		//   import javax.persistence.LockModeType;
		//   import org.springframework.data.jpa.repository.Lock;

			// ===================== DELETE USER + REASSIGN =====================

			// locks the row so the same user cannot be deleted twice at once
//			@Lock(LockModeType.PESSIMISTIC_WRITE)
			@Query("SELECT u FROM UserLoginEntity u WHERE u.userId = :userId AND u.status <> 3")
			Optional<UserLoginEntity> findForDelete(@Param("userId") Integer userId);

			// ---- reporting users ----
			@Query("SELECT COUNT(u) FROM UserLoginEntity u WHERE u.reportingPersonId = :id AND u.status <> 3")
			long countReportees(@Param("id") Integer id);

			@Modifying
			@Query("UPDATE UserLoginEntity u SET u.reportingPersonId = :newId "
					+ "WHERE u.reportingPersonId = :id AND u.status <> 3")
			int reassignReportees(@Param("id") Integer id, @Param("newId") Integer newId);

			// ---- tasks ----
			@Query("SELECT COUNT(t) FROM TaskEntity t "
					+ "WHERE (t.assignedTo = :id OR t.addedBy = :id OR t.buddyId = :id) AND t.taskStatus IN :open")
			long countOpenTasks(@Param("id") Integer id, @Param("open") Collection<Short> open);

			@Modifying
			@Query("UPDATE TaskEntity t SET t.assignedTo = :newId WHERE t.assignedTo = :id AND t.taskStatus IN :open")
			int reassignAssignedTo(@Param("id") Integer id, @Param("newId") Integer newId,
					@Param("open") Collection<Short> open);

			@Modifying
			@Query("UPDATE TaskEntity t SET t.addedBy = :newId WHERE t.addedBy = :id AND t.taskStatus IN :open")
			int reassignAddedBy(@Param("id") Integer id, @Param("newId") Integer newId,
					@Param("open") Collection<Short> open);

			@Modifying
			@Query("UPDATE TaskEntity t SET t.buddyId = :newId WHERE t.buddyId = :id AND t.taskStatus IN :open")
			int reassignBuddy(@Param("id") Integer id, @Param("newId") Integer newId,
					@Param("open") Collection<Short> open);

			// ---- clients (6 = CRM TL, 7 = CRM Exec, 8 = Accounts TL, 9 = Accounts Exec) ----
			@Query(value = "SELECT COUNT(*) FROM t_client WHERE (:designationId = 6 AND i_crm_tl = :id) "
					+ "OR (:designationId = 7 AND i_crm_executive = :id) "
					+ "OR (:designationId = 8 AND i_acc_tl = :id) "
					+ "OR (:designationId = 9 AND i_acc_executive = :id)", nativeQuery = true)
			long countAssignedClients(@Param("id") Integer id, @Param("designationId") Integer designationId);

			@Modifying
			@Query(value = "UPDATE t_client SET i_crm_tl = :newId WHERE i_crm_tl = :id", nativeQuery = true)
			int reassignCrmTl(@Param("id") Integer id, @Param("newId") Integer newId);

			@Modifying
			@Query(value = "UPDATE t_client SET i_crm_executive = :newId WHERE i_crm_executive = :id", nativeQuery = true)
			int reassignCrmExecutive(@Param("id") Integer id, @Param("newId") Integer newId);

			@Modifying
			@Query(value = "UPDATE t_client SET i_acc_tl = :newId WHERE i_acc_tl = :id", nativeQuery = true)
			int reassignAccountTl(@Param("id") Integer id, @Param("newId") Integer newId);

			@Modifying
			@Query(value = "UPDATE t_client SET i_acc_executive = :newId WHERE i_acc_executive = :id", nativeQuery = true)
			int reassignAccountExecutive(@Param("id") Integer id, @Param("newId") Integer newId);
			
			@Query(value = "SELECT i_serviceid FROM t_userlogin WHERE i_userid = :userId", nativeQuery = true)
			Integer findServiceIdByUserId(@Param("userId") Integer userId);
}