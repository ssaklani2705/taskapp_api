package com.webelement.taskapp.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.webelement.taskapp.dto.GenericRecurringDTO;
import com.webelement.taskapp.dto.TaskCategoryDropdownProjection;
import com.webelement.taskapp.entity.GenericRecurringEntity;

@Repository
public interface GenericRecurringRepository extends JpaRepository<GenericRecurringEntity, Integer> {

	Optional<GenericRecurringEntity> findById(Integer recurringId);

//	@Query(value = "SELECT new com.webelement.taskapp.dto.GenericRecurringDTO(" + "r.genericRecurringId, "
//			+ "r.forValue, " + "r.date, " + "r.day, " + "r.description, " + "r.month, " + "r.status, " + "r.taskCatId, "
//			+ "tc.name, " + "r.title, " + "r.type, " + "r.priority, " + "r.time) " + "FROM GenericRecurringEntity r "
//			+ "LEFT JOIN TaskCategoryEntity tc " + "ON r.taskCatId = tc.taskcategoryId "
//			+ "WHERE r.genericRecurringId > 0 " + "AND (:status IS NULL OR r.status = :status) "
//			+ "AND (:priority IS NULL OR :priority = 0 OR r.priority = :priority) " + "AND ( " + ":isAdmin = 'Y' "
//			+ "OR :designationId IN (1, 2) " + "OR ( " + ":serviceId IS NOT NULL " + "AND EXISTS ( "
//			+ "SELECT tc2.taskcategoryId " + "FROM TaskCategoryEntity tc2 " + "WHERE tc2.taskcategoryId = r.taskCatId "
//			+ "AND tc2.serviceId = :serviceId " + "AND tc2.categoryType = 2 " + ") " + ") " + "OR ( "
//			+ ":serviceId IS NULL " + "AND :designationId NOT IN (1, 2) " + "AND ( " + ":loginType = 'manager' "
//			+ "OR ( " + ":loginType <> 'manager' " + "AND FUNCTION('FIND_IN_SET', " + "CAST(r.taskCatId AS string), "
//			+ "(SELECT u.taskcategoryIds " + "FROM UserLoginEntity u " + "WHERE u.userId = :userId) " + ") > 0 " + ") "
//			+ ") " + ") " + ") " + "AND (:type IS NULL OR r.type = :type) "
//			+ "AND (:taskCatId IS NULL OR r.taskCatId = :taskCatId) "
//			+ "AND (:forValue IS NULL OR r.forValue = :forValue) " + "AND ( " + ":search IS NULL " + "OR :search = '' "
//			+ "OR LOWER(r.title) LIKE LOWER(CONCAT('%', :search, '%')) "
//			+ "OR LOWER(r.description) LIKE LOWER(CONCAT('%', :search, '%')) " + ") "
//			+ "ORDER BY r.status ASC, r.regDate DESC", countQuery = "SELECT COUNT(r.genericRecurringId) "
//					+ "FROM GenericRecurringEntity r " + "LEFT JOIN TaskCategoryEntity tc "
//					+ "ON r.taskCatId = tc.taskcategoryId " + "WHERE r.genericRecurringId > 0 "
//					+ "AND (:status IS NULL OR r.status = :status) "
//					+ "AND (:priority IS NULL OR :priority = 0 OR r.priority = :priority) " + "AND ( "
//					+ ":isAdmin = 'Y' " + "OR :designationId IN (1, 2) " + "OR ( " + ":serviceId IS NOT NULL "
//					+ "AND EXISTS ( " + "SELECT tc2.taskcategoryId " + "FROM TaskCategoryEntity tc2 "
//					+ "WHERE tc2.taskcategoryId = r.taskCatId " + "AND tc2.serviceId = :serviceId "
//					+ "AND tc2.categoryType = 2 " + ") " + ") " + "OR ( " + ":serviceId IS NULL "
//					+ "AND :designationId NOT IN (1, 2) " + "AND ( " + ":loginType = 'manager' " + "OR ( "
//					+ ":loginType <> 'manager' " + "AND FUNCTION('FIND_IN_SET', " + "CAST(r.taskCatId AS string), "
//					+ "(SELECT u.taskcategoryIds " + "FROM UserLoginEntity u " + "WHERE u.userId = :userId) " + ") > 0 "
//					+ ") " + ") " + ") " + ") " + "AND (:type IS NULL OR r.type = :type) "
//					+ "AND (:taskCatId IS NULL OR r.taskCatId = :taskCatId) "
//					+ "AND (:forValue IS NULL OR r.forValue = :forValue) " + "AND ( " + ":search IS NULL "
//					+ "OR :search = '' " + "OR LOWER(r.title) LIKE LOWER(CONCAT('%', :search, '%')) "
//					+ "OR LOWER(r.description) LIKE LOWER(CONCAT('%', :search, '%')) " + ")")
//	Page<GenericRecurringDTO> findGenericRecurringDetails(Pageable pageable, @Param("status") Short status,
//			@Param("search") String search, @Param("type") Short type, @Param("taskCatId") Integer taskCatId,
//			@Param("forValue") Integer forValue, @Param("isAdmin") String isAdmin, @Param("loginType") String loginType,
//			@Param("userId") Integer userId, @Param("priority") Integer priority,
//			@Param("designationId") Integer designationId, @Param("serviceId") Integer serviceId);
	
