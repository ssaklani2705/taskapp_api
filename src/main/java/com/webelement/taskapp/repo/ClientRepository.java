package com.webelement.taskapp.repo;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.webelement.taskapp.dto.ClientDTO;
import com.webelement.taskapp.dto.ClientOutstandingDTO;
import com.webelement.taskapp.dto.ElectionDueDTO;
import com.webelement.taskapp.entity.ClientEntity;
import com.webelement.taskapp.entity.TaskEntity;

@Repository
public interface ClientRepository extends JpaRepository<ClientEntity, Integer> {

	boolean existsByManagerId(Integer managerId);

	boolean existsByManagerIdAndStatus(Integer managerId, Short status);

	boolean existsByCode(String code);

	boolean existsByCodeAndClientIdNot(String code, Integer clientId);

	Optional<ClientEntity> findByCodeIgnoreCase(String code);

	@Query("SELECT new com.webelement.taskapp.dto.ClientDTO("
			+ "c.clientId, c.name, c.code, c.pan, c.status, c.gstFlag, c.gstNo, "
			+ "c.stateId, s.name, c.addressLine1, c.addressLine2, "
			+ "c.city, c.pincode, c.contactName, c.contactEmail, c.contactMobile, c.emails, "
			+ "c.startDate, c.monthlyCharge, c.outstanding, "
			+ "c.userId, c.regdate, c.moddate, c.taxFlag, c.location, " + "c.planId, p.name, "
			+ "c.tan, c.lastElection, c.coopDate, c.nextElectionDue, c.societyDate, c.registrationNo, "
			+ "c.noOfMembers, c.crmFlag, c.accountsFlag, c.crmTl, c.crmExecutive, " + "c.accTl, c.accExecutive, "
			+ "c.contactName1, c.contactFlat1, c.contactMobile1, c.contactEmail1, "
			+ "c.contactName2, c.contactFlat2, c.contactMobile2, c.contactEmail2, "
			+ "c.contactName3, c.contactFlat3, c.contactMobile3, c.contactEmail3, "
			+ "c.contactName4, c.contactFlat4, c.contactMobile4, c.contactEmail4, "
			+ "c.contactName5, c.contactFlat5, c.contactMobile5, c.contactEmail5, "
			+ "c.contactName6, c.contactFlat6, c.contactMobile6, c.contactEmail6, "
			+ "c.contactName7, c.contactFlat7, c.contactMobile7, c.contactEmail7, "
			+ "c.contactName8, c.contactFlat8, c.contactMobile8, c.contactEmail8, "
			+ "c.contactName9, c.contactFlat9, c.contactMobile9, c.contactEmail9, "
			+ "c.contactName10, c.contactFlat10, c.contactMobile10, c.contactEmail10, "
			+ "c.contactName11, c.contactFlat11, c.contactMobile11, c.contactEmail11, "
			+ "c.contactName12, c.contactFlat12, c.contactMobile12, c.contactEmail12, "
			+ "c.contactName13, c.contactFlat13, c.contactMobile13, c.contactEmail13, "
			+ "c.contactName14, c.contactFlat14, c.contactMobile14, c.contactEmail14, "
			+ "c.contactName15, c.contactFlat15, c.contactMobile15, c.contactEmail15, "
			+ "c.contactName16, c.contactFlat16, c.contactMobile16, c.contactEmail16, "
			+ "c.contactName17, c.contactFlat17, c.contactMobile17, c.contactEmail17, "
			+ "c.contactName18, c.contactFlat18, c.contactMobile18, c.contactEmail18, "
			+ "c.contactName19, c.contactFlat19, c.contactMobile19, c.contactEmail19" + ") " + "FROM ClientEntity c "
			+ "LEFT JOIN StateEntity s ON c.stateId = s.stateId " + "LEFT JOIN PlanEntity p ON c.planId = p.planId "
			+ "WHERE c.clientId = :clientId")
	ClientDTO getClientById(@Param("clientId") int clientId);

