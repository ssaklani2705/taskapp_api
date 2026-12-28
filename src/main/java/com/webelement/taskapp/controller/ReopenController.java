package com.webelement.taskapp.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webelement.taskapp.dto.ReopenAssignedUserCountProjection;
import com.webelement.taskapp.dto.ReopenReportDTO;
import com.webelement.taskapp.repo.UserLoginRepository;
import com.webelement.taskapp.service.ReopenService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/admin")
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@RequiredArgsConstructor
public class ReopenController {

	
	private final ReopenService reopenService;
	private final UserLoginRepository userLoginRepository;

	static final Logger logger = LoggerFactory.getLogger(ReopenService.class);

	@GetMapping("/reopen-report")
	public ResponseEntity<?> getReopenReport(
	        @RequestParam(required = false) String search,
	        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
	        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate,
	        @RequestParam(required = false) Integer reopenById,
	        @RequestParam Integer userId,
	        @RequestParam(defaultValue = "1") Integer loginLevel,
	        @RequestParam(defaultValue = "0") int page,
	        @RequestParam(defaultValue = "10") int size) {

	    Map<String, Object> response = new HashMap<>();

	    try {
	        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
	            return ResponseEntity.badRequest()
	                    .body(Map.of("success", false, "message", "From Date cannot be after To Date"));
	        }

	        Page<ReopenReportDTO> result = reopenService.getReopenReport(
	                search, fromDate, toDate, reopenById, userId, loginLevel, PageRequest.of(page, size));

	        response.put("success", true);
	        response.put("message", "Reopen report fetched successfully");
	        response.put("data", result.getContent());
	        response.put("currentPage", result.getNumber());
	        response.put("totalItems", result.getTotalElements());
	        response.put("totalPages", result.getTotalPages());

	        return ResponseEntity.ok(response);

	    } catch (Exception e) {
	        logger.error("Error fetching reopen report", e);

	        response.put("success", false);
	        response.put("message", e.getMessage());
	        response.put("data", null);

	        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	    }
	}
	
//	@GetMapping("/reopen-report")
//	public ResponseEntity<?> getReopenReport(
//	        @RequestParam(required = false) String search,
//	        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
//	        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate,
//	        @RequestParam(required = false) Integer reopenById,
//	        @RequestParam(required = false) List<Integer> addedByIds,
//	        @RequestParam(defaultValue = "false") boolean includeTeam,
//	        @RequestParam(defaultValue = "N") String isAdmin,
//	        @RequestParam(defaultValue = "0") int page,
//	        @RequestParam(defaultValue = "10") int size) {
//
//	    Map<String, Object> response = new HashMap<>();
//
//	    try {
//	        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
//	            return ResponseEntity.badRequest()
//	                    .body(Map.of("success", false, "message", "From Date cannot be after To Date"));
//	        }
//
//	        boolean adminUser = "Y".equalsIgnoreCase(isAdmin);
//
//	        if (!adminUser && (addedByIds == null || addedByIds.isEmpty())) {
//	            return ResponseEntity.status(HttpStatus.FORBIDDEN)
//	                    .body(Map.of("success", false, "message", "User filter is required"));
//	        }
//
//	        if (includeTeam && addedByIds != null && !addedByIds.isEmpty()) {
//	            addedByIds = expandTeam(addedByIds);
//	            System.err.println("expanded ids = " + addedByIds);
//	        }
//
//	        boolean allUsers = adminUser && (addedByIds == null || addedByIds.isEmpty());
//	        List<Integer> ids = allUsers ? List.of(-1) : addedByIds;
//
//	        Pageable pageable = PageRequest.of(page, size);
//	      
//	        Page<ReopenReportDTO> result = reopenService.getReopenReport(
//	                search, fromDate, toDate, reopenById, allUsers, ids, pageable);
//
//	        response.put("success", true);
//	        response.put("message", "Reopen report fetched successfully");
//	        response.put("data", result.getContent());
//	        response.put("currentPage", result.getNumber());
//	        response.put("totalItems", result.getTotalElements());
//	        response.put("totalPages", result.getTotalPages());
//
//	        return ResponseEntity.ok(response);
//
//	    } catch (Exception e) {
//	        logger.error("Error fetching reopen report", e);
//
//	        response.put("success", false);
//	        response.put("message", e.getMessage());
//	        response.put("data", null);
//
//	        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
//	    }
//	}

	// same as reimbursement: the picked users plus everyone under them
	private List<Integer> expandTeam(List<Integer> start) {
	    Set<Integer> all = new LinkedHashSet<>(start);
	    List<Integer> level = new ArrayList<>(start);
	    while (!level.isEmpty()) {
	        List<Integer> next = new ArrayList<>(userLoginRepository.findUserIdsByReportingIds(level));
	        next.removeAll(all); // also stops any reporting loop in the data
	        all.addAll(next);
	        level = next;
	    }
	    return new ArrayList<>(all);
	}

	@GetMapping("/reopen-report/assigned-users")
	public ResponseEntity<?> getAssignedToUsersInReopenReport() {
		try {
			return ResponseEntity.ok(reopenService.getAssignedToUsersInReopenReport());
		} catch (Exception e) {
			logger.error("Error fetching reopen report assigned users", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Collections.emptyList());
		}
	}

	@GetMapping("/reopen-report/reopened-by-users")
	public ResponseEntity<?> getReopenedByUsersInReopenReport(
	        @RequestParam(required = false) Integer serviceId,
	        @RequestParam Integer userId,
	        @RequestParam Integer loginLevel,
	        @RequestParam(required = false) List<Integer> teamIds) {
	    try {
	        return ResponseEntity.ok(
	                reopenService.getReopenedByUsersInReopenReport(serviceId, userId, loginLevel, teamIds));
	    } catch (Exception e) {
	        logger.error("Error fetching reopened by users", e);
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Collections.emptyList());
	    }
	}
	
