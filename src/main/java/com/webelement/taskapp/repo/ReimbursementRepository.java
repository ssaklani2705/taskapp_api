package com.webelement.taskapp.repo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Date;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.webelement.taskapp.entity.ReimbursementEntity;

public interface ReimbursementRepository extends JpaRepository<ReimbursementEntity, Integer> {
	
	Page<ReimbursementEntity> findByStatusNot(Short status, Pageable pageable);

	Page<ReimbursementEntity> findByStatusNotAndAddedBy(Short status, Integer addedBy, Pageable pageable);

	Page<ReimbursementEntity> findByStatusNotAndApprovalStatus(Short status, Short approvalStatus, Pageable pageable);

	Page<ReimbursementEntity> findByStatusNotAndAddedByAndApprovalStatus(Short status, Integer addedBy,
			Short approvalStatus, Pageable pageable);
	
	@Query(value = "SELECT COALESCE(SUM(d_amount), 0) FROM t_reimbursement "
	        + "WHERE i_addedby = :addedBy "
	        + "AND MONTH(d_date) = MONTH(:date) "
	        + "AND YEAR(d_date) = YEAR(:date) "
//	        + "AND i_status <> 3 "
+ "AND i_status = 1 "
	        + "AND i_approvalstatus <> 2 "
	        + "AND i_reimbursementid <> :excludeId", nativeQuery = true)
	BigDecimal sumForMonth(@Param("addedBy") Integer addedBy,
	                       @Param("date") LocalDate date,
	                       @Param("excludeId") Integer excludeId);

//	@Query("SELECT r FROM ReimbursementEntity r "
//		     + "WHERE (:allUsers = true OR r.addedBy IN :addedByIds) "
//		     + "AND (:remarks = '' OR LOWER(r.remarks) LIKE LOWER(CONCAT('%', :remarks, '%'))) "
//		     + "AND FUNCTION('DATE_FORMAT', r.date, '%Y-%m-%d') >= :dateFrom "
//		     + "AND FUNCTION('DATE_FORMAT', r.date, '%Y-%m-%d') <= :dateTo "
//		     + "AND (:approvalStatus IS NULL OR r.approvalStatus = :approvalStatus) "
//		     + "AND (:status IS NULL OR r.status = :status)")
//		Page<ReimbursementEntity> search(@Param("allUsers") boolean allUsers,
//		                                 @Param("addedByIds") List<Integer> addedByIds,
//		                                 @Param("remarks") String remarks,
//		                                 @Param("dateFrom") String dateFrom,
//		                                 @Param("dateTo") String dateTo,
//		                                 @Param("status") Short status,
//		                                 @Param("approvalStatus") Short approvalStatus,
//		                                 Pageable pageable);
	
	@Query("SELECT r FROM ReimbursementEntity r "
		     + "WHERE (:allUsers = true OR r.addedBy IN :addedByIds) "
		     + "AND (r.status = 1 OR r.addedBy = :userId) "
		     + "AND (:remarks = '' OR LOWER(r.remarks) LIKE LOWER(CONCAT('%', :remarks, '%'))) "
		     + "AND FUNCTION('DATE_FORMAT', r.date, '%Y-%m-%d') >= :dateFrom "
		     + "AND FUNCTION('DATE_FORMAT', r.date, '%Y-%m-%d') <= :dateTo "
		     + "AND (:approvalStatus IS NULL OR r.approvalStatus = :approvalStatus) "
		     + "AND (:status IS NULL OR r.status = :status) "
		     + "ORDER BY r.status ASC, r.approvalStatus ASC, r.reimbursementId DESC")
		Page<ReimbursementEntity> search(@Param("allUsers") boolean allUsers,
		                                 @Param("addedByIds") List<Integer> addedByIds,
		                                 @Param("userId") Integer userId,
		                                 @Param("remarks") String remarks,
		                                 @Param("dateFrom") String dateFrom,
		                                 @Param("dateTo") String dateTo,
		                                 @Param("status") Short status,
		                                 @Param("approvalStatus") Short approvalStatus,
		                                 Pageable pageable);
	
//	@Query("SELECT u.userId, u.firstName FROM UserLoginEntity u WHERE u.userId IN :ids AND u.status = 1")
//	List<Object[]> findNamesByIds(@Param("ids") Collection<Integer> ids);
	
	@Query("SELECT u.userId, u.firstName " +
		       "FROM UserLoginEntity u " +
		       "LEFT JOIN DesignationEntity d ON u.designationId = d.designationId " +
		       "WHERE u.userId IN :ids " +
		       "AND u.status = 1 " +
		       "ORDER BY COALESCE(d.sequence, 999999) ASC, u.firstName ASC")
		List<Object[]> findNamesByIds(@Param("ids") Collection<Integer> ids);

	@Modifying
	@Query("update ReimbursementEntity r set r.approvalStatus = :approvalStatus,"
			+ "r.approvalRemarks = :remarks "
			+ "where r.reimbursementId = :id and r.approvalStatus = 0")
	int updateApproval(@Param("id") Integer id,      // was Long
	                   @Param("approvalStatus") Short approvalStatus,
	                   @Param("remarks") String remarks);

	@Query("SELECT r.addedBy, "
		     + "COUNT(r), "
		     + "COALESCE(SUM(r.amount), 0), "
		     + "SUM(CASE WHEN r.approvalStatus = 1 THEN 1 ELSE 0 END), "
		     + "SUM(CASE WHEN r.approvalStatus = 0 THEN 1 ELSE 0 END), "
		     + "SUM(CASE WHEN r.approvalStatus = 2 THEN 1 ELSE 0 END), "
		     + "COALESCE(SUM(CASE WHEN r.approvalStatus = 1 THEN r.amount ELSE 0 END), 0), "
		     + "COALESCE(SUM(CASE WHEN r.approvalStatus = 0 THEN r.amount ELSE 0 END), 0), "
		     + "COALESCE(SUM(CASE WHEN r.approvalStatus = 2 THEN r.amount ELSE 0 END), 0) "
		     + "FROM ReimbursementEntity r "
		     + "WHERE (:allUsers = true OR r.addedBy IN :addedByIds) "
		     + "AND r.status <> 3 "
		     + "AND FUNCTION('DATE_FORMAT', r.date, '%Y-%m-%d') >= :dateFrom "
		     + "AND FUNCTION('DATE_FORMAT', r.date, '%Y-%m-%d') <= :dateTo "
		     + "GROUP BY r.addedBy")
		List<Object[]> summary(@Param("allUsers") boolean allUsers,
		                       @Param("addedByIds") List<Integer> addedByIds,
		                       @Param("dateFrom") String dateFrom,
		                       @Param("dateTo") String dateTo);
}
