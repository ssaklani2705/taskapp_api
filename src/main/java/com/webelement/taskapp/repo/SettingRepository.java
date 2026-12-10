package com.webelement.taskapp.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webelement.taskapp.entity.SettingEntity;


public interface SettingRepository extends JpaRepository<SettingEntity, Integer> {
	Optional<SettingEntity> findFirstByOrderBySettingIdAsc();

    // List everything except deleted
    List<SettingEntity> findByStatusNotOrderBySettingIdAsc(Short status);

    // Used to allow only one record
    boolean existsByStatusNot(Short status);

    // Used by reimbursement monthly limit
    Optional<SettingEntity> findFirstByStatusOrderBySettingIdAsc(Short status);
    
    
    
}
