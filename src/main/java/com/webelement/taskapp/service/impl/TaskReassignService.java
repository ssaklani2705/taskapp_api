package com.webelement.taskapp.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;

import com.webelement.taskapp.dto.ClientDashboardDTO;
import com.webelement.taskapp.dto.CompanyDTO;
import com.webelement.taskapp.dto.DepartmentFilterProjection;
import com.webelement.taskapp.dto.OldUserTaskCountDto;
import com.webelement.taskapp.dto.TaskReassignReportDto;

public interface TaskReassignService {
//	 Page<TaskReassignReportDto> getTaskReassignReport(int page, int size,
//	            LocalDateTime fromDate, LocalDateTime toDate,
//	            int taskCategoryId, int clientId, int userId, String search, List<Integer> deptIds);
	
	Page<TaskReassignReportDto> getTaskReassignReport(int page, int size,
	        LocalDateTime fromDate, LocalDateTime toDate,
	        int taskCategoryId, int clientId, int userId, String search, List<Integer> deptIds,
	        Integer loginUserId, Integer loginLevel,List<Integer> scopeUserIds);

//	    Page<OldUserTaskCountDto> getOldUserTaskCount(int page, int size, LocalDateTime fromDate, LocalDateTime toDate,
//	            String search, String departmentIds);
	    
	    Page<OldUserTaskCountDto> getOldUserTaskCount(int page, int size, LocalDateTime fromDate, LocalDateTime toDate,
	            String search, String departmentIds, Integer userId, Integer loginLevel,List<Integer> scopeUserIds);


	    List<DepartmentFilterProjection> getReassignSummaryReportDepartments();
	    List<ClientDashboardDTO> findReassignClients(Integer serviceId, Integer loginUserId,Integer loginLevel);
}
