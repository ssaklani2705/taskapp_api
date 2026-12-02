package com.webelement.taskapp.repo;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Date;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.webelement.taskapp.entity.ReimbursementEntity;

public interface ReimbursementRepository extends JpaRepository<ReimbursementEntity, Integer> {
	
	Page<ReimbursementEntity> findByStatusNot(Short status, Pageable pageable);

	Page<ReimbursementEntity> findByStatusNotAndAddedBy(Short status, Integer addedBy, Pageable pageable);

	Page<ReimbursementEntity> findByStatusNotAndApprovalStatus(Short status, Short approvalStatus, Pageable pageable);

	Page<ReimbursementEntity> findByStatusNotAndAddedByAndApprovalStatus(Short status, Integer addedBy,
			Short approvalStatus, Pageable pageable);

	@Query("SELECT r FROM ReimbursementEntity r "
		     + "WHERE (:addedBy IS NULL OR r.addedBy = :addedBy) "
		     + "AND (:remarks = '' OR LOWER(r.remarks) LIKE LOWER(CONCAT('%', :remarks, '%'))) "
		     + "AND r.date >= :dateFrom "
		     + "AND r.date < :dateToNext "
		     + "AND (:approvalStatus IS NULL OR r.approvalStatus = :approvalStatus) "
		     + "AND ((:status IS NULL) OR r.status = :status)")
		Page<ReimbursementEntity> search(@Param("addedBy") Integer addedBy,
		                                 @Param("remarks") String remarks,
		                                 @Param("dateFrom") Date dateFrom,
		                                 @Param("dateToNext") Date dateToNext,
		                                 @Param("status") Short status,
		                                 @Param("approvalStatus") Short approvalStatus,
		                                 Pageable pageable);
	@Query("SELECT u.userId, u.firstName FROM UserLoginEntity u WHERE u.userId IN :ids")
	List<Object[]> findNamesByIds(@Param("ids") Collection<Integer> ids);
}