	@Query("SELECT new com.webelement.taskapp.dto.ClientDTO("
			+ "c.clientId, c.name, c.code, c.pan, c.status, c.gstFlag, c.gstNo, "
			+ "c.stateId, s.name, c.addressLine1, c.addressLine2, "
			+ "c.city, c.pincode, c.contactName, c.contactEmail, c.contactMobile, c.emails, "
			+ "c.startDate, c.monthlyCharge, c.outstanding, "
			+ "c.userId, c.regdate, c.moddate, c.taxFlag, c.location, " + "c.planId, p.name, "
			// Additional client details
			+ "c.tan, c.lastElection, c.coopDate, c.nextElectionDue, c.societyDate, c.registrationNo, "
			+ "c.noOfMembers, c.crmFlag, c.accountsFlag, c.crmTl, c.crmExecutive, " + "c.accTl, c.accExecutive, "
			// Contact 1
			+ "c.contactName1, c.contactFlat1, c.contactMobile1, c.contactEmail1, "
			// Contact 2
			+ "c.contactName2, c.contactFlat2, c.contactMobile2, c.contactEmail2, "
			// Contact 3
			+ "c.contactName3, c.contactFlat3, c.contactMobile3, c.contactEmail3, "
			// Contact 4
			+ "c.contactName4, c.contactFlat4, c.contactMobile4, c.contactEmail4, "
			// Contact 5
			+ "c.contactName5, c.contactFlat5, c.contactMobile5, c.contactEmail5, "
			// Contact 6
			+ "c.contactName6, c.contactFlat6, c.contactMobile6, c.contactEmail6, "
			// Contact 7
			+ "c.contactName7, c.contactFlat7, c.contactMobile7, c.contactEmail7, "
			// Contact 8
			+ "c.contactName8, c.contactFlat8, c.contactMobile8, c.contactEmail8, "
			// Contact 9
			+ "c.contactName9, c.contactFlat9, c.contactMobile9, c.contactEmail9, "
			// Contact 10
			+ "c.contactName10, c.contactFlat10, c.contactMobile10, c.contactEmail10, "
			// Contact 11
			+ "c.contactName11, c.contactFlat11, c.contactMobile11, c.contactEmail11, "
			// Contact 12
			+ "c.contactName12, c.contactFlat12, c.contactMobile12, c.contactEmail12, "
			// Contact 13
			+ "c.contactName13, c.contactFlat13, c.contactMobile13, c.contactEmail13, "
			// Contact 14
			+ "c.contactName14, c.contactFlat14, c.contactMobile14, c.contactEmail14, "
			// Contact 15
			+ "c.contactName15, c.contactFlat15, c.contactMobile15, c.contactEmail15, "
			// Contact 16
			+ "c.contactName16, c.contactFlat16, c.contactMobile16, c.contactEmail16, "
			// Contact 17
			+ "c.contactName17, c.contactFlat17, c.contactMobile17, c.contactEmail17, "
			// Contact 18
			+ "c.contactName18, c.contactFlat18, c.contactMobile18, c.contactEmail18, "
			// Contact 19
			+ "c.contactName19, c.contactFlat19, c.contactMobile19, c.contactEmail19, " + "crmTlUser.firstName, "
			+ "crmExecutiveUser.firstName, " + "accTlUser.firstName, " + "accExecutiveUser.firstName " + ") "
			+ "FROM ClientEntity c " + "LEFT JOIN StateEntity s ON c.stateId = s.stateId "
			+ "LEFT JOIN PlanEntity p ON c.planId = p.planId " + "LEFT JOIN UserLoginEntity crmTlUser "
			+ "ON c.crmTl = crmTlUser.userId " + "LEFT JOIN UserLoginEntity crmExecutiveUser "
			+ "ON c.crmExecutive = crmExecutiveUser.userId " + "LEFT JOIN UserLoginEntity accTlUser "
			+ "ON c.accTl = accTlUser.userId " + "LEFT JOIN UserLoginEntity accExecutiveUser "
			+ "ON c.accExecutive = accExecutiveUser.userId " + "WHERE c.clientId > 0 "
			+ "AND (:status IS NULL OR c.status = :status) " + "AND (:stateId IS NULL OR c.stateId = :stateId) "
			+ "AND (:gstFlag IS NULL OR c.gstFlag = :gstFlag) " + "AND (:taxFlag IS NULL OR c.taxFlag = :taxFlag) "
			+ "AND (:planId IS NULL OR c.planId = :planId) "
			+ "AND (:tlId IS NULL OR c.crmTl = :tlId OR c.accTl = :tlId) " + "AND (:executiveId IS NULL OR "
			+ "    (c.crmExecutive = :executiveId " + "AND (:tlId IS NULL OR c.crmTl = :tlId)) "
			+ " OR (c.accExecutive = :executiveId " + "AND (:tlId IS NULL OR c.accTl = :tlId))) "
			+ "AND (:fromDate IS NULL OR c.startDate >= :fromDate) "
			+ "AND (:toDate IS NULL OR c.startDate <= :toDate) " + "AND (:clientName IS NULL OR :clientName = '' "
			+ "OR LOWER(c.name) LIKE LOWER(CONCAT('%', :clientName, '%'))) "
			+ "AND (:clientCode IS NULL OR :clientCode = '' "
			+ "OR LOWER(c.code) LIKE LOWER(CONCAT('%', :clientCode, '%'))) "
			+ "AND (:contactName IS NULL OR :contactName = '' "
			+ "OR LOWER(c.contactName) LIKE LOWER(CONCAT('%', :contactName, '%'))) "
			+ "AND (:contactEmail IS NULL OR :contactEmail = '' "
			+ "OR LOWER(c.contactEmail) LIKE LOWER(CONCAT('%', :contactEmail, '%'))) "
			+ "AND (:search IS NULL OR :search = '' " + "OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.code) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.pan) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.tan) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.gstNo) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.registrationNo) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.city) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.location) LIKE LOWER(CONCAT('%', :search, '%')) "
			// Additional contacts
			+ "OR LOWER(c.contactName1) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat1) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile1) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail1) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName2) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat2) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile2) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail2) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName3) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat3) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile3) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail3) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName4) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat4) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile4) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail4) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName5) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat5) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile5) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail5) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName6) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat6) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile6) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail6) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName7) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat7) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile7) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail7) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName8) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat8) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile8) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail8) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName9) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat9) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile9) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail9) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName10) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat10) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile10) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail10) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName11) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat11) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile11) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail11) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName12) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat12) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile12) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail12) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName13) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat13) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile13) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail13) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName14) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat14) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile14) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail14) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName15) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat15) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile15) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail15) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName16) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat16) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile16) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail16) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName17) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat17) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile17) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail17) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName18) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat18) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile18) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail18) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactName19) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactFlat19) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactMobile19) LIKE LOWER(CONCAT('%', :search, '%')) "
			+ "OR LOWER(c.contactEmail19) LIKE LOWER(CONCAT('%', :search, '%'))" + ") " + "ORDER BY c.status ASC")
	Page<ClientDTO> findClientDetails(Pageable pageable, @Param("status") Short status,
			@Param("stateId") Integer stateId, @Param("planId") Integer planId, @Param("gstFlag") Short gstFlag,
			@Param("taxFlag") Short taxFlag, @Param("tlId") Integer tlId, @Param("executiveId") Integer executiveId,
			@Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate,
			@Param("clientName") String clientName, @Param("clientCode") String clientCode,
			@Param("contactName") String contactName, @Param("contactEmail") String contactEmail,
			@Param("search") String search);

