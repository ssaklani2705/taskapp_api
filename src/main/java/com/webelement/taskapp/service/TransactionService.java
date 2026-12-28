package com.webelement.taskapp.service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.dto.ModuleDropdownProjection;
import com.webelement.taskapp.dto.TransactionActionUserProjection;
import com.webelement.taskapp.dto.TransactionHistoryProjection;
import com.webelement.taskapp.repo.ModuleRepo;
import com.webelement.taskapp.repo.ReimbursementRepository;
import com.webelement.taskapp.repo.SettingRepository;
import com.webelement.taskapp.repo.SmtpRepo;
import com.webelement.taskapp.repo.TransactionRepo;

import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TransactionService {
	private final TransactionRepo transactionRepo;
	private final ModuleRepo moduleRepo;

	public Page<TransactionHistoryProjection> getTransactionHistory(String search, Integer moduleId, Integer userId,
			String userIds,
			LocalDateTime fromDate, LocalDateTime toDate, int page, int size) {


		Pageable pageable = PageRequest.of(page, size);
		boolean hasUserIds = userIds != null && !userIds.trim().isEmpty();

		List<Integer> ids = hasUserIds
				? Arrays.stream(userIds.split(",")).map(String::trim).map(Integer::valueOf).collect(Collectors.toList())
				: Collections.singletonList(0);
		return transactionRepo.getTransactionHistory(search, moduleId, userId, fromDate, toDate, pageable,hasUserIds,ids);
	}

	public List<ModuleDropdownProjection> getActiveModules() {
		return moduleRepo.findModulesByStatus(1);
	}

	public List<TransactionActionUserProjection> getTransactionActionUsers() {
		return transactionRepo.findTransactionActionUsers();
	}
}
