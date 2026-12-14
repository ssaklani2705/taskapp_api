package com.webelement.taskapp.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.webelement.taskapp.dto.ReopenAssignedUserCountProjection;
import com.webelement.taskapp.dto.ReopenReportDTO;
import com.webelement.taskapp.dto.ReopenUserDropdownDTO;
import com.webelement.taskapp.repo.ReopenRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReopenService {

	private final ReopenRepository reopenRepository;
	public Page<ReopenReportDTO> getReopenReport(String search, LocalDateTime fromDate, LocalDateTime toDate,
	        Integer reopenById, boolean allUsers, List<Integer> ids, Pageable pageable) {
		System.err.println("CONTROLLER allUsers=" + allUsers + " ids=" + ids);
	    return reopenRepository.getReopenReport(
	            search,
	            fromDate,
	            toDate,
	            (reopenById == null || reopenById == 0) ? null : reopenById,
	            allUsers,     // applyScope: filter by user only when a user list was sent
	            ids,           // scopeIds
	            pageable);
	}

	public List<ReopenUserDropdownDTO> getAssignedToUsersInReopenReport() {
		return reopenRepository.findAssignedToUsersInReopenReport();
	}
	
	public List<ReopenUserDropdownDTO> getReopenedByUsersInReopenReport() {
	    return reopenRepository.findReopenedByUsersInReopenReport();
	}
	
	public Page<ReopenAssignedUserCountProjection> getReopenCountByAssignedUser(LocalDateTime fromDate, LocalDateTime toDate,
			String search, String departmentIds, Pageable pageable) {
		return reopenRepository.getReopenCountByAssignedUser(fromDate, toDate, search, departmentIds, pageable);
	}
}
