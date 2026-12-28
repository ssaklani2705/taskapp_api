package com.webelement.taskapp.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.webelement.taskapp.dto.ReopenAssignedUserCountProjection;
import com.webelement.taskapp.dto.ReopenReportDTO;
import com.webelement.taskapp.dto.ReopenUserDropdownDTO;
import com.webelement.taskapp.repo.ReopenRepository;
import com.webelement.taskapp.repo.UserLoginRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReopenService {

	private final ReopenRepository reopenRepository;
	private final UserLoginRepository userLoginRepository;

//	public Page<ReopenReportDTO> getReopenReport(String search, LocalDateTime fromDate, LocalDateTime toDate,
//	        Integer reopenById, boolean allUsers, List<Integer> ids, Pageable pageable) {
//		System.err.println("CONTROLLER allUsers=" + allUsers + " ids=" + ids);
//	    return reopenRepository.getReopenReport(
//	            search,
//	            fromDate,
//	            toDate,
//	            (reopenById == null || reopenById == 0) ? null : reopenById,
//	            allUsers,     // applyScope: filter by user only when a user list was sent
//	            ids,           // scopeIds
//	            pageable);
//	}

	public Page<ReopenReportDTO> getReopenReport(String search, LocalDateTime fromDate, LocalDateTime toDate,
			Integer reopenById, Integer userId, Integer loginLevel, Pageable pageable) {

		int level = loginLevel == null ? 1 : loginLevel;
		List<Integer> teamIds = resolveTeamIds(userId, level);
		int hasTeamIds = teamIds.isEmpty() ? 0 : 1;
		if (teamIds.isEmpty()) {
			teamIds = Collections.singletonList(-1); // IN () with an empty list breaks the query
		}

		return reopenRepository.getReopenReport(search, fromDate, toDate,
				(reopenById == null || reopenById == 0) ? null : reopenById, userId, level, hasTeamIds, teamIds,
				pageable);
	}

	public List<ReopenUserDropdownDTO> getAssignedToUsersInReopenReport() {
		return reopenRepository.findAssignedToUsersInReopenReport();
	}

	public List<ReopenUserDropdownDTO> getReopenedByUsersInReopenReport(
	        Integer serviceId, Integer userId, Integer loginLevel, List<Integer> teamIds) {

	    boolean hasTeam = teamIds != null && !teamIds.isEmpty();

	    return reopenRepository.findReopenedByUsersInReopenReport(
	            serviceId,
	            userId,
	            loginLevel,
	            hasTeam ? 1 : 0,
	            hasTeam ? teamIds : List.of(-1));
	}

//	public Page<ReopenAssignedUserCountProjection> getReopenCountByAssignedUser(LocalDateTime fromDate, LocalDateTime toDate,
//			String search, String departmentIds, Pageable pageable) {
//		return reopenRepository.getReopenCountByAssignedUser(fromDate, toDate, search, departmentIds, pageable);
//	}
	public Page<ReopenAssignedUserCountProjection> getReopenCountByAssignedUser(LocalDateTime fromDate,
			LocalDateTime toDate, String search, String departmentIds, Integer userId, Integer loginLevel,
			Pageable pageable, List<Integer> scopeIds) {

		int level = loginLevel == null ? 1 : loginLevel;
		List<Integer> teamIds = resolveTeamIds(userId, level);
		int hasTeamIds = teamIds.isEmpty() ? 0 : 1;
		if (teamIds.isEmpty()) {
			teamIds = Collections.singletonList(-1);
		}

		int scopeFilter = (scopeIds == null || scopeIds.isEmpty()) ? 0 : 1;
		if (scopeFilter == 0) {
			scopeIds = Collections.singletonList(-1);
		}

		return reopenRepository.getReopenCountByAssignedUser(fromDate, toDate, search, departmentIds, userId, level,
				hasTeamIds, teamIds, pageable, scopeFilter, scopeIds);
	}

	/**
	 * TL = self + reportees, Director = self + reportees + their reportees, others
	 * = empty
	 */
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
}
