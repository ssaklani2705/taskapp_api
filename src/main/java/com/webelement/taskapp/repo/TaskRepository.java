package com.webelement.taskapp.repo;

import org.springframework.data.domain.Pageable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.persistence.LockModeType;
import javax.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.webelement.taskapp.dto.DepartmentFilterProjection;
import com.webelement.taskapp.dto.TaskDetailsDTO;
import com.webelement.taskapp.dto.TaskEditDTO;
import com.webelement.taskapp.dto.TaskRatingSummaryProjection;
import com.webelement.taskapp.entity.TaskEntity;

public interface TaskRepository extends JpaRepository<TaskEntity, Integer> {

	@Query("SELECT DISTINCT c.clientId, c.name " + "FROM ClientEntity c " + "WHERE c.status = 1 " + "AND EXISTS ("
			+ "    SELECT 1 " + "    FROM TaskEntity t " + "    WHERE t.clientId = c.clientId "
			+ "    AND t.status = 1 " + "    AND (" + "        :isAdmin = 'Y' " + "        OR " + "        ("
			+ "            :loginType <> 'manager' " + "            AND (" + "                t.assignedTo = :userId "
			+ "                OR t.addedBy = :userId " + "                OR ("
			+ "                    :isAdmin <> 'Y' " + "                    AND EXISTS ("
			+ "                        SELECT 1 " + "                        FROM TaskCategoryEntity tc2 "
			+ "                        WHERE tc2.taskcategoryId = t.taskCategoryId "
			+ "                        AND EXISTS (" + "                            SELECT 1 "
			+ "                            FROM UserLoginEntity ul "
			+ "                            WHERE ul.userId = :userId "
			+ "                            AND CONCAT(',', ul.departmentIdsCsv, ',') "
			+ "                                LIKE CONCAT('%,', tc2.departmentId, ',%') " + "                        )"
			+ "                    )" + "                )" + "            )" + "        )" + "    )" + ")")
	List<Object[]> findDashboardClients(@Param("userId") Integer userId, @Param("isAdmin") String isAdmin,
			@Param("loginType") String loginType);

	Optional<TaskEntity> findByTaskId(Integer taskId);

	@Query("SELECT new com.webelement.taskapp.dto.TaskEditDTO(" + "t.taskId, " + "t.addedBy, " + "t.assignedTo, "
			+ "t.clientId, " + "t.closeRemarks, " + "t.date, " + "t.description, " + "t.fileName1, " + "t.fileName2, "
			+ "t.fileName3, " + "t.fileName4, " + "t.priority, " + "t.status, " + "t.taskCategoryId, " + "t.title, "
			+ "c.name, " + "tc.name, " + "u.firstName, " // assignedTo user
			+ "a.firstName, " // addedBy user
			+ "t.taskStatus," + "t.endDate,t.userType,t.buddyId, b.firstName, t.rating,t.closeDateTime " + ") " 
			+ "FROM TaskEntity t " + "LEFT JOIN ClientEntity c "
			+ "ON c.clientId = t.clientId " + "LEFT JOIN TaskCategoryEntity tc "
			+ "ON tc.taskcategoryId = t.taskCategoryId " + "LEFT JOIN UserLoginEntity u "
			+ "ON u.userId = t.assignedTo " + "LEFT JOIN UserLoginEntity a " + "ON a.userId = t.addedBy "
			+ "LEFT JOIN UserLoginEntity b " + "ON b.userId = t.buddyId "              // ADD
			+ "WHERE t.taskId = :taskId")
	Optional<TaskEditDTO> findTaskById(@Param("taskId") Integer taskId);

	@Query("SELECT new com.webelement.taskapp.dto.TaskDetailsDTO(" + "t.taskId, c.managerId, " + "c.name, " + "t.date, "
			+ "t.endDate, " + "tc.name, " + "COALESCE(u.firstName, '0'), " + "COALESCE(t.priority, 0), " + "t.status, "
			+ "t.title, " + "COALESCE(t.taskStatus, 0), " + "COALESCE(t.assignedTo, 0), " + "COALESCE(t.addedBy, 0), "
			+ "u1.firstName, " + "t.description, " + "t.clientId, " + "t.taskCategoryId,t.systemFlag,t.userType,t.buddyId, u2.firstName " + ") "
			+ "FROM TaskEntity t " + "LEFT JOIN ClientEntity c ON c.clientId = t.clientId "
			+ "LEFT JOIN TaskCategoryEntity tc ON tc.taskcategoryId = t.taskCategoryId "
			+ "LEFT JOIN UserLoginEntity u ON u.userId = t.assignedTo "
			+ "LEFT JOIN UserLoginEntity u1 ON u1.userId = t.addedBy "
			+ "LEFT JOIN UserLoginEntity u2 ON u2.userId = t.buddyId "
			+ "WHERE t.taskId > 0 "
			+ "AND (:taskId = 0 OR t.taskId = :taskId) "
			+ "AND (:hasAssignedToIds = 0 OR t.assignedTo IN (:assignedToIds)) "
			+ "AND (:statusIndex = 0 OR t.status = :statusIndex) " + "AND (" + "     :search IS NULL "
			+ "     OR :search = '' " + "     OR LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "     OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "     OR LOWER(tc.name) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "     OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))" + ") "
			+ "AND (:clientId = 0 OR t.clientId = :clientId) "
			+ "AND (:taskCategoryId = 0 OR t.taskCategoryId = :taskCategoryId) "
			+ "AND (:assignedTo = -1 "
			+ "     OR (:assignedTo = 0 AND (t.assignedTo = 0 OR t.assignedTo IS NULL)) "
			+ "     OR t.assignedTo = :assignedTo) "
			+ "AND (:assignedToMe = 0 OR t.assignedTo = :assignedToMe) "
			+ "AND (:assignedByMe = 0 OR t.addedBy = :assignedByMe) "
			+ "AND (:priority = 0 OR t.priority = :priority) " + "AND ( "
			+ "     -1 IN :taskStatusIds " + "     OR t.taskStatus IN :taskStatusIds "
			+ "     OR (-1 IN :taskStatusIds AND (t.assignedTo IS NULL OR t.assignedTo = 0)) " + ") "
			+ "AND (:fromDate IS NULL OR :fromDate = '' OR FUNCTION('DATE', t.date) >= FUNCTION('DATE', CAST(:fromDate AS date))) "
			+ "AND (:toDate IS NULL OR :toDate = '' OR FUNCTION('DATE', t.date) <= FUNCTION('DATE', CAST(:toDate AS date))) "
			+ "AND ( " + "     :dashboardFilter IS NULL " + "     OR :dashboardFilter = '' " + "     OR ( "
			+ "          :dashboardFilter = 'today' " + "          AND t.date >= :startOfToday "
			+ "          AND t.date < :startOfTomorrow " + "        ) " + "     OR ( "
			+ "          :dashboardFilter = 'week' " + "          AND (t.taskStatus IS NULL OR t.taskStatus <> 5) "
			+ "          AND t.date >= :startOfWeek " + "          AND t.date <= :endOfWeek " + "        ) "
			+ "     OR ( " + "          :dashboardFilter = 'overdue' "
			+ "          AND (t.taskStatus IS NULL OR t.taskStatus <> 5) " + "          AND tc.duedatetime IS NOT NULL "
			+ "          AND FUNCTION('TIMESTAMPADD', HOUR, "
			+ "               CAST(tc.duedatetime AS integer), t.date) < :currentTime " + "        ) " + ") "

			// ================= Access Control =================
			+ "AND ( "

			// ---- EXECUTIVE: assigned to him, buddy, or added by him ----