//	@GetMapping("/reopen-report/assigned-user-count")
//	public ResponseEntity<Page<ReopenAssignedUserCountProjection>> getReopenCountByAssignedUser(
//			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
//			@RequestParam(required = false) String fromDate, @RequestParam(required = false) String toDate,
//			@RequestParam(required = false) String search, @RequestParam(required = false) String departmentIds) {
//
//
//		LocalDateTime fromDateTime = (fromDate == null || fromDate.trim().isEmpty()) ? null
//				: LocalDate.parse(fromDate).atStartOfDay();
//
//
//		LocalDateTime toDateTime = (toDate == null || toDate.trim().isEmpty()) ? null
//				: LocalDate.parse(toDate).plusDays(1).atStartOfDay();
//
//
//		Pageable pageable = PageRequest.of(page, size);
//
//
//		Page<ReopenAssignedUserCountProjection> result = reopenService.getReopenCountByAssignedUser(fromDateTime, toDateTime,
//				search, departmentIds, pageable);
//
//
//		return ResponseEntity.ok(result);
//	}
	
	@GetMapping("/reopen-report/assigned-user-count")
	public ResponseEntity<Page<ReopenAssignedUserCountProjection>> getReopenCountByAssignedUser(
	        @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
	        @RequestParam(required = false) String fromDate, @RequestParam(required = false) String toDate,
	        @RequestParam(required = false) String search, @RequestParam(required = false) String departmentIds,
	        @RequestParam(required = false) String userIds,
	        @RequestParam Integer userId, @RequestParam(defaultValue = "1") Integer loginLevel) {

	    LocalDateTime fromDateTime = (fromDate == null || fromDate.trim().isEmpty()) ? null
	            : LocalDate.parse(fromDate).atStartOfDay();
	    LocalDateTime toDateTime = (toDate == null || toDate.trim().isEmpty()) ? null
	            : LocalDate.parse(toDate).plusDays(1).atStartOfDay();

	    List<Integer> scopeUserIds = (userIds == null || userIds.trim().isEmpty())
	            ? Collections.emptyList()
	            : Arrays.stream(userIds.split(","))
	                    .map(String::trim)
	                    .filter(s -> !s.isEmpty())
	                    .map(Integer::valueOf)
	                    .collect(Collectors.toList());

	    return ResponseEntity.ok(reopenService.getReopenCountByAssignedUser(
	            fromDateTime, toDateTime, search, departmentIds, userId, loginLevel,
	            PageRequest.of(page, size), scopeUserIds));
	}
}
