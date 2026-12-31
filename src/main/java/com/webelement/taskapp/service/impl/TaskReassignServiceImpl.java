package com.webelement.taskapp.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;


import com.webelement.taskapp.dto.ClientDashboardDTO;
import com.webelement.taskapp.dto.CompanyDTO;
import com.webelement.taskapp.dto.DepartmentFilterProjection;
import com.webelement.taskapp.dto.OldUserTaskCountDto;
import com.webelement.taskapp.dto.TaskReassignReportDto;
import com.webelement.taskapp.entity.ReassignEntity;
import com.webelement.taskapp.entity.TaskEntity;
import com.webelement.taskapp.repo.TaskReassignRepo;
import com.webelement.taskapp.repo.UserLoginRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TaskReassignServiceImpl implements TaskReassignService {

	private final TaskReassignRepo reassignRepo;
	private final UserLoginRepository userLoginRepository;

	@Override
	public Page<OldUserTaskCountDto> getOldUserTaskCount(int page, int size, LocalDateTime fromDate,
			LocalDateTime toDate, String search, String departmentIds, Integer userId, Integer loginLevel,List<Integer> scopeUserIds) {

		LocalDateTime toExclusive = (toDate == null) ? null : toDate.toLocalDate().plusDays(1).atStartOfDay();
		String userName = (search == null || search.trim().isEmpty()) ? null : search.trim();
		String departments = (departmentIds == null || departmentIds.trim().isEmpty()) ? null : departmentIds.trim();

		 int scopeFilter = (scopeUserIds == null || scopeUserIds.isEmpty()) ? 0 : 1;
		    List<Integer> scopeIds = scopeFilter == 0 ? Collections.singletonList(-1) : scopeUserIds;
		
		int level = (loginLevel == null) ? 1 : loginLevel;
		List<Integer> teamIds = resolveTeamIds(userId, level);
		int hasTeamIds = teamIds.isEmpty() ? 0 : 1;
		if (teamIds.isEmpty()) {
			teamIds = Collections.singletonList(-1);   // IN () with an empty list breaks the query
		}

		return reassignRepo.getOldUserTaskCount(fromDate, toExclusive, userName, departments,
				userId, level, hasTeamIds, teamIds, PageRequest.of(page, size),scopeFilter, scopeIds);
	}
	
	/** TL = self + reportees, Director = self + reportees + their reportees, others = empty */
	private List<Integer> resolveTeamIds(Integer userId, int loginLevel) {
		Set<Integer> ids = new LinkedHashSet<>();
		if (loginLevel == 3 || loginLevel == 2) {
			ids.add(userId);
			List<Integer> level1 = userLoginRepository.findUserIdsByReportingIds(Collections.singletonList(userId));
			ids.addAll(level1);
			if (loginLevel == 2 && !level1.isEmpty()) {
				ids.addAll(userLoginRepository.findUserIdsByReportingIds(level1));
			}
		}
		return new ArrayList<>(ids);
	}

	@Override
	public List<DepartmentFilterProjection> getReassignSummaryReportDepartments() {
		return reassignRepo.findReassignSummaryReportDepartments();
	}

	private TaskReassignReportDto toDto(ReassignEntity tr) {
		TaskEntity task = tr.getTaskEntity();
		return new TaskReassignReportDto(tr.getRegistrationDate(), task.getTitle(),
				task.getTaskCategory() != null ? task.getTaskCategory().getName() : null,
				task.getClient() != null ? task.getClient().getName() : null,
				tr.getCurrentUser() != null ? tr.getCurrentUser().getFirstName() : null,
				tr.getNewUser() != null ? tr.getNewUser().getFirstName() : null,
				tr.getAssignedBy() != null ? tr.getAssignedBy().getFirstName() : null);
	}



	@Override
	public Page<TaskReassignReportDto> getTaskReassignReport(int page, int size, LocalDateTime fromDate,
			LocalDateTime toDate, int taskCategoryId, int clientId, int userId, String search, List<Integer> deptIds,
			Integer loginUserId, Integer loginLevel, List<Integer> scopeUserIds) {
		LocalDateTime toExclusive = (toDate == null) ? null : toDate.toLocalDate().plusDays(1).atStartOfDay();

		int departmentFilter = (deptIds == null || deptIds.isEmpty()) ? 0 : 1;
		List<Integer> ids = departmentFilter == 0 ? Collections.singletonList(-1) : deptIds;
		  int scopeFilter = (scopeUserIds == null || scopeUserIds.isEmpty()) ? 0 : 1;
		    List<Integer> scopeIds = scopeFilter == 0 ? Collections.singletonList(-1) : scopeUserIds;
		    
		int level = (loginLevel == null) ? 1 : loginLevel;
		List<Integer> teamIds = resolveTeamIds(loginUserId, level);
		int hasTeamIds = teamIds.isEmpty() ? 0 : 1;
		if (teamIds.isEmpty()) {
			teamIds = Collections.singletonList(-1);   // IN () with an empty list breaks the query
		}

		return reassignRepo.getTaskReassignReport(PageRequest.of(page, size), fromDate, toExclusive, taskCategoryId,
				clientId, userId, search, departmentFilter, ids,
				loginUserId, level, hasTeamIds, teamIds, scopeFilter, scopeIds).map(this::toDto);
	}
	
	@Override
	public List<ClientDashboardDTO> findReassignClients(Integer serviceId, Integer loginUserId,Integer loginLevel) {
	 
		int level = (loginLevel == null) ? 1 : loginLevel;
	    List<Integer> teamIds = resolveTeamIds(loginUserId, level);
	    if (teamIds.isEmpty()) {
	        teamIds = Collections.singletonList(-1);
	    }

	    return reassignRepo.findReassignClients(serviceId, loginUserId, level, teamIds);
	}

}