	@Modifying
	@Query("UPDATE ClientEntity u " + "SET u.status = :status " + "WHERE u.clientId = :clientId")
	int deleteClient(@Param("status") Short status, @Param("clientId") Integer clientId);

	@Query("SELECT LOWER(c.name) FROM ClientEntity c WHERE LOWER(c.name) IN :names AND c.status IN (1, 2)")
	List<String> findExistingNames(@Param("names") List<String> names);

	@Query("SELECT LOWER(c.contactEmail) FROM ClientEntity c WHERE LOWER(c.contactEmail) IN :emails AND c.status IN (1, 2)")
	List<String> findExistingEmails(@Param("emails") List<String> emails);

	@Query("SELECT LOWER(c.code) FROM ClientEntity c WHERE LOWER(c.code) IN :code AND c.status IN (1, 2)")
	List<String> findExistingCodes(@Param("code") List<String> code);

	@Query("SELECT UPPER(TRIM(c.gstNo)) FROM ClientEntity c WHERE c.gstNo IS NOT NULL")
	Set<String> findAllGstsNormalized();

	List<ClientEntity> findByManagerIdAndStatus(Integer managerId, Short status);

	List<ClientEntity> findByStatus(Short status);

	List<ClientEntity> findByUserIdAndStatus(Integer userId, Short status);