	@Query(
		    value = "SELECT new com.webelement.taskapp.dto.GenericRecurringDTO("
		            + "r.genericRecurringId, "
		            + "r.forValue, "
		            + "r.date, "
		            + "r.day, "
		            + "r.description, "
		            + "r.month, "
		            + "r.status, "
		            + "r.taskCatId, "
		            + "tc.name, "
		            + "r.title, "
		            + "r.type, "
		            + "r.priority, "
		            + "r.time) "
		            + "FROM GenericRecurringEntity r "
		            + "LEFT JOIN TaskCategoryEntity tc "
		            + "ON r.taskCatId = tc.taskcategoryId "
		            + "WHERE r.genericRecurringId > 0 "
		            + "AND (:status IS NULL OR r.status = :status) "
		            + "AND (:priority IS NULL OR :priority = 0 OR r.priority = :priority) "
		            + "AND (:isAdmin = 'Y' OR tc.serviceId = :serviceId) "
		            + "AND (:type IS NULL OR r.type = :type) "
		            + "AND (:taskCatId IS NULL OR r.taskCatId = :taskCatId) "
		            + "AND (:forValue IS NULL OR r.forValue = :forValue) "
		            + "AND ("
		            + "    :search IS NULL "
		            + "    OR :search = '' "
		            + "    OR LOWER(r.title) LIKE LOWER(CONCAT('%', :search, '%')) "
		            + "    OR LOWER(r.description) LIKE LOWER(CONCAT('%', :search, '%')) "
		            + ") "
		            + "ORDER BY r.status ASC, r.regDate DESC",

		    countQuery = "SELECT COUNT(r.genericRecurringId) "
		            + "FROM GenericRecurringEntity r "
		            + "LEFT JOIN TaskCategoryEntity tc "
		            + "ON r.taskCatId = tc.taskcategoryId "
		            + "WHERE r.genericRecurringId > 0 "
		            + "AND (:status IS NULL OR r.status = :status) "
		            + "AND (:priority IS NULL OR :priority = 0 OR r.priority = :priority) "
		            + "AND (:isAdmin = 'Y' OR tc.serviceId = :serviceId) "
		            + "AND (:type IS NULL OR r.type = :type) "
		            + "AND (:taskCatId IS NULL OR r.taskCatId = :taskCatId) "
		            + "AND (:forValue IS NULL OR r.forValue = :forValue) "
		            + "AND ("
		            + "    :search IS NULL "
		            + "    OR :search = '' "
		            + "    OR LOWER(r.title) LIKE LOWER(CONCAT('%', :search, '%')) "
		            + "    OR LOWER(r.description) LIKE LOWER(CONCAT('%', :search, '%')) "
		            + ")"
		)
		Page<GenericRecurringDTO> findGenericRecurringDetails(
		        Pageable pageable,
		        @Param("status") Short status,
		        @Param("search") String search,
		        @Param("type") Short type,
		        @Param("taskCatId") Integer taskCatId,
		        @Param("forValue") Integer forValue,
		        @Param("isAdmin") String isAdmin,
		        @Param("serviceId") Integer serviceId,
		        @Param("priority") Integer priority
		);

