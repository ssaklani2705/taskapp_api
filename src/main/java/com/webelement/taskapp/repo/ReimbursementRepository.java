package com.webelement.taskapp.repo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.webelement.taskapp.entity.ReimbursementEntity;

public interface ReimbursementRepository extends JpaRepository<ReimbursementEntity, Integer> {
	
	Page<ReimbursementEntity> findByStatusNot(Short status, Pageable pageable);

	Page<ReimbursementEntity> findByStatusNotAndAddedBy(Short status, Integer addedBy, Pageable pageable);

	Page<ReimbursementEntity> findByStatusNotAndApprovalStatus(Short status, Short approvalStatus, Pageable pageable);

	Page<ReimbursementEntity> findByStatusNotAndAddedByAndApprovalStatus(Short status, Integer addedBy,
			Short approvalStatus, Pageable pageable);
}