	@Query("SELECT c FROM ClientEntity c " + "WHERE c.managerId = :managerId " + "AND EXISTS ( "
			+ "SELECT 1 FROM RecurringEntity r WHERE r.clientId = c.clientId " + ") " + "ORDER BY c.name ASC")
	List<ClientEntity> findByManagerIdAndStatusForIndex(@Param("managerId") Integer managerId);

//	@Query("SELECT c FROM ClientEntity c " + "WHERE " + " EXISTS ( "
//			+ "SELECT 1 FROM RecurringEntity r WHERE r.clientId = c.clientId " + ") " + "ORDER BY c.name ASC")
//	List<ClientEntity> findByStatusForIndex();

	@Query("SELECT DISTINCT c FROM ClientEntity c " + "WHERE " + " EXISTS ( " + "SELECT 1 FROM RecurringEntity r "
			+ "WHERE r.clientId = c.clientId " + "AND EXISTS ( " + "SELECT 1 FROM UserLoginEntity ul "
			+ "WHERE ul.userId = :userId " + "AND CONCAT(',', ul.taskcategoryIds, ',') "
			+ "LIKE CONCAT('%,', r.taskCatId, ',%') " + ") " + ") " + "ORDER BY c.name ASC")
	List<ClientEntity> findByUserIdAndStatusForIndex(@Param("userId") Integer userId);
	
	

	// everyone else: clients with a recurring task whose category belongs to the user's service
	// Admin / System Admin / CGM: every client that has a recurring task
	
	
	// Admin / System Admin / CGM: every client that has a recurring task
	@Query("SELECT c FROM ClientEntity c "
	     + "WHERE EXISTS (SELECT 1 FROM RecurringEntity r WHERE r.clientId = c.clientId) "
	     + "ORDER BY c.name ASC")
	List<ClientEntity> findByStatusForIndex();

	// everyone else
	@Query("SELECT DISTINCT c FROM ClientEntity c "
	     + "WHERE EXISTS ( "
	     + "   SELECT 1 FROM RecurringEntity r "
	     + "   WHERE r.clientId = c.clientId "
	     + "   AND ( "
	     // created by the user
	     + "        r.userId = :creatorId "
	     // or created by a direct report
	     + "        OR r.userId IN (SELECT u.userId FROM UserLoginEntity u WHERE u.reportingPersonId = :userId) "
	     // or in an active category of the user's service
	     + "        OR EXISTS (SELECT 1 FROM TaskCategoryEntity tc "
	     + "                   WHERE tc.taskcategoryId = r.taskCatId "
	     + "                   AND tc.status = 1 AND tc.categoryType = 2 AND tc.serviceId = :serviceId) "
	     + "   ) "
	     + ") "
	     + "ORDER BY c.name ASC")
	List<ClientEntity> findClientsForRecurringByUserOrService(@Param("userId") Integer userId,
	                                                          @Param("creatorId") Short creatorId,
	                                                          @Param("serviceId") Integer serviceId);
	
	Optional<ClientEntity> findByClientIdAndManagerIdAndStatus(Integer clientId, Integer managerId, Short status);

	Optional<ClientEntity> findByClientIdAndManagerId(Integer clientId, Integer managerId);