	@Modifying
	@Query("UPDATE GenericRecurringEntity u " + "SET u.status = :status "
			+ "WHERE u.genericRecurringId = :genericRecurringId")
	int deleteGenericRecurring(@Param("status") Short status, @Param("genericRecurringId") Integer genericRecurringId);

	@Query("SELECT new com.webelement.taskapp.dto.GenericRecurringDTO(" + "r.genericRecurringId, " + "r.forValue, "
			+ "r.date, " + "r.day, " + "r.description, " + "r.month, " + "r.status, " + "r.taskCatId, " + "tc.name, "
			+ "r.title, " + "r.type, " + "r.priority, " + "r.time) " + "FROM GenericRecurringEntity r "
			+ "LEFT JOIN TaskCategoryEntity tc " + "ON r.taskCatId = tc.taskcategoryId "
			+ "WHERE r.genericRecurringId = :genericRecurringId")
	GenericRecurringDTO getGenericRecurringById(@Param("genericRecurringId") Integer genericRecurringId);


	boolean existsByTitleIgnoreCaseAndStatusInAndGenericRecurringIdNot(String title, List<Short> statuses,
            Integer genericRecurringId);
    boolean existsByTitleIgnoreCaseAndStatusIn(String title, List<Short> statuses);
	
    @Query("SELECT DISTINCT " + "tc.taskcategoryId AS taskcategoryId, " + "tc.name AS name, "
            + "tc.departmentId AS departmentId, " + "d.name AS departmentName " + "FROM GenericRecurringEntity r "
            + "JOIN TaskCategoryEntity tc ON r.taskCatId = tc.taskcategoryId "
            + "LEFT JOIN DepartmentEntity d ON tc.departmentId = d.departmentId " + "WHERE r.status IN (1, 2, 3) "
            + "AND r.taskCatId IS NOT NULL " + "ORDER BY tc.name ASC")
    List<TaskCategoryDropdownProjection> findTaskCategoriesUsedInGenericRecurring();
    
//    @Query("SELECT DISTINCT " + "tc.taskcategoryId AS taskcategoryId, " + "tc.name AS name, "
//            + "tc.departmentId AS departmentId, " + "d.name AS departmentName " + "FROM GenericRecurringEntity r "
//            + "JOIN TaskCategoryEntity tc ON r.taskCatId = tc.taskcategoryId "
//            + "LEFT JOIN DepartmentEntity d ON tc.departmentId = d.departmentId " + "WHERE r.status IN (1, 2, 3) "
//            + "AND r.taskCatId IS NOT NULL " + "AND EXISTS ( " + "SELECT 1 FROM TaskEntity t "
//            + "LEFT JOIN ClientEntity c ON c.clientId = t.clientId " + "WHERE t.taskCategoryId = tc.taskcategoryId "
//            + "AND ( "
//            // ---- HOD ----
//            + "( " + ":isHod = 'Y' " + "AND EXISTS ( " + "SELECT 1 FROM UserLoginEntity h "
//            + "WHERE h.userId = :userId " + "AND CONCAT(',', REPLACE(h.taskcategoryIds, ' ', ''), ',') "
//            + "LIKE CONCAT('%,', t.taskCategoryId, ',%') " + ") " + ") "
//            // ---- MANAGER ----
//            + "OR ( " + ":loginType = 'manager' " + "AND ( " + "t.assignedTo = :userId " + "OR t.addedBy = :userId "
//            + "OR c.managerId = :userId " + ") " + ") "
//            // ---- ADMIN / OTHERS ----
//            + "OR ( " + ":loginType <> 'manager' " + "AND ( " + ":isAdmin = 'Y' " + "OR t.assignedTo = :userId "
//            + "OR t.addedBy = :userId " + "OR ( " + ":isAdmin <> 'Y' "
//            + "AND (t.assignedTo = 0 OR t.assignedTo IS NULL) " + "AND EXISTS ( " + "SELECT 1 FROM UserLoginEntity ul "
//            + "WHERE ul.userId = :userId " + "AND CONCAT(',', ul.taskcategoryIds, ',') "
//            + "LIKE CONCAT('%,', t.taskCategoryId, ',%') " + "                    ) " + ") " + ") " + ") " + ") " + ") "
//            + "ORDER BY tc.name ASC")
//    List<TaskCategoryDropdownProjection> findTaskCategoriesUsedInGenericRecurring(@Param("userId") Integer userId,
//            @Param("loginType") String loginType, @Param("isAdmin") String isAdmin, @Param("isHod") String isHod);