+ "     (:loginLevel = 4 AND ( "
+ "          t.assignedTo = :userId OR t.buddyId = :userId OR t.addedBy = :userId "
+ "          OR ((t.assignedTo = 0 OR t.assignedTo IS NULL) AND EXISTS ( "
+ "               SELECT 1 FROM UserLoginEntity ul "
+ "               WHERE ul.userId = :userId "
+ "               AND CONCAT(',', REPLACE(ul.taskcategoryIds, ' ', ''), ',') "
+ "                   LIKE CONCAT('%,', t.taskCategoryId, ',%'))))) "

			// ---- TL: own records and own executives' records ----
			+ "     OR (:loginLevel = 3 AND (t.assignedTo IN (:teamIds) "
			+ "          OR t.buddyId IN (:teamIds) "
			+ "          OR t.addedBy IN (:teamIds))) "

			// ---- DIRECTOR: own tasks, team tasks, HOD categories, own department(s) ----
			+ "     OR (:loginLevel = 2 AND ( "
			+ "          t.assignedTo = :userId OR t.addedBy = :userId OR t.buddyId = :userId "
			+ "          OR (:hasTeamIds = 1 AND (t.assignedTo IN (:teamIds) "
			+ "               OR t.buddyId IN (:teamIds) "
			+ "               OR t.addedBy IN (:teamIds))) "
			+ "          OR (:isHod = 'Y' AND EXISTS ( "
			+ "               SELECT 1 FROM UserLoginEntity h "
			+ "               WHERE h.userId = :userId "
			+ "               AND CONCAT(',', REPLACE(h.taskcategoryIds, ' ', ''), ',') "
			+ "                   LIKE CONCAT('%,', t.taskCategoryId, ',%'))) "
			+ "          OR EXISTS ( "
			+ "               SELECT 1 FROM UserLoginEntity d "
			+ "               WHERE d.userId = :userId "
			+ "               AND d.departmentIdsCsv IS NOT NULL AND d.departmentIdsCsv <> '' "
			+ "               AND CONCAT(',', REPLACE(d.departmentIdsCsv, ' ', ''), ',') "
			+ "                   LIKE CONCAT('%,', tc.departmentId, ',%')))) "

			// ---- CGM / Admin / others ----
			+ "     OR (:loginLevel NOT IN (2, 3, 4) AND ( "

			// HOD: all tasks of own task categories
			+ "          (:isHod = 'Y' AND EXISTS ( "
			+ "               SELECT 1 FROM UserLoginEntity h "
			+ "               WHERE h.userId = :userId "
			+ "               AND CONCAT(',', REPLACE(h.taskcategoryIds, ' ', ''), ',') "
			+ "                   LIKE CONCAT('%,', t.taskCategoryId, ',%'))) "

			// manager
			+ "          OR (:loginType = 'manager' AND ( "
			+ "               t.assignedTo = :userId OR t.addedBy = :userId OR c.managerId = :userId)) "

			// admin / others
			+ "          OR (:loginType <> 'manager' AND ( "
			+ "               :isAdmin = 'Y' "
			+ "               OR t.assignedTo = :userId OR t.buddyId = :userId OR t.addedBy = :userId "
			+ "               OR (:isAdmin <> 'Y' AND (t.assignedTo = 0 OR t.assignedTo IS NULL) "
			+ "                   AND EXISTS ( "
			+ "                        SELECT 1 FROM UserLoginEntity ul "
			+ "                        WHERE ul.userId = :userId "
			+ "                        AND CONCAT(',', ul.taskcategoryIds, ',') "
			+ "                            LIKE CONCAT('%,', t.taskCategoryId, ',%'))))) "

			// tasks of people under the logged-in user
			+ "          OR (:hasTeamIds = 1 AND t.assignedTo IN (:teamIds)) "
			+ "     )) "
			+ ") "
			+ "ORDER BY t.status ASC, t.date DESC, t.title ASC")
	Page<TaskDetailsDTO> findTaskDetails(PageRequest pageable, @Param("statusIndex") int statusIndex,
			@Param("search") String search, @Param("clientId") Integer clientId,
			@Param("taskCategoryId") Integer taskCategoryId, @Param("assignedTo") Integer assignedTo,
			@Param("priority") Integer priority, @Param("fromDate") String fromDate, @Param("toDate") String toDate,
			@Param("isAdmin") String isAdmin, @Param("userId") Integer userId,
			@Param("taskStatusIds") Set<Integer> taskStatusIds, @Param("loginType") String loginType,
			@Param("dashboardFilter") String dashboardFilter, @Param("startOfToday") LocalDateTime startOfToday,
			@Param("startOfTomorrow") LocalDateTime startOfTomorrow, @Param("startOfWeek") LocalDateTime startOfWeek,
			@Param("endOfWeek") LocalDateTime endOfWeek, @Param("currentTime") LocalDateTime currentTime,
			@Param("isHod") String isHod, @Param("taskId") Integer taskId, @Param("assignedToMe") Integer assignedToMe,
			@Param("assignedByMe") Integer assignedByMe, @Param("hasAssignedToIds") int hasAssignedToIds,
			@Param("assignedToIds") List<Integer> assignedToIds,
			@Param("hasTeamIds") int hasTeamIds, @Param("teamIds") List<Integer> teamIds,
			@Param("loginLevel") Integer loginLevel);
	