	@Query("SELECT c FROM ClientEntity c WHERE c.status = 1 " + "AND  ( "
			+ "(:loginType = 'manager' AND c.managerId = :userId) " + " OR (:loginType <> 'manager') " + ") "
			+ "ORDER BY c.name ASC")
	List<ClientEntity> findAllActiveClients(@Param("userId") Integer userId, @Param("loginType") String loginType);

//	@Query("SELECT DISTINCT c FROM ClientEntity c " + "WHERE " + " EXISTS ( "
//			+ "SELECT 1 FROM TaskEntity tAny WHERE tAny.clientId = c.clientId " + ") " + "AND ( "
//			// ---- HOD: clients having tasks in own task categories ----
//			+ "( " + ":isHod = 'Y' " + "AND EXISTS ( " + "SELECT 1 FROM TaskEntity th "
//			+ "WHERE th.clientId = c.clientId " + "AND EXISTS ( " + "SELECT 1 FROM UserLoginEntity h "
//			+ "WHERE h.userId = :userId " + "AND CONCAT(',', REPLACE(h.taskcategoryIds, ' ', ''), ',') "
//			+ "LIKE CONCAT('%,', th.taskCategoryId, ',%') " + ") " + ") " + ") "
//			// ---- MANAGER ----
//			+ "OR ( " + ":loginType = 'manager' " + "AND ( " + "c.managerId = :userId " + "OR EXISTS ( "
//			+ "SELECT 1 FROM TaskEntity t " + "WHERE t.clientId = c.clientId "
//			+ "AND (t.assignedTo = :userId OR t.addedBy = :userId) " + ") " + ") " + ") "
//			// ---- ADMIN / OTHERS ----
//			+ "OR ( " + ":loginType <> 'manager' " + "AND ( " + ":isAdmin = 'Y' " + "OR EXISTS ( "
//			+ "SELECT 1 FROM TaskEntity t " + "WHERE t.clientId = c.clientId "
//			+ "AND (t.assignedTo = :userId OR t.addedBy = :userId OR t.buddyId = :userId ) " + ") " + "OR ( "
//			+ ":isAdmin <> 'Y' " + "AND EXISTS ( " + "SELECT 1 FROM TaskEntity t2 " + "WHERE t2.clientId = c.clientId "
//			+ "AND (t2.assignedTo = 0 OR t2.assignedTo IS NULL) " + "AND EXISTS ( "
//			+ "SELECT 1 FROM UserLoginEntity ul " + "WHERE ul.userId = :userId "
//			+ "AND CONCAT(',', ul.taskcategoryIds, ',') " + "LIKE CONCAT('%,', t2.taskCategoryId, ',%') " + ") " + ") "
//			+ ") " + ") " + ") " + ") " + "ORDER BY c.name ASC")
//	List<ClientEntity> findAllActiveClientsForIndex(@Param("userId") Integer userId,
//			@Param("loginType") String loginType, @Param("isAdmin") String isAdmin, @Param("isHod") String isHod);

	
	@Query("SELECT c FROM ClientEntity c "
	        + "WHERE EXISTS ( "
	        + "  SELECT 1 FROM TaskEntity t "
	        + "  LEFT JOIN TaskCategoryEntity tc ON tc.taskcategoryId = t.taskCategoryId "
	        + "  WHERE t.clientId = c.clientId AND t.taskId > 0 "
	        + "  AND ( "

	        // ---- EXECUTIVE ----
	        + "    (:loginLevel = 4 AND ( "
	        + "         t.assignedTo = :userId OR t.buddyId = :userId OR t.addedBy = :userId "
	        + "         OR ((t.assignedTo = 0 OR t.assignedTo IS NULL) AND EXISTS ( "
	        + "              SELECT 1 FROM UserLoginEntity ul "
	        + "              WHERE ul.userId = :userId "
	        + "              AND CONCAT(',', REPLACE(ul.taskcategoryIds, ' ', ''), ',') "
	        + "                  LIKE CONCAT('%,', t.taskCategoryId, ',%'))))) "

	        // ---- TL ----
	        + "    OR (:loginLevel = 3 AND (t.assignedTo IN (:teamIds) "
	        + "         OR t.buddyId IN (:teamIds) "
	        + "         OR t.addedBy IN (:teamIds))) "

	        // ---- DIRECTOR ----
	        + "    OR (:loginLevel = 2 AND ( "
	        + "         t.assignedTo = :userId OR t.addedBy = :userId OR t.buddyId = :userId "
	        + "         OR (:hasTeamIds = 1 AND (t.assignedTo IN (:teamIds) "
	        + "              OR t.buddyId IN (:teamIds) "
	        + "              OR t.addedBy IN (:teamIds))) "
	        + "         OR (:isHod = 'Y' AND EXISTS ( "
	        + "              SELECT 1 FROM UserLoginEntity h "
	        + "              WHERE h.userId = :userId "
	        + "              AND CONCAT(',', REPLACE(h.taskcategoryIds, ' ', ''), ',') "
	        + "                  LIKE CONCAT('%,', t.taskCategoryId, ',%'))) "
	        + "         OR EXISTS ( "
	        + "              SELECT 1 FROM UserLoginEntity d "
	        + "              WHERE d.userId = :userId "
	        + "              AND d.departmentIdsCsv IS NOT NULL AND d.departmentIdsCsv <> '' "
	        + "              AND CONCAT(',', REPLACE(d.departmentIdsCsv, ' ', ''), ',') "
	        + "                  LIKE CONCAT('%,', tc.departmentId, ',%')))) "

	        // ---- CGM / Admin / others ----
	        + "    OR (:loginLevel NOT IN (2, 3, 4) AND ( "
	        + "         (:isHod = 'Y' AND EXISTS ( "
	        + "              SELECT 1 FROM UserLoginEntity h "
	        + "              WHERE h.userId = :userId "
	        + "              AND CONCAT(',', REPLACE(h.taskcategoryIds, ' ', ''), ',') "
	        + "                  LIKE CONCAT('%,', t.taskCategoryId, ',%'))) "
	        + "         OR (:loginType = 'manager' AND ( "
	        + "              t.assignedTo = :userId OR t.addedBy = :userId OR c.managerId = :userId)) "
	        + "         OR (:loginType <> 'manager' AND ( "
	        + "              :isAdmin = 'Y' "
	        + "              OR t.assignedTo = :userId OR t.buddyId = :userId OR t.addedBy = :userId "
	        + "              OR (:isAdmin <> 'Y' AND (t.assignedTo = 0 OR t.assignedTo IS NULL) "
	        + "                  AND EXISTS ( "
	        + "                       SELECT 1 FROM UserLoginEntity ul "
	        + "                       WHERE ul.userId = :userId "
	        + "                       AND CONCAT(',', ul.taskcategoryIds, ',') "
	        + "                           LIKE CONCAT('%,', t.taskCategoryId, ',%'))))) "
	        + "         OR (:hasTeamIds = 1 AND t.assignedTo IN (:teamIds)) "
	        + "    )) "
	        + "  ) "
	        + ") "
	        + "ORDER BY c.name ASC")
	List<ClientEntity> findAllActiveClientsForIndex(@Param("userId") Integer userId,
	        @Param("loginType") String loginType, @Param("isAdmin") String isAdmin,
	        @Param("isHod") String isHod, @Param("hasTeamIds") int hasTeamIds,
	        @Param("teamIds") List<Integer> teamIds, @Param("loginLevel") Integer loginLevel);
	