    @Query("SELECT DISTINCT "
    	    + "tc.taskcategoryId AS taskcategoryId, "
    	    + "tc.name AS name, "
    	    + "tc.departmentId AS departmentId, "
    	    + "d.name AS departmentName "
    	    + "FROM GenericRecurringEntity r "
    	    + "JOIN TaskCategoryEntity tc ON r.taskCatId = tc.taskcategoryId "
    	    + "LEFT JOIN DepartmentEntity d ON tc.departmentId = d.departmentId "
    	    + "WHERE r.status IN (1, 2, 3) "
    	    + "AND r.taskCatId IS NOT NULL "
    	    + "AND ( "
    	    // ---- ADMIN: sees every category used in generic recurring ----
    	    + "  (:isAdmin = 'Y' AND :loginType <> 'manager') "
    	    + "  OR EXISTS ( "
    	    + "    SELECT 1 FROM TaskEntity t "
    	    + "    LEFT JOIN ClientEntity c ON c.clientId = t.clientId "
    	    + "    WHERE t.taskCategoryId = tc.taskcategoryId "
    	    + "    AND ( "
    	    // ---- HOD ----
    	    + "      (:isHod = 'Y' AND EXISTS ( "
    	    + "         SELECT 1 FROM UserLoginEntity h "
    	    + "         WHERE h.userId = :userId "
    	    + "         AND CONCAT(',', REPLACE(h.taskcategoryIds, ' ', ''), ',') "
    	    + "             LIKE CONCAT('%,', t.taskCategoryId, ',%'))) "
    	    // ---- MANAGER ----
    	    + "      OR (:loginType = 'manager' AND (t.assignedTo = :userId OR t.addedBy = :userId OR c.managerId = :userId)) "
    	    // ---- OTHERS (non-admin) ----
    	    + "      OR (:loginType <> 'manager' AND (t.assignedTo = :userId OR t.addedBy = :userId "
    	    + "          OR ((t.assignedTo = 0 OR t.assignedTo IS NULL) AND EXISTS ( "
    	    + "              SELECT 1 FROM UserLoginEntity ul "
    	    + "              WHERE ul.userId = :userId "
    	    + "              AND CONCAT(',', REPLACE(ul.taskcategoryIds, ' ', ''), ',') "
    	    + "                  LIKE CONCAT('%,', t.taskCategoryId, ',%'))))) "
    	    + "    ) "
    	    + "  ) "
    	    + ") "
    	    + "ORDER BY tc.name ASC")
    	List<TaskCategoryDropdownProjection> findTaskCategoriesUsedInGenericRecurring(
    	    @Param("userId") Integer userId,
    	    @Param("loginType") String loginType,
    	    @Param("isAdmin") String isAdmin,
    	    @Param("isHod") String isHod);
}