//	@Query("SELECT new com.webelement.taskapp.dto.TaskDetailsDTO(" + "t.taskId, c.managerId, " + "c.name, " + "t.date, "
//			+ "t.endDate, " + "tc.name, " + "COALESCE(u.firstName, '0'), " + "COALESCE(t.priority, 0), " + "t.status, "
//			+ "t.title, " + "COALESCE(t.taskStatus, 0), " + "COALESCE(t.assignedTo, 0), " + "COALESCE(t.addedBy, 0), "
//			+ "u1.firstName, " + "t.description, " + "t.clientId, " + "t.taskCategoryId,t.systemFlag,t.userType,t.buddyId, u2.firstName " + ") "
//			+ "FROM TaskEntity t " + "LEFT JOIN ClientEntity c ON c.clientId = t.clientId "
//			+ "LEFT JOIN TaskCategoryEntity tc ON tc.taskcategoryId = t.taskCategoryId "
//			+ "LEFT JOIN UserLoginEntity u ON u.userId = t.assignedTo "
//			+ "LEFT JOIN UserLoginEntity u1 ON u1.userId = t.addedBy " 
//			+ "LEFT JOIN UserLoginEntity u2 ON u2.userId = t.buddyId "
//			+ "WHERE t.taskId > 0 "
//			+ "AND (:taskId = 0 OR t.taskId = :taskId) " 
//			+ "AND (:hasAssignedToIds = 0 OR t.assignedTo IN (:assignedToIds)) "
//			+ "AND (:statusIndex = 0 OR t.status = :statusIndex) " + "AND (" + "     :search IS NULL "
//			+ "     OR :search = '' " + "     OR LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%')) "
//			+ "     OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) "
//			+ "     OR LOWER(tc.name) LIKE LOWER(CONCAT('%', :search, '%')) "
//			+ "     OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))" + ") "
//			+ "AND (:clientId = 0 OR t.clientId = :clientId) "
//			+ "AND (:taskCategoryId = 0 OR t.taskCategoryId = :taskCategoryId) "
//			+ "AND (:assignedTo = -1 "
//			+ "     OR (:assignedTo = 0 AND (t.assignedTo = 0 OR t.assignedTo IS NULL)) "
//			+ "     OR t.assignedTo = :assignedTo) "
//			+ "AND (:assignedToMe = 0 OR t.assignedTo = :assignedToMe) "
//			+ "AND (:assignedByMe = 0 OR t.addedBy = :assignedByMe) "
//			+ "AND (:priority = 0 OR t.priority = :priority) " + "AND ( "
//			+ "     -1 IN :taskStatusIds " + "     OR t.taskStatus IN :taskStatusIds "
//			+ "     OR (-1 IN :taskStatusIds AND (t.assignedTo IS NULL OR t.assignedTo = 0)) " + ") "
//			+ "AND (:fromDate IS NULL OR :fromDate = '' OR FUNCTION('DATE', t.date) >= FUNCTION('DATE', CAST(:fromDate AS date))) "
//			+ "AND (:toDate IS NULL OR :toDate = '' OR FUNCTION('DATE', t.date) <= FUNCTION('DATE', CAST(:toDate AS date))) "
//			+ "AND ( " + "     :dashboardFilter IS NULL " + "     OR :dashboardFilter = '' " + "     OR ( "
//			+ "          :dashboardFilter = 'today' " + "          AND t.date >= :startOfToday "
//			+ "          AND t.date < :startOfTomorrow " + "        ) " + "     OR ( "
//			+ "          :dashboardFilter = 'week' " + "          AND (t.taskStatus IS NULL OR t.taskStatus <> 5) "
//			+ "          AND t.date >= :startOfWeek " + "          AND t.date <= :endOfWeek " + "        ) "
//			+ "     OR ( " + "          :dashboardFilter = 'overdue' "
//			+ "          AND (t.taskStatus IS NULL OR t.taskStatus <> 5) " + "          AND tc.duedatetime IS NOT NULL "
//			+ "          AND FUNCTION('TIMESTAMPADD', HOUR, "
//			+ "               CAST(tc.duedatetime AS integer), t.date) < :currentTime " + "        ) " + ") "
//
//			// ================= Access Control =================
//			+ "AND ( "
//
//			// ---- EXECUTIVE: only assigned to him or he is buddy ----
//			+ "     (:loginLevel = 4 AND (t.assignedTo = :userId OR t.buddyId = :userId)) "
//
//			// ---- TL: own records and own executives' records ----
//			+ "     OR (:loginLevel = 3 AND (t.assignedTo IN (:teamIds) "
//			+ "          OR t.buddyId IN (:teamIds) "
//			+ "          OR t.addedBy IN (:teamIds))) "
//
//			// ---- DIRECTOR: only tasks of own department(s) ----
//			+ "     OR (:loginLevel = 2 AND EXISTS ( "
//			+ "          SELECT 1 FROM UserLoginEntity d "
//			+ "          WHERE d.userId = :userId "
//			+ "          AND CONCAT(',', REPLACE(d.departmentIdsCsv, ' ', ''), ',') "
//			+ "              LIKE CONCAT('%,', tc.departmentId, ',%'))) "
//
//			// ---- CGM / Admin / others ----
//			+ "     OR (:loginLevel NOT IN (2, 3, 4) AND ( "
//
//			// HOD: all tasks of own task categories
//			+ "          (:isHod = 'Y' AND EXISTS ( "
//			+ "               SELECT 1 FROM UserLoginEntity h "
//			+ "               WHERE h.userId = :userId "
//			+ "               AND CONCAT(',', REPLACE(h.taskcategoryIds, ' ', ''), ',') "
//			+ "                   LIKE CONCAT('%,', t.taskCategoryId, ',%'))) "
//
//			// manager
//			+ "          OR (:loginType = 'manager' AND ( "
//			+ "               t.assignedTo = :userId OR t.addedBy = :userId OR c.managerId = :userId)) "
//
//			// admin / others
//			+ "          OR (:loginType <> 'manager' AND ( "
//			+ "               :isAdmin = 'Y' "
//			+ "               OR t.assignedTo = :userId OR t.buddyId = :userId OR t.addedBy = :userId "
//			+ "               OR (:isAdmin <> 'Y' AND (t.assignedTo = 0 OR t.assignedTo IS NULL) "
//			+ "                   AND EXISTS ( "
//			+ "                        SELECT 1 FROM UserLoginEntity ul "
//			+ "                        WHERE ul.userId = :userId "
//			+ "                        AND CONCAT(',', ul.taskcategoryIds, ',') "
//			+ "                            LIKE CONCAT('%,', t.taskCategoryId, ',%'))))) "
//
//			// tasks of people under the logged-in user
//			+ "          OR (:hasTeamIds = 1 AND t.assignedTo IN (:teamIds)) "
//			+ "     )) "
//			+ ") "
//			+ "ORDER BY t.status ASC, t.date DESC, t.title ASC")
//	Page<TaskDetailsDTO> findTaskDetails(PageRequest pageable, @Param("statusIndex") int statusIndex,
//			@Param("search") String search, @Param("clientId") Integer clientId,
//			@Param("taskCategoryId") Integer taskCategoryId, @Param("assignedTo") Integer assignedTo,
//			@Param("priority") Integer priority, @Param("fromDate") String fromDate, @Param("toDate") String toDate,
//			@Param("isAdmin") String isAdmin, @Param("userId") Integer userId,
//			@Param("taskStatusIds") Set<Integer> taskStatusIds, @Param("loginType") String loginType,
//			@Param("dashboardFilter") String dashboardFilter, @Param("startOfToday") LocalDateTime startOfToday,
//			@Param("startOfTomorrow") LocalDateTime startOfTomorrow, @Param("startOfWeek") LocalDateTime startOfWeek,
//			@Param("endOfWeek") LocalDateTime endOfWeek, @Param("currentTime") LocalDateTime currentTime,
//			@Param("isHod") String isHod,@Param("taskId") Integer taskId,@Param("assignedToMe") Integer assignedToMe,
//			@Param("assignedByMe") Integer assignedByMe,@Param("hasAssignedToIds") int hasAssignedToIds,@Param("assignedToIds") List<Integer> assignedToIds,
//			@Param("hasTeamIds") int hasTeamIds, @Param("teamIds") List<Integer> teamIds,
//			@Param("loginLevel") Integer loginLevel);
	
	@Modifying
	@Transactional
	@Query("UPDATE TaskEntity t SET t.status = :status WHERE t.taskId = :taskId")
	int deleteTask(@Param("status") Short status, @Param("taskId") int taskId);

	List<TaskEntity> findByAssignedTo(Integer assignedTo);

	@Query("SELECT tc.duedatetime FROM TaskCategoryEntity tc WHERE tc.taskcategoryId = :taskCategoryId")
	String findDueTimeByTaskCategoryId(@Param("taskCategoryId") Integer taskCategoryId);