	@Query("SELECT c FROM ClientEntity c WHERE c.status = 1 ORDER BY c.name ASC")
	List<ClientEntity> findAllActiveClients();

	boolean existsByPan(String pan);

	boolean existsByPanAndClientIdNot(String pan, Integer clientId);

	boolean existsByTan(String tan);

	boolean existsByTanAndClientIdNot(String tan, Integer clientId);

	boolean existsByGstNo(String gstNo);

	boolean existsByGstNoAndClientIdNot(String gstNo, Integer clientId);

	@Query("SELECT c FROM ClientEntity c " + "WHERE c.status = 1 " + "AND c.managerId = :managerId "
			+ "ORDER BY c.name ASC")
	List<ClientEntity> findAllActiveClientsByManagerId(@Param("managerId") Integer managerId);

	@Query("SELECT COALESCE(SUM(c.outstanding), 0) " + "FROM ClientEntity c "
			+ "WHERE c.status = 1 AND (:clientId = 0 OR c.clientId = :clientId) "
			+ "AND (c.managerId = :userId OR c.userId = :userId)")
	Double getTotalOutstanding(@Param("clientId") Integer clientId, @Param("userId") Integer userId);

	// For Dashboard Use
	@Query("SELECT COUNT(c) FROM ClientEntity c WHERE c.status = 1")
	long countActiveClients();

	@Query("SELECT COALESCE(SUM(c.noOfMembers), 0) FROM ClientEntity c WHERE c.status = 1")
	Long sumActiveMembers();