//	@EntityGraph(attributePaths = { "client", "taskCategory", "assignedUser", "assignedByUser" })
//	@Query("SELECT t " + "FROM TaskEntity t "
//			+ "WHERE t.status = 1 AND (:selectedClientId = 0 OR t.clientId = :selectedClientId) " + "AND ("
//			// ADMIN LOGIN
//			+ "    :isAdmin = 'Y' " + "    OR "
//			// HOD: all tasks of own task categories
//			+ "    (" + "        :isHod = 'Y' " + "        AND EXISTS (" + "            SELECT 1 "
//			+ "            FROM UserLoginEntity h " + "            WHERE h.userId = :userId "
//			+ "            AND CONCAT(',', REPLACE(h.taskcategoryIds, ' ', ''), ',') "
//			+ "                LIKE CONCAT('%,', t.taskCategoryId, ',%') " + "        )" + "    )" + "    OR "
//			// NON-MANAGER LOGIN
//			+ "    (" + "        :loginType <> 'manager' " + "        AND (" + "            t.assignedTo = :userId "
//			+ "            OR t.addedBy = :userId " + "            OR ("
//			+ "                :isAdmin <> 'Y' AND (t.assignedTo = 0 OR t.assignedTo IS NULL) "
//			+ "                AND EXISTS (" + "                    SELECT 1 "
//			+ "                    FROM TaskCategoryEntity tc2 "
//			+ "                    WHERE tc2.taskcategoryId = t.taskCategoryId " + "                    AND EXISTS ("
//			+ "                        SELECT 1 " + "                        FROM UserLoginEntity ul "
//			+ "                        WHERE ul.userId = :userId "
//			+ "                        AND CONCAT(',', ul.departmentIdsCsv, ',') "
//			+ "                            LIKE CONCAT('%,', tc2.departmentId, ',%') " + "                    )"
//			+ "                )" + "            )" + "        )" + "    )" + ") ORDER BY t.date DESC")
//	List<TaskEntity> findDashboardTasks(@Param("userId") Integer userId, @Param("isAdmin") String isAdmin,
//			@Param("loginType") String loginType, @Param("selectedClientId") Integer selectedClientId,
//			@Param("isHod") String isHod);
	
	@EntityGraph(attributePaths = { "client", "taskCategory", "assignedUser", "assignedByUser","buddyUser" })
	@Query("SELECT t FROM TaskEntity t "
		+ "LEFT JOIN ClientEntity c ON c.clientId = t.clientId "
		+ "LEFT JOIN TaskCategoryEntity tc ON tc.taskcategoryId = t.taskCategoryId "
		+ "WHERE t.status = 1 AND (:selectedClientId = 0 OR t.clientId = :selectedClientId) "
		+ "AND ( "

		// ---- EXECUTIVE: assigned to him, buddy, added by him, or unassigned in his categories ----
		+ "     (:loginLevel = 4 AND ( "
		+ "          t.assignedTo = :userId OR t.buddyId = :userId OR t.addedBy = :userId "
		+ "          OR ((t.assignedTo = 0 OR t.assignedTo IS NULL) AND EXISTS ( "
		+ "               SELECT 1 FROM UserLoginEntity ul "
		+ "               WHERE ul.userId = :userId "
		+ "               AND CONCAT(',', REPLACE(ul.taskcategoryIds, ' ', ''), ',') "
		+ "                   LIKE CONCAT('%,', t.taskCategoryId, ',%'))))) "

		// ---- TL: own and own executives' records ----
		+ "     OR (:loginLevel = 3 AND (t.assignedTo IN (:teamIds) "
		+ "          OR t.buddyId IN (:teamIds) OR t.addedBy IN (:teamIds))) "

		// ---- DIRECTOR: own, team, HOD categories, own department(s) ----
		+ "     OR (:loginLevel = 2 AND ( "
		+ "          t.assignedTo = :userId OR t.addedBy = :userId OR t.buddyId = :userId "
		+ "          OR (:hasTeamIds = 1 AND (t.assignedTo IN (:teamIds) "
		+ "               OR t.buddyId IN (:teamIds) OR t.addedBy IN (:teamIds))) "
		+ "          OR (:isHod = 'Y' AND EXISTS ( "
		+ "               SELECT 1 FROM UserLoginEntity h "
		+ "               WHERE h.userId = :userId "
		+ "               AND CONCAT(',', REPLACE(h.taskcategoryIds, ' ', ''), ',') "
		+ "                   LIKE CONCAT('%,', t.taskCategoryId, ',%'))) "
		+ "          OR EXISTS ( "
		+ "               SELECT 1 FROM UserLoginEntity d "
		+ "               WHERE d.userId = :userId "
		+ "               AND d.departmentIdsCsv IS NOT NULL AND d.departmentIdsCsv <> '' "
		+ "               AND CONCAT(',', REPLACE(d.departmentIdsCsv, ' ', ''), ',') "
		+ "                   LIKE CONCAT('%,', tc.departmentId, ',%')))) "

		// ---- CGM / System Admin / others ----
		+ "     OR (:loginLevel NOT IN (2, 3, 4) AND ( "
		+ "          :isAdmin = 'Y' "
		+ "          OR (:isHod = 'Y' AND EXISTS ( "
		+ "               SELECT 1 FROM UserLoginEntity h "
		+ "               WHERE h.userId = :userId "
		+ "               AND CONCAT(',', REPLACE(h.taskcategoryIds, ' ', ''), ',') "
		+ "                   LIKE CONCAT('%,', t.taskCategoryId, ',%'))) "
		+ "          OR (:loginType = 'manager' AND ( "
		+ "               t.assignedTo = :userId OR t.addedBy = :userId OR c.managerId = :userId)) "
		+ "          OR (:loginType <> 'manager' AND ( "
		+ "               t.assignedTo = :userId OR t.buddyId = :userId OR t.addedBy = :userId "
		+ "               OR ((t.assignedTo = 0 OR t.assignedTo IS NULL) AND EXISTS ( "
		+ "                    SELECT 1 FROM UserLoginEntity ul "
		+ "                    WHERE ul.userId = :userId "
		+ "                    AND CONCAT(',', REPLACE(ul.taskcategoryIds, ' ', ''), ',') "
		+ "                        LIKE CONCAT('%,', t.taskCategoryId, ',%'))))) "
		+ "          OR (:hasTeamIds = 1 AND t.assignedTo IN (:teamIds)) "
		+ "     )) "
		+ ") ORDER BY t.date DESC")
	List<TaskEntity> findDashboardTasks(@Param("userId") Integer userId,
			@Param("isAdmin") String isAdmin, @Param("loginType") String loginType,
			@Param("selectedClientId") Integer selectedClientId, @Param("isHod") String isHod,
			@Param("loginLevel") Integer loginLevel, @Param("hasTeamIds") int hasTeamIds,
			@Param("teamIds") List<Integer> teamIds);

	@Query("SELECT COUNT(t) " + "FROM TaskEntity t " + "JOIN t.client c " + "WHERE t.status = 1 "
			+ "AND (:clientId = 0 OR t.clientId = :clientId) " + "AND (" + "    t.assignedTo = :userId "
			+ "    OR t.addedBy = :userId " + "    OR c.managerId = :userId " + "    OR c.userId = :userId" + ")")
	int countOfActiveTask(@Param("clientId") Integer clientId, @Param("userId") Integer userId);

	@Query("SELECT COUNT(t) " + "FROM TaskEntity t " + "JOIN t.client c " + "WHERE t.taskStatus = 5 "
			+ "AND t.status = 1 " + "AND (:clientId = 0 OR t.clientId = :clientId) " + "AND ("
			+ "    t.assignedTo = :userId " + "    OR t.addedBy = :userId " + "    OR c.managerId = :userId "
			+ "    OR c.userId = :userId" + ")")
	int countOfCompletedTask(@Param("clientId") Integer clientId, @Param("userId") Integer userId);

	@Query("SELECT COUNT(t) " + "FROM TaskEntity t " + "JOIN t.client c " + "WHERE t.taskStatus IN (1, 2, 3, 4) "
			+ "AND t.status = 1 " + "AND (:clientId = 0 OR t.clientId = :clientId) " + "AND ("
			+ "    t.assignedTo = :userId " + "    OR t.addedBy = :userId " + "    OR c.managerId = :userId "
			+ "    OR c.userId = :userId" + ")")
	int countOfPendingTask(@Param("clientId") Integer clientId, @Param("userId") Integer userId);

	@Query("SELECT COUNT(t) " + "FROM TaskEntity t " + "JOIN t.client c " + "WHERE t.taskStatus = 1 "
			+ "AND t.status = 1 " + "AND (:clientId = 0 OR t.clientId = :clientId) " + "AND ("
			+ "    t.assignedTo = :userId " + "    OR t.addedBy = :userId " + "    OR c.managerId = :userId "
			+ "    OR c.userId = :userId" + ")")
	int countOfAssignedTask(@Param("clientId") Integer clientId, @Param("userId") Integer userId);

	@Query("SELECT COUNT(t) " + "FROM TaskEntity t " + "JOIN t.client c " + "WHERE t.taskStatus = 2 "
			+ "AND t.status = 1 " + "AND (:clientId = 0 OR t.clientId = :clientId) " + "AND ("
			+ "    t.assignedTo = :userId " + "    OR t.addedBy = :userId " + "    OR c.managerId = :userId "
			+ "    OR c.userId = :userId" + ")")
	int countOfAssigneeClosureTask(@Param("clientId") Integer clientId, @Param("userId") Integer userId);

	@Query("SELECT COUNT(t) " + "FROM TaskEntity t " + "JOIN t.client c " + "WHERE t.taskStatus = 3 "
			+ "AND t.status = 1 " + "AND (:clientId = 0 OR t.clientId = :clientId) " + "AND ("
			+ "    t.assignedTo = :userId " + "    OR t.addedBy = :userId " + "    OR c.managerId = :userId "
			+ "    OR c.userId = :userId" + ")")
	int countOfReOpenTask(@Param("clientId") Integer clientId, @Param("userId") Integer userId);

	@Query("SELECT COUNT(t) " + "FROM TaskEntity t " + "JOIN t.client c " + "WHERE t.taskStatus = 4 "
			+ "AND t.status = 1 " + "AND (:clientId = 0 OR t.clientId = :clientId) " + "AND ("
			+ "    t.assignedTo = :userId " + "    OR t.addedBy = :userId " + "    OR c.managerId = :userId "
			+ "    OR c.userId = :userId" + ")")
	int countOfAssigneeReClosureTask(@Param("clientId") Integer clientId, @Param("userId") Integer userId);

	@Query("SELECT COUNT(t) " + "FROM TaskEntity t " + "JOIN t.client c "
			+ "WHERE (t.taskStatus = 0 OR t.taskStatus IS NULL) " + "AND t.status = 1 "
			+ "AND (:clientId = 0 OR t.clientId = :clientId) " + "AND (" + "    t.assignedTo = :userId "
			+ "    OR t.addedBy = :userId " + "    OR c.managerId = :userId " + "    OR c.userId = :userId" + ")")
	int countOfUnassignedTask(@Param("clientId") Integer clientId, @Param("userId") Integer userId);

	boolean existsByTitleIgnoreCaseAndClientId(String title, Integer clientId);

	boolean existsByTitleIgnoreCaseAndClientIdAndTaskIdNot(String title, Integer clientId, Integer taskId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT t FROM TaskEntity t WHERE t.taskId = :taskId")
	Optional<TaskEntity> findByIdForUpdate(@Param("taskId") Integer taskId);

	@Query(value = "SELECT u.i_userid, COALESCE(SUM(TIMESTAMPDIFF(HOUR, t.d_date, t.d_enddate)), 0) AS hours "
			+ "FROM t_userlogin u " + "LEFT JOIN t_task t ON t.i_assignedto = u.i_userid "
			+ "     AND t.i_taskcategoryid = :taskCatId " + "     AND t.i_taskstatus IN (1,3) "
			+ "     AND ((:startDateTime >= t.d_date AND :startDateTime <= t.d_enddate) "
			+ "          OR DATE_FORMAT(t.d_date, '%Y-%m-%d') = :startDate) " + "WHERE u.i_status = 1 "
			+ "AND u.s_ishod = 'N' " + "AND FIND_IN_SET(:taskCatId, u.s_taskcategoryIds) "
			+ "AND (u.i_weekly_off IS NULL OR u.i_weekly_off != :dayOfWeek) " + "GROUP BY u.i_userid "
			+ "ORDER BY hours", nativeQuery = true)
	List<Object[]> findWorkloadByCategory(@Param("taskCatId") int taskCatId, @Param("dayOfWeek") int dayOfWeek,
			@Param("startDateTime") LocalDateTime startDateTime, @Param("startDate") String startDate);

	@Query(value = "SELECT i_userid FROM t_userlogin WHERE i_status = 1 " + "AND s_ishod = 'N' "
			+ "AND FIND_IN_SET(:taskCatId, s_taskcategoryIds) "
			+ "AND (i_weekly_off IS NULL OR i_weekly_off != :dayOfWeek) "
			+ "ORDER BY RAND() LIMIT 1", nativeQuery = true)
	Optional<Integer> findRandomEligibleUser(@Param("taskCatId") int taskCatId, @Param("dayOfWeek") int dayOfWeek);

	@Query("SELECT new com.webelement.taskapp.dto.TaskEditDTO(" + "t.taskId, " + "t.assignedTo, "
			+ "COALESCE(NULLIF(u.firstName,''),'-'), " + "COALESCE(NULLIF(t.title,''),'-'), " + "t.taskStatus, "
			+ "t.addedBy, " + "COALESCE(NULLIF(a.firstName,''),'-'), " + "t.date, " + "t.endDate, " + "t.priority, "
			+ "t.clientId, " + "COALESCE(NULLIF(c.name, ''), '-')" + ") " + "FROM TaskEntity t "
			+ "LEFT JOIN UserLoginEntity u ON u.userId = t.assignedTo "
			+ "LEFT JOIN TaskCategoryEntity tc ON tc.taskcategoryId = t.taskCategoryId "
			+ "LEFT JOIN ClientEntity c ON c.clientId = t.clientId "
			+ "LEFT JOIN UserLoginEntity a ON a.userId = t.addedBy " + "WHERE t.status = 1 "
			+ "AND (:clientId = 0 OR t.clientId = :clientId) " + "AND (" + "    t.assignedTo = :userId "
			+ "    OR t.addedBy = :userId " + "    OR c.managerId = :userId " + "    OR c.userId = :userId" + ") "
			+ "ORDER BY t.date DESC, t.status ASC")
	Page<TaskEditDTO> findTasksByStatus(Pageable pageable, @Param("clientId") Integer clientId,
			@Param("userId") Integer userId);
	
	@Query(value = "SELECT u.i_userid AS userId, u.s_firstname AS userName, "
	        + "COUNT(t.i_taskid) AS totalTasks, "
	        + "COALESCE(SUM(CASE WHEN t.i_taskstatus IN (1,3) THEN 1 ELSE 0 END),0) AS openTasks, "
	        + "COALESCE(SUM(CASE WHEN t.i_taskstatus IN (2,4) THEN 1 ELSE 0 END),0) AS pendingReview, "
	        + "COALESCE(SUM(CASE WHEN t.i_taskstatus = 5 THEN 1 ELSE 0 END),0) AS completedTasks, "
	        + "COALESCE(SUM(CASE WHEN t.i_taskstatus <> 5 AND t.d_enddate < NOW() THEN 1 ELSE 0 END),0) AS overdueTasks, "
	        + "ROUND(COALESCE(SUM(CASE WHEN t.i_taskstatus IN (1,3) "
	        + "    THEN TIMESTAMPDIFF(MINUTE, t.d_date, t.d_enddate) ELSE 0 END),0) / 60, 1) AS openHours "
	        + "FROM t_userlogin u "
	        + "LEFT JOIN t_task t ON t.i_assignedto = u.i_userid "
	        + "  AND t.d_date >= :fromDate AND t.d_date < :toDate "
	        + "  AND (:allCats = 1 OR t.i_taskcategoryid IN (:catIds)) "
	        + "  AND (:allDepts = 1 OR t.i_taskcategoryid IN "
	        + "       (SELECT c.i_taskcategoryid FROM t_taskcategory c WHERE c.i_departmentid IN (:deptIds))) "
	        + "WHERE u.i_status = 1 AND u.i_designationid <> 1 "
	        + "GROUP BY u.i_userid, u.s_firstname "
	        + "HAVING (:allCats = 1 AND :allDepts = 1) OR COUNT(t.i_taskid) > 0 "
	        + "ORDER BY openHours DESC, u.s_firstname", nativeQuery = true)
	List<Map<String, Object>> findWorkloadPerUser(
	        @Param("fromDate") java.sql.Timestamp fromDate,
	        @Param("toDate") java.sql.Timestamp toDate,
	        @Param("allCats") int allCats,
	        @Param("catIds") List<Integer> catIds,
	        @Param("allDepts") int allDepts,
	        @Param("deptIds") List<Integer> deptIds);
	
	@Query(value = "SELECT "
	        + "u.s_firstname AS name, "
	        + "COUNT(t.i_taskid) AS totalTasks, "
	        + "COUNT(NULLIF(t.d_rating, 0)) AS ratedTasks, "
	        + "ROUND(AVG(NULLIF(t.d_rating, 0)), 2) AS avgRating "
	        + "FROM t_userlogin u "
	        + "LEFT JOIN t_task t ON u.i_userid = t.i_assignedto "
	        + "AND t.i_status = 1 "
	        + "AND (:fromDate IS NULL OR t.d_date >= :fromDate) "
	        + "AND (:toDate IS NULL OR t.d_date < :toDate) "
	        + "WHERE u.i_status = 1 "
	        + "AND (:username IS NULL OR TRIM(:username) = '' "
	        + "OR LOWER(u.s_firstname) LIKE LOWER(CONCAT('%', :username, '%'))) "
	        + "AND (:departmentIds IS NULL OR "
	        + "u.s_departmentids REGEXP CONCAT('(^|,)(', REPLACE(:departmentIds, ',', '|'), ')(,|$)')) "

	        // ================= Access Control =================
	        + "AND ( "
	        + "     (:loginLevel = 4 AND u.i_userid = :userId) "
	        + "     OR (:loginLevel = 3 AND u.i_userid IN (:teamIds)) "
	        + "     OR (:loginLevel = 2 AND (u.i_userid = :userId "
	        + "          OR (:hasTeamIds = 1 AND u.i_userid IN (:teamIds)))) "
	        + "     OR (:loginLevel NOT IN (2, 3, 4)) "
	        + ") "

	        + "GROUP BY u.i_userid, u.s_firstname "
	        + "ORDER BY u.s_firstname ASC",

	        countQuery = "SELECT COUNT(*) FROM t_userlogin u "
	                + "WHERE u.i_status = 1 "
	                + "AND (:username IS NULL OR TRIM(:username) = '' "
	                + "OR LOWER(u.s_firstname) LIKE LOWER(CONCAT('%', :username, '%'))) "
	                + "AND (:departmentIds IS NULL OR "
	                + "u.s_departmentids REGEXP CONCAT('(^|,)(', REPLACE(:departmentIds, ',', '|'), ')(,|$)')) "
	                + "AND ( "
	                + "     (:loginLevel = 4 AND u.i_userid = :userId) "
	                + "     OR (:loginLevel = 3 AND u.i_userid IN (:teamIds)) "
	                + "     OR (:loginLevel = 2 AND (u.i_userid = :userId "
	                + "          OR (:hasTeamIds = 1 AND u.i_userid IN (:teamIds)))) "
	                + "     OR (:loginLevel NOT IN (2, 3, 4)) "
	                + ")",

	        nativeQuery = true)
	Page<TaskRatingSummaryProjection> findTaskRatingSummary(
	        @Param("fromDate") LocalDateTime fromDate,
	        @Param("toDate") LocalDateTime toDate,
	        @Param("username") String username,
	        @Param("departmentIds") String departmentIds,
	        @Param("userId") Integer userId,
	        @Param("loginLevel") Integer loginLevel,
	        @Param("hasTeamIds") int hasTeamIds,
	        @Param("teamIds") List<Integer> teamIds,
	        Pageable pageable);
	
//	@Query(value = "SELECT "
//	        + "u.s_firstname AS name, "
//	        + "COUNT(t.i_taskid) AS totalTasks, "
//	        + "COUNT(NULLIF(t.d_rating, 0)) AS ratedTasks, "
//	        + "ROUND(AVG(NULLIF(t.d_rating, 0)), 2) AS avgRating "
//	        + "FROM t_userlogin u "
//	        + "LEFT JOIN t_task t ON u.i_userid = t.i_assignedto "
//	        + "AND t.i_status = 1 "
//	        + "AND (:fromDate IS NULL OR t.d_date >= :fromDate) "
//	        + "AND (:toDate IS NULL OR t.d_date < :toDate) "
//	        + "WHERE u.i_status = 1 "
//	        + "AND (:username IS NULL OR TRIM(:username) = '' "
//	        + "OR LOWER(u.s_firstname) LIKE LOWER(CONCAT('%', :username, '%'))) "
//	        + "AND (:departmentIds IS NULL OR "
//	        + "u.s_departmentids REGEXP CONCAT('(^|,)(', "
//	        + "REPLACE(:departmentIds, ',', '|'), ')(,|$)')) "
//	        + "GROUP BY u.i_userid, u.s_firstname "
//	        + "ORDER BY u.s_firstname ASC",
//
//	        countQuery = "SELECT COUNT(*) FROM t_userlogin u "
//	                + "WHERE u.i_status = 1 "
//	                + "AND (:username IS NULL OR TRIM(:username) = '' "
//	                + "OR LOWER(u.s_firstname) LIKE LOWER(CONCAT('%', :username, '%'))) "
//	                + "AND (:departmentIds IS NULL OR "
//	                + "u.s_departmentids REGEXP CONCAT('(^|,)(', "
//	                + "REPLACE(:departmentIds, ',', '|'), ')(,|$)'))",
//
//	        nativeQuery = true)
//	Page<TaskRatingSummaryProjection> findTaskRatingSummary(
//	        @Param("fromDate") LocalDateTime fromDate,
//	        @Param("toDate") LocalDateTime toDate,
//	        @Param("username") String username,
//	        @Param("departmentIds") String departmentIds,
//	        Pageable pageable);

//	@Query(value = "SELECT " + "u.s_firstname AS name, " + "COUNT(*) AS totalTasks, "
//            + "COUNT(NULLIF(t.d_rating, 0)) AS ratedTasks, " + "ROUND(AVG(NULLIF(t.d_rating, 0)), 2) AS avgRating "
//            + "FROM t_task t " + "INNER JOIN t_userlogin u ON u.i_userid = t.i_assignedto " + "WHERE t.i_status = 1 "
//            + "AND (:fromDate IS NULL OR t.d_date >= :fromDate) " + "AND (:toDate IS NULL OR t.d_date < :toDate) "
//            + "AND (:username IS NULL OR TRIM(:username) = '' "
//            + "OR LOWER(u.s_firstname) LIKE LOWER(CONCAT('%', :username, '%'))) " + "AND (:departmentIds IS NULL OR "
//            + "u.s_departmentids REGEXP CONCAT('(^|,)(', " + "REPLACE(:departmentIds, ',', '|'), ')(,|$)')) "
//            + "GROUP BY t.i_assignedto, u.s_firstname "
//            + "ORDER BY u.s_firstname ASC", countQuery = "SELECT COUNT(*) FROM ("
//                    + "SELECT t.i_assignedto, u.s_firstname " + "FROM t_task t "
//                    + "INNER JOIN t_userlogin u ON u.i_userid = t.i_assignedto " + "WHERE t.i_status = 1 "
//                    + "AND (:fromDate IS NULL OR t.d_date >= :fromDate) "
//                    + "AND (:toDate IS NULL OR t.d_date < :toDate) " + "AND (:username IS NULL OR TRIM(:username) = '' "
//                    + "OR LOWER(u.s_firstname) LIKE LOWER(CONCAT('%', :username, '%'))) "
//                    + "AND (:departmentIds IS NULL OR " + "u.s_departmentids REGEXP CONCAT('(^|,)(', "
//                    + "REPLACE(:departmentIds, ',', '|'), ')(,|$)')) " + "GROUP BY t.i_assignedto, u.s_firstname "
//                    + ") AS grouped_users", nativeQuery = true)
//    Page<TaskRatingSummaryProjection> findTaskRatingSummary(@Param("fromDate") LocalDateTime fromDate,
//            @Param("toDate") LocalDateTime toDate, @Param("username") String username,
//            @Param("departmentIds") String departmentIds, Pageable pageable);
	
//    @Query(value = "SELECT DISTINCT d.i_departmentid AS departmentId, d.s_name AS name FROM t_department d "
//            + "INNER JOIN t_userlogin u ON FIND_IN_SET(CAST(d.i_departmentid AS CHAR), u.s_departmentids) > 0 "
//            + "INNER JOIN t_task t ON t.i_assignedto = u.i_userid WHERE t.i_status = 1 AND "
//            + "(:username IS NULL OR TRIM(:username) = '' OR LOWER(u.s_firstname) LIKE LOWER(CONCAT('%', :username, '%'))) "
//            + "ORDER BY d.s_name ASC", nativeQuery = true)
//    List<DepartmentFilterProjection> findRatingReportDepartments(@Param("username") String username);
    
    
    
    @Query(value = "SELECT  d.i_departmentid AS departmentId, d.s_name AS name FROM t_department d "
            + "ORDER BY d.s_name ASC", nativeQuery = true)
    List<DepartmentFilterProjection> findRatingReportDepartments(@Param("username") String username);
    
    @Query("SELECT t FROM TaskEntity t "
		     + "JOIN FETCH t.client "
		     + "WHERE t.assignedTo = :userId "
		     + "AND t.taskStatus <> 5")
		List<TaskEntity> findOpenTasksByUser(@Param("userId") Integer userId);
    
 // TaskRepository
    @Query("SELECT COUNT(t) FROM TaskEntity t "
         + "WHERE (t.assignedTo = :userId OR t.addedBy = :userId) "
         + "AND (t.taskStatus IS NULL OR t.taskStatus <> 3)")
    long countOpenTasksByUser(@Param("userId") Integer userId);
}