	@Query("SELECT new com.webelement.taskapp.dto.ElectionDueDTO(c.clientId, c.name, c.nextElectionDue) "
			+ "FROM ClientEntity c " + "WHERE c.status = 1 AND c.nextElectionDue BETWEEN :fromDate AND :toDate "
			+ "ORDER BY c.nextElectionDue, c.name")
	List<ElectionDueDTO> findElectionsDue(@Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

	@Query("SELECT COALESCE(SUM(c.outstanding), 0.0) FROM ClientEntity c WHERE c.status = 1 AND c.outstanding > 0")
	Double sumActiveOutstanding();

	// Only dues: zero and credit (negative) balances are excluded, same as the sum
	@Query("SELECT new com.webelement.taskapp.dto.ClientOutstandingDTO(c.clientId, c.name, c.outstanding,c.noOfMembers,c.code) "
			+ "FROM ClientEntity c " + "WHERE c.status = 1 AND c.outstanding >= 0 "
			+ "ORDER BY c.outstanding DESC, c.name")
	List<ClientOutstandingDTO> findActiveOutstanding();

	// New Change
	List<ClientEntity> findByStatusAndGstFlagOrderByNameAsc(Short status, Short gstFlag);

	List<ClientEntity> findByStatusAndCrmTlOrderByNameAsc(Short status, Integer crmTl);

	List<ClientEntity> findByStatusAndCrmExecutiveOrderByNameAsc(Short status, Integer crmExecutive);

	List<ClientEntity> findByStatusAndAccTlOrderByNameAsc(Short status, Integer accTl);

	List<ClientEntity> findByStatusAndAccExecutiveOrderByNameAsc(Short status, Integer accExecutive);

	List<ClientEntity> findByStatusAndAccountsFlagOrderByNameAsc(Short status, Short accountsFlag);

	// New Recurring client logic
	List<ClientEntity> findByCrmExecutiveAndStatus(Integer crmExecutive, Short status);

	List<ClientEntity> findByAccExecutiveAndStatus(Integer accExecutive, Short status);

	@Query("SELECT c FROM ClientEntity c " + "WHERE c.status = :status "
			+ "AND (c.crmTl = :userId OR c.crmExecutive IN (" + "SELECT u.userId FROM UserLoginEntity u "
			+ "WHERE u.reportingPersonId = :userId " + "AND u.designationId = 7 " + "AND u.serviceId = 3" + "))")
	List<ClientEntity> findCrmTlClients(@Param("userId") Integer userId, @Param("status") Short status);

	@Query("SELECT c FROM ClientEntity c " + "WHERE c.status = :status "
			+ "AND (c.accTl = :userId OR c.accExecutive IN (" + "SELECT u.userId FROM UserLoginEntity u "
			+ "WHERE u.reportingPersonId = :userId " + "AND u.designationId = 9 " + "AND u.serviceId = 2" + "))")
	List<ClientEntity> findAccountsTlClients(@Param("userId") Integer userId, @Param("status") Short status);

	@Query("SELECT c FROM ClientEntity c " + "WHERE c.status = :status " + "AND c.crmTl IN ("
			+ "SELECT u.userId FROM UserLoginEntity u " + "WHERE u.reportingPersonId = :userId "
			+ "AND u.designationId = 6 " + "AND u.serviceId = 3" + ")")
	List<ClientEntity> findDirectorCrmClients(@Param("userId") Integer userId, @Param("status") Short status);

	@Query("SELECT c FROM ClientEntity c " + "WHERE c.status = :status " + "AND c.accTl IN ("
			+ "SELECT u.userId FROM UserLoginEntity u " + "WHERE u.reportingPersonId = :userId "
			+ "AND u.designationId = 8 " + "AND u.serviceId = 2" + ")")
	List<ClientEntity> findDirectorAccountsClients(@Param("userId") Integer userId, @Param("status") Short status);

	List<ClientEntity> findByStatusAndGstFlag(Short status, Short gstFlag);
	
	@Query("SELECT c FROM ClientEntity c "
		     + "WHERE c.crmTl = :userId "
		     + "OR c.crmExecutive = :userId "
		     + "OR c.accTl = :userId "
		     + "OR c.accExecutive = :userId")
		List<ClientEntity> findClientsByExecutiveOrTl(@Param("userId") Integer userId);
	
	// ClientRepository
	long countByCrmExecutive(Integer userId);
	long countByCrmTl(Integer userId);
	
	  @Query("SELECT c.crmExecutive FROM ClientEntity c WHERE c.clientId = :clientId")
	    Integer findCrmExecutiveByClientId(@Param("clientId") Integer clientId);

	    @Query("SELECT c.accExecutive FROM ClientEntity c WHERE c.clientId = :clientId")
	    Integer findAccExecutiveByClientId(@Param("clientId") Integer clientId);
	
}
