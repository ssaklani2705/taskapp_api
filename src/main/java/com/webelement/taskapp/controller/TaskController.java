package com.webelement.taskapp.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.webelement.taskapp.common.ExecutiveRequest;
import com.webelement.taskapp.common.ExecutiveResponse;
import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.dto.ApiResponse;
import com.webelement.taskapp.dto.DepartmentFilterProjection;
import com.webelement.taskapp.dto.TaskCategoryDTO;
import com.webelement.taskapp.dto.TaskDetailsDTO;
import com.webelement.taskapp.dto.TaskEditDTO;
import com.webelement.taskapp.dto.TaskRatingSummaryProjection;
import com.webelement.taskapp.dto.UpdateTaskAssignedUserDTO;
import com.webelement.taskapp.dto.UpdateTaskBuddyDTO;
import com.webelement.taskapp.dto.UpdateTaskStatusDTO;
import com.webelement.taskapp.dto.UserActiveDTO;
import com.webelement.taskapp.entity.ClientEntity;
import com.webelement.taskapp.entity.PlanEntity;
import com.webelement.taskapp.entity.TaskEntity;
import com.webelement.taskapp.entity.UserLoginEntity;
import com.webelement.taskapp.repo.ClientRepository;
import com.webelement.taskapp.repo.DesignationRepository;
import com.webelement.taskapp.repo.PlanRepo;
import com.webelement.taskapp.repo.TaskCategoryRepository;
import com.webelement.taskapp.repo.UserLoginRepository;
import com.webelement.taskapp.service.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/admin/task")
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@RequiredArgsConstructor
public class TaskController {

	private final TaskService taskService;
	private final ClientRepository clientRepository;
	private final TaskCategoryRepository taskCategoryRepository;
	private final UserLoginRepository userLoginRepository;
	private final DesignationRepository designationRepository;
	private static final Logger logger = LoggerFactory.getLogger(TaskController.class);

//	@GetMapping("/rating-summary")
//	public Page<TaskRatingSummaryProjection> getTaskRatingSummary(
//			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
//			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
//			@RequestParam(required = false) String username,
//			@RequestParam(required = false) List<Integer> departmentIds, @RequestParam(defaultValue = "0") int page,
//			@RequestParam(defaultValue = "10") int size) {
//		return taskService.getTaskRatingSummary(fromDate, toDate, username, departmentIds, page, size);
//	}
	@GetMapping("/rating-summary")
	public Page<TaskRatingSummaryProjection> getTaskRatingSummary(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
			@RequestParam(required = false) String username,
			@RequestParam(required = false) List<Integer> departmentIds,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam Integer userId,
			@RequestParam(defaultValue = "1") Integer loginLevel) {
		return taskService.getTaskRatingSummary(fromDate, toDate, username, departmentIds, page, size,
				userId, loginLevel);
	}

	@GetMapping("/rating-summary/departments")
	public List<DepartmentFilterProjection> getRatingReportDepartments(
			@RequestParam(required = false) String username) {
		return taskService.getRatingReportDepartments(username);
	}

	@PutMapping("/updateAssignedUser")
	public ResponseEntity<ApiResponse<?>> updateTaskAssignedUser(@RequestBody UpdateTaskAssignedUserDTO request) {
		return taskService.updateTaskAssignedUser(request.getTaskId(), request.getAssignedTo(), request.getUserId(),
				request.getRemarks(), request.getDate(), request.getEndDate(), request.getBuddyId());
	}

	@PutMapping("/updateTaskBuddy")
	public ResponseEntity<ApiResponse<?>> updateTaskBuddy(@RequestBody UpdateTaskBuddyDTO request) {
		return taskService.updateTaskBuddy(request.getTaskId(), request.getBuddyId(), request.getUserId(),
				request.getRemarks(), request.getStartDate(), request.getEndDate());
	}

	@PostMapping("/deleteTask")
	public ResponseEntity<ResponseApi<String>> deleteTask(@RequestParam int taskId, @RequestParam int createdBy)
			throws Exception {

		return taskService.deleteTask(taskId, createdBy);
	}

	@GetMapping("/getTaskDetailsById")
	public ResponseEntity<?> getTaskDetailsById(@RequestParam Integer taskId) {

		Map<String, Object> response = new HashMap<>();

		try {

			TaskEditDTO task = taskService.getTaskById(taskId);

			response.put("success", true);

			response.put("message", "Task details fetched successfully");

			response.put("data", task);

			return ResponseEntity.ok(response);

		} catch (Exception e) {

			e.printStackTrace();

			response.put("success", false);

			response.put("message", e.getMessage());

			response.put("data", null);

			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
		}
	}

//	@GetMapping("/getTaskDetails")
//	public Map<String, Object> findTaskDetails(@RequestParam int page, @RequestParam int size,
//			@RequestParam int statusIndex, @RequestParam String search,
//			@RequestParam(required = false, defaultValue = "0") Integer clientId,
//
//			@RequestParam(required = false, defaultValue = "0") Integer taskCategoryId,
//
//			@RequestParam(required = false, defaultValue = "0") Integer assignedTo,
//
//			@RequestParam(required = false, defaultValue = "0") Integer priority,
//			@RequestParam(required = false) String fromDate, @RequestParam(required = false) String toDate,
//			@RequestParam(required = false) String isAdmin,
//			@RequestParam(required = false, defaultValue = "0") Integer userId,
//			@RequestParam(required = false, defaultValue = "-1") String taskStatusIds,
//			@RequestParam(required = false) String loginType,
//			@RequestParam(required = false, defaultValue = "") String dashboardFilter,
//			@RequestParam(required = false) String isHod, @RequestParam(required = true) Integer taskId,
//			@RequestParam(defaultValue = "0") Integer assignedToMe,
//			@RequestParam(defaultValue = "0") Integer assignedByMe) {
//
////			System.err.println("[ "+ statusIndex +" ]");
//		boolean ignoreTaskStatusFilter = false;
//		LinkedHashSet<Short> taskStatusSet = new LinkedHashSet<>();
//		if (taskStatusIds != null && !taskStatusIds.trim().isEmpty()) {
//			taskStatusSet = Arrays.stream(taskStatusIds.split(",")).map(String::trim).filter(s -> !s.isEmpty())
//					.map(Short::valueOf).collect(Collectors.toCollection(LinkedHashSet::new));
//		}
//
//		Page<TaskDetailsDTO> pageData = taskService.findTaskDetails(page, size, statusIndex, search, clientId,
//				taskCategoryId, assignedTo, priority, fromDate, toDate, isAdmin, userId, taskStatusSet, loginType,
//				dashboardFilter, isHod, ignoreTaskStatusFilter, taskId, assignedToMe, assignedByMe);
//		Map<String, Object> response = new HashMap<>();
//		response.put("data", pageData.getContent());
//		response.put("totalElements", pageData.getTotalElements());
//		return response;
//	}
	
	// ===================== 1. CONTROLLER =====================
	@GetMapping("/getTaskDetails")
	public Map<String, Object> findTaskDetails(@RequestParam int page, @RequestParam int size,
			@RequestParam int statusIndex, @RequestParam String search,
			@RequestParam(required = false, defaultValue = "0") Integer clientId,
			@RequestParam(required = false, defaultValue = "0") Integer taskCategoryId,
			@RequestParam(required = false, defaultValue = "0") Integer assignedTo,
			@RequestParam(required = false, defaultValue = "0") Integer priority,
			@RequestParam(required = false) String fromDate, @RequestParam(required = false) String toDate,
			@RequestParam(required = false) String isAdmin,
			@RequestParam(required = false, defaultValue = "0") Integer userId,
			@RequestParam(required = false, defaultValue = "-1") String taskStatusIds,
			@RequestParam(required = false) String loginType,
			@RequestParam(required = false, defaultValue = "") String dashboardFilter,
			@RequestParam(required = false) String isHod, @RequestParam(required = true) Integer taskId,
			@RequestParam(defaultValue = "0") Integer assignedToMe,
			@RequestParam(defaultValue = "0") Integer assignedByMe,
			@RequestParam(required = false, defaultValue = "") String assignedToIds,
			@RequestParam(required = false, defaultValue = "") String teamIds,
			@RequestParam(required = false, defaultValue = "0") Integer loginLevel) {

		boolean ignoreTaskStatusFilter = false;
		LinkedHashSet<Short> taskStatusSet = new LinkedHashSet<>();
		if (taskStatusIds != null && !taskStatusIds.trim().isEmpty()) {
			taskStatusSet = Arrays.stream(taskStatusIds.split(",")).map(String::trim).filter(s -> !s.isEmpty())
					.map(Short::valueOf).collect(Collectors.toCollection(LinkedHashSet::new));
		}

		List<Integer> assigneeIds = Arrays.stream(assignedToIds.split(",")).map(String::trim)
				.filter(s -> !s.isEmpty()).map(Integer::valueOf).distinct().collect(Collectors.toList());

		List<Integer> teamIdList = Arrays.stream(teamIds.split(",")).map(String::trim)
				.filter(s -> !s.isEmpty()).map(Integer::valueOf).distinct().collect(Collectors.toList());

		Page<TaskDetailsDTO> pageData = taskService.findTaskDetails(page, size, statusIndex, search, clientId,
				taskCategoryId, assignedTo, priority, fromDate, toDate, isAdmin, userId, taskStatusSet, loginType,
				dashboardFilter, isHod, ignoreTaskStatusFilter, taskId, assignedToMe, assignedByMe, assigneeIds, teamIdList, loginLevel);

		Map<String, Object> response = new HashMap<>();
		response.put("data", pageData.getContent());
		response.put("totalElements", pageData.getTotalElements());
		return response;
	}

	// service of the logged-in user; 0 when the user has none (System Admin, CGM)
	private int findUserServiceId(Integer userId) {
		return userLoginRepository.findById(userId).map(UserLoginEntity::getServiceId).filter(id -> id > 0).orElse(0);
	}

//	@Autowired private ClientRepository clientRepository;
	@Autowired
	private PlanRepo planRepository; // JpaRepository<PlanEntity, Integer>

	private static final int HIDE_FROM_MANAGER_TYPE = 1; // i_type value hidden from managers

//	@GetMapping("/getTaskFilterDataOnChange")
//	public Map<String, Object> getTaskFilterDataOnChange(@RequestParam String isAdmin, @RequestParam Integer userId,
//			@RequestParam String loginType, @RequestParam(required = false) Integer clientId,
//			@RequestParam String isHod, @RequestParam(value = "userType", required = false) Integer userType) {
//
//		Map<String, Object> response = new HashMap<>();
//
//		boolean managerLogin = "manager".equalsIgnoreCase(loginType);
//		boolean managerType = userType != null && userType == 2; // 1 = Internal, 2 = External
////		boolean excludeDepts = managerLogin || managerType;
//		boolean hideEmployeeOnly = managerLogin || managerType;
//
//		boolean clientSelected = clientId != null && clientId > 0;
//
//		// Plan-based service filter (only when a client is selected)
//		boolean filterByPlan = false;
//		List<Integer> serviceIds = List.of(-1);
//
//		if (clientSelected) {
//			Integer planId = clientRepository.findById(clientId).map(ClientEntity::getPlanId).orElse(null);
//
//			if (planId != null) {
//				String csv = planRepository.findById(planId).map(PlanEntity::getServiceIds).orElse(null);
//
//				List<Integer> parsed = parseIds(csv);
//				if (!parsed.isEmpty()) {
//					filterByPlan = true;
//					serviceIds = parsed;
//				}
//			}
//		}
//
//		response.put("taskCategories", taskCategoryRepository.findActiveTaskCategoriesFilteredNew(hideEmployeeOnly,
//				HIDE_FROM_MANAGER_TYPE, filterByPlan, serviceIds, findUserServiceId(userId)));
//
//		// Assigned users depend on the client, so load them only when one is selected
//		if (clientSelected) {
//			response.put("assignedUsers", userLoginRepository.findActiveUsers(clientId));
//		}
//		return response;
//	}
	
	@GetMapping("/getTaskFilterDataOnChange")
	public Map<String, Object> getTaskFilterDataOnChange(@RequestParam String isAdmin, @RequestParam Integer userId,
			@RequestParam String loginType, @RequestParam(required = false) Integer clientId,
			@RequestParam String isHod, @RequestParam(value = "userType", required = false) Integer userType) {

		Map<String, Object> response = new HashMap<>();

		// 1 = Employee, 2 = Manager
//		boolean managerType = userType != null && userType == 2;

		response.put("taskCategories", taskCategoryRepository.findActiveTaskCategoriesFilteredNew(userType, findUserServiceId(userId)));

		// Assigned users depend on the client, so load them only when one is selected
		if (clientId != null && clientId > 0) {
			response.put("assignedUsers", userLoginRepository.findActiveUsers(clientId));
		}
		return response;
	}

	private List<Integer> parseIds(String csv) {
		if (csv == null || csv.trim().isEmpty())
			return Collections.emptyList();
		return Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).map(s -> {
			try {
				return Integer.valueOf(s);
			} catch (NumberFormatException e) {
				return null;
			}
		}).filter(Objects::nonNull).collect(Collectors.toList());
	}
	
	
	@GetMapping("/reassignUserFilterData")
	public Map<String, Object> reassignUserFilterData(
	        @RequestParam Integer userId,            // logged-in user (not used for the list)
	        @RequestParam String loginType,
	        @RequestParam(required = false) Integer clientId,
	        @RequestParam Integer categoryId,
	        @RequestParam String startDate,
	        @RequestParam String endDate,
	        @RequestParam int systemFlag,
	        @RequestParam(required = false) Integer userType,
	        @RequestParam Integer assignedTo) {      // current assignee of the task

	    Map<String, Object> response = new HashMap<>();
	    Map<Integer, Integer> levels = new HashMap<>();

	    // Weekly-off check
	    Set<Short> weeklyOffDays = Collections.emptySet();
	    if (startDate != null && !startDate.trim().isEmpty()
	            && endDate != null && !endDate.trim().isEmpty()) {
	        LocalDate start = LocalDate.parse(startDate.substring(0, 10));
	        LocalDate end = LocalDate.parse(endDate.substring(0, 10));
	        weeklyOffDays = getWeeklyOffDays(start, end);
	    }

	    int safeClientId = (clientId != null) ? clientId : 0;
	    Set<Short> off = weeklyOffDays.isEmpty() ? Set.of((short) -1) : weeklyOffDays;

	    // Designation of the ASSIGNEE (not the logged-in user)
	    Integer designationId = userLoginRepository.findById(assignedTo)
	            .map(u -> u.getDesignationId())
	            .orElse(null);

	    boolean isCgm = Integer.valueOf(2).equals(designationId);
	    boolean isDirector = Integer.valueOf(3).equals(designationId);

	    if (isCgm) {

	        // Assignee is CGM: all active Directors, TLs and Executives
	        List<UserActiveDTO> list = userLoginRepository.findActiveDirectorTlExecutives()
	                .stream()
	                .map(u -> new UserActiveDTO(u.getUserId(), u.getFirstName(), u.getIsHod()))
	                .collect(Collectors.toList());

	        response.put("assignedUsers", orderByTeam(list, levels));

	    } else if (isDirector) {

	        // Assignee is Director: Director + own TLs + Executives under them
	        response.put("assignedUsers",
	                orderByTeam(userLoginRepository.findDirectorTeam(assignedTo, off), levels));

	    } else if ("manager".equalsIgnoreCase(loginType)) {

	        // Manager login (flat list, same as before)
	        response.put("assignedUsers",
	                userLoginRepository.findActiveUsers(
	                        safeClientId, categoryId, off, systemFlag, userType));

	    } else {

	        // Assignee is TL or Executive: the assignee's team
	        response.put("assignedUsers",
	                orderByTeam(userLoginRepository.findAssignableUsers(
	                        categoryId, off, resolveTeamTlId(assignedTo), TL_EXEC_DESIGNATIONS), levels));
	    }

	    response.put("levels", levels);
	    response.put("maxHours", taskCategoryRepository.findDueTimeByCategoryId(categoryId));

	    return response;
	}
	
	@GetMapping("/changesCategoryIdgetUserFilterData")
	public Map<String, Object> changesCategoryIdgetUserFilterData(
	        @RequestParam String isAdmin,
	        @RequestParam Integer userId,
	        @RequestParam String loginType,
	        @RequestParam(required = false) Integer clientId,
	        @RequestParam Integer categoryId,
	        @RequestParam String startDate,
	        @RequestParam String endDate,
	        @RequestParam int systemFlag,
	        @RequestParam(required = false) Integer userType) {

	    Map<String, Object> response = new HashMap<>();

	    // userId -> depth in the team (0 = top, 1 = under them, 2 = next)
	    Map<Integer, Integer> levels = new HashMap<>();

	    // Weekly-off check
	    Set<Short> weeklyOffDays = Collections.emptySet();

	    if (startDate != null && !startDate.trim().isEmpty()
	            && endDate != null && !endDate.trim().isEmpty()) {

	        LocalDate start = LocalDate.parse(startDate.substring(0, 10));
	        LocalDate end = LocalDate.parse(endDate.substring(0, 10));

	        weeklyOffDays = getWeeklyOffDays(start, end);
	    }

	    int safeClientId = (clientId != null) ? clientId : 0;

	    // IN (...) must not receive an empty set
	    Set<Short> off = weeklyOffDays.isEmpty()
	            ? Set.of((short) -1)
	            : weeklyOffDays;

	    // Get logged-in user's designation
	    Integer designationId = userLoginRepository.findById(userId)
	            .map(u -> u.getDesignationId())
	            .orElse(null);

	    // Designation 2 = CGM, 3 = Director
	    boolean isCgm = Integer.valueOf(2).equals(designationId);
	    boolean isDirector = Integer.valueOf(3).equals(designationId);

	    if ("Y".equalsIgnoreCase(isAdmin) || isCgm) {

	        // Admin or CGM: all active Directors, TLs and Executives
	        List<UserActiveDTO> list = userLoginRepository.findActiveDirectorTlExecutives()
	                .stream()
	                .map(u -> new UserActiveDTO(u.getUserId(), u.getFirstName(), u.getIsHod()))
	                .collect(Collectors.toList());

	        response.put("assignedUsers", orderByTeam(list, levels));

	    } else if (isDirector) {

	        // Director + own TLs + Executives under those TLs
	        response.put("assignedUsers",
	                orderByTeam(userLoginRepository.findDirectorTeam(userId, off), levels));

	    } else if ("manager".equalsIgnoreCase(loginType)) {

	        // Manager login (flat list)
	        response.put("assignedUsers",
	                userLoginRepository.findActiveUsers(
	                        safeClientId, categoryId, off, systemFlag, userType));

	    } else {

	        // TL and Executive logins
	        response.put("assignedUsers",
	                orderByTeam(userLoginRepository.findAssignableUsers(
	                        categoryId, off, resolveTeamTlId(userId), TL_EXEC_DESIGNATIONS), levels));
	    }

	    response.put("levels", levels);

	    // Maximum hours
	    response.put("maxHours",
	            taskCategoryRepository.findDueTimeByCategoryId(categoryId));

	    return response;
	}

	/** Orders the list as: TL, then that TL's executives, then the next TL */
	private List<UserActiveDTO> orderByTeam(List<UserActiveDTO> users, Map<Integer, Integer> levels) {
	    List<UserActiveDTO> sorted = new ArrayList<>(users);
	    sorted.sort(Comparator.comparing(UserActiveDTO::getFirstName,
	            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));

	    Set<Integer> ids = sorted.stream()
	            .map(UserActiveDTO::getUserId)
	            .collect(Collectors.toSet());

	    Map<Integer, Integer> reportsTo = new HashMap<>();
	    for (UserLoginEntity u : userLoginRepository.findAllById(ids)) {
	        reportsTo.put(u.getUserId(), u.getReportingPersonId());
	    }

	    Map<Integer, List<UserActiveDTO>> teams = new HashMap<>();
	    List<UserActiveDTO> top = new ArrayList<>();

	    for (UserActiveDTO user : sorted) {
	        Integer boss = reportsTo.get(user.getUserId());
	        if (boss != null && ids.contains(boss)) {
	            teams.computeIfAbsent(boss, k -> new ArrayList<>()).add(user);
	        } else {
	            top.add(user);
	        }
	    }

	    Set<UserActiveDTO> result = new LinkedHashSet<>();
	    top.forEach(user -> addWithTeam(user, teams, result, levels, 0));
	    result.addAll(sorted); // keeps anyone missed because of circular reporting

	    return new ArrayList<>(result);
	}

	private void addWithTeam(UserActiveDTO user, Map<Integer, List<UserActiveDTO>> teams,
	        Set<UserActiveDTO> result, Map<Integer, Integer> levels, int level) {
	    if (result.add(user)) {
	        levels.put(user.getUserId(), level);
	        teams.getOrDefault(user.getUserId(), Collections.emptyList())
	                .forEach(member -> addWithTeam(member, teams, result, levels, level + 1));
	    }
	}

//	@GetMapping("/changesCategoryIdgetUserFilterData")
//	public Map<String, Object> changesCategoryIdgetUserFilterData(
//	        @RequestParam String isAdmin,
//	        @RequestParam Integer userId,
//	        @RequestParam String loginType,
//	        @RequestParam(required = false) Integer clientId,
//	        @RequestParam Integer categoryId,
//	        @RequestParam String startDate,
//	        @RequestParam String endDate,
//	        @RequestParam int systemFlag,
//	        @RequestParam(required = false) Integer userType) {
//
//	    Map<String, Object> response = new HashMap<>();
//
//	    // Weekly-off check
//	    Set<Short> weeklyOffDays = Collections.emptySet();
//
//	    if (startDate != null && !startDate.trim().isEmpty()
//	            && endDate != null && !endDate.trim().isEmpty()) {
//
//	        LocalDate start = LocalDate.parse(startDate.substring(0, 10));
//	        LocalDate end = LocalDate.parse(endDate.substring(0, 10));
//
//	        weeklyOffDays = getWeeklyOffDays(start, end);
//	    }
//
//	    int safeClientId = (clientId != null) ? clientId : 0;
//
//	    // IN (...) must not receive an empty set
//	    Set<Short> off = weeklyOffDays.isEmpty()
//	            ? Set.of((short) -1)
//	            : weeklyOffDays;
//
//	    // Get logged-in user's designation
//	    Integer designationId = userLoginRepository.findById(userId)
//	            .map(u -> u.getDesignationId())
//	            .orElse(null);
//
//	    // Designation 2 = CGM
//	    // Designation 3 = Director
//	    boolean isCgm = Integer.valueOf(2).equals(designationId);
//	    boolean isDirector = Integer.valueOf(3).equals(designationId);
//
//	    // Admin or CGM: show all active Directors, TLs and Executives
//	    if ("Y".equalsIgnoreCase(isAdmin) || isCgm) {
//
//	        response.put("assignedUsers",
//	                userLoginRepository.findActiveDirectorTlExecutives());
//
//	    } else if (isDirector) {
//
//	        // Director + own TLs + Executives under those TLs
//	        response.put("assignedUsers",
//	                sortAssignees(
//	                        userLoginRepository.findDirectorTeam(userId, off),
//	                        userId));
//
//	    } else if ("manager".equalsIgnoreCase(loginType)) {
//
//	        // Manager login
//	        response.put("assignedUsers",
//	                userLoginRepository.findActiveUsers(
//	                        safeClientId,
//	                        categoryId,
//	                        weeklyOffDays,
//	                        systemFlag,
//	                        userType));
//
//	    } else {
//
//	        // TL and Executive logins
//	        response.put("assignedUsers",
//	                sortAssignees(
//	                        userLoginRepository.findAssignableUsers(
//	                                categoryId,
//	                                off,
//	                                resolveTeamTlId(userId),
//	                                TL_EXEC_DESIGNATIONS),
//	                        userId));
//	    }
//
//	    // Maximum hours
//	    response.put("maxHours",
//	            taskCategoryRepository.findDueTimeByCategoryId(categoryId));
//
//	    return response;
//	}
	
	
	private List<UserActiveDTO> sortAssignees(List<UserActiveDTO> users, Integer loginUserId) {
		Map<Integer, Integer> designationSeq = new HashMap<>();
		designationRepository.findAll().forEach(d -> {
			if (d.getSequence() != null) {
				designationSeq.put(d.getDesignationId(), d.getSequence());
			}
		});

		Map<Integer, Integer> userSeq = new HashMap<>();
		userLoginRepository.findAllById(users.stream().map(UserActiveDTO::getUserId).collect(Collectors.toList()))
				.forEach(u -> userSeq.put(u.getUserId(),
						designationSeq.getOrDefault(u.getDesignationId(), Integer.MAX_VALUE)));

		return users.stream()
				.sorted(Comparator
						// false comes before true, so self goes last
						.comparing((UserActiveDTO u) -> Objects.equals(u.getUserId(), loginUserId))
						.thenComparing(u -> userSeq.getOrDefault(u.getUserId(), Integer.MAX_VALUE))
						.thenComparing(u -> Objects.toString(u.getFirstName(), ""), String.CASE_INSENSITIVE_ORDER))
				.collect(Collectors.toList());
	}

	@GetMapping("/getTaskFilterData")
	public Map<String, Object> getTaskFilterData(@RequestParam String isAdmin, @RequestParam Integer userId,
			@RequestParam String loginType, @RequestParam String isHod) {

		// CHANGED: clients are now filtered by the user's designation and service
		CompletableFuture<List<?>> clientsFuture = CompletableFuture
				.supplyAsync(() -> findClientsForUser(userId, loginType));

		CompletableFuture<List<?>> taskCategoriesFuture = CompletableFuture
				.supplyAsync(() -> findTaskCategoriesForUser(userId));

		CompletableFuture<List<UserActiveDTO>> assignedUsersFuture = CompletableFuture.supplyAsync(() -> {
			List<UserActiveDTO> users = new ArrayList<>(userLoginRepository.findActiveUsers());
			users.add(0, new UserActiveDTO(0, "Unassigned User", ""));
			return users;
		});

		CompletableFuture.allOf(clientsFuture, taskCategoriesFuture, assignedUsersFuture).join();

		Map<String, Object> response = new HashMap<>();
		response.put("clients", clientsFuture.join());
		response.put("taskCategories", taskCategoriesFuture.join());
		response.put("assignedUsers", assignedUsersFuture.join());

		return response;
	}

	// category list
	private List<TaskCategoryDTO> findTaskCategoriesForUser(Integer userId) {

		// service of the logged-in user (System Admin / CGM have none)
		Integer serviceId = userLoginRepository.findById(userId).map(UserLoginEntity::getServiceId).orElse(null);

		// no service on the user: show every active category
		if (serviceId == null || serviceId <= 0) {
			return taskCategoryRepository.findAllActiveTaskCategories();
		}

		return taskCategoryRepository.findActiveTaskCategoriesByService(serviceId);
	}

	// Client list
	private static final Short ACTIVE = 1;

	private static final int SERVICE_ACCOUNTS = 2;
	private static final int SERVICE_CRM = 3;
	private static final int SERVICE_TAXATION = 4;

	private static final Set<Integer> TL_DESIGNATIONS = Set.of(4, 6, 8, 10);
	private static final Set<Integer> EXECUTIVE_DESIGNATIONS = Set.of(5, 7, 9, 11);

	private static final Set<Integer> DIRECTOR_DESIGNATIONS = Set.of(3);// new

	private List<ClientEntity> findClientsForUser(Integer userId, String loginType) {

		// manager login: keep the existing behaviour
		if ("manager".equalsIgnoreCase(loginType)) {
			return clientRepository.findAllActiveClients(userId, loginType);
		}

		UserLoginEntity user = userLoginRepository.findById(userId).orElse(null);
		if (user == null || user.getDesignationId() == null || user.getServiceId() == null) {
			return clientRepository.findAllActiveClients(userId, loginType);
		}

		int designationId = user.getDesignationId();
		int serviceId = user.getServiceId();

		// Director (login type 2) of Accounts: only clients with the accounts flag
		if (DIRECTOR_DESIGNATIONS.contains(designationId) && serviceId == SERVICE_ACCOUNTS) {
			return clientRepository.findByStatusAndAccountsFlagOrderByNameAsc(ACTIVE, (short) 1);
		}

		boolean isTl = TL_DESIGNATIONS.contains(designationId);
		boolean isExecutive = EXECUTIVE_DESIGNATIONS.contains(designationId);

		// System Admin, CGM, other Directors and anyone else: all active clients
		if (!isTl && !isExecutive) {
			return clientRepository.findAllActiveClients(userId, loginType);
		}

		switch (serviceId) {

//		case SERVICE_TAXATION: {
//			// only GST clients; if no client has the GST flag, show all
//			List<ClientEntity> gstClients = clientRepository.findByStatusAndGstFlagOrderByNameAsc(ACTIVE, (short) 1);
//			return gstClients.isEmpty() ? clientRepository.findAllActiveClients(userId, loginType) : gstClients;
//		}
		
		case SERVICE_TAXATION: {
			// only clients with the accounts flag; if there are none, show all
			List<ClientEntity> accountClients =
					clientRepository.findByStatusAndAccountsFlagOrderByNameAsc(ACTIVE, (short) 1);
			return accountClients.isEmpty()
					? clientRepository.findAllActiveClients(userId, loginType)
					: accountClients;
		}

		case SERVICE_CRM:
			return isTl ? clientRepository.findByStatusAndCrmTlOrderByNameAsc(ACTIVE, userId)
					: clientRepository.findByStatusAndCrmExecutiveOrderByNameAsc(ACTIVE, userId);

		case SERVICE_ACCOUNTS:
			return isTl ? clientRepository.findByStatusAndAccTlOrderByNameAsc(ACTIVE, userId)
					: clientRepository.findByStatusAndAccExecutiveOrderByNameAsc(ACTIVE, userId);

		default: // Sales: no client column exists
			return clientRepository.findAllActiveClients(userId, loginType);
		}
	}

	@GetMapping("/getTaskFilterDataForIndex")
	public Map<String, Object> getTaskFilterDataForIndex(@RequestParam String isAdmin, @RequestParam Integer userId,
			@RequestParam String loginType, @RequestParam String isHod) {

		CompletableFuture<List<?>> clientsFuture = CompletableFuture
				.supplyAsync(() -> clientRepository.findAllActiveClientsForIndex(userId, loginType, isAdmin, isHod));
		CompletableFuture<List<?>> taskCategoriesFuture = CompletableFuture.supplyAsync(
				() -> taskCategoryRepository.findAllActiveTaskCategoriesForIndex(userId, loginType, isAdmin, isHod));
		CompletableFuture<List<UserActiveDTO>> assignedUsersFuture = CompletableFuture.supplyAsync(() -> {
			List<UserActiveDTO> users = new ArrayList<>(
					userLoginRepository.findActiveUsersForIndex(userId, loginType, isAdmin, isHod));
//			users.add(0, new UserActiveDTO(0, "Unassigned User"));
			if (userLoginRepository.countUnassignedTasksForIndex(userId, loginType, isAdmin) > 0) {
				users.add(0, new UserActiveDTO(0, "Unassigned User"));
			}
			return users;
		});
		CompletableFuture.allOf(clientsFuture, taskCategoriesFuture, assignedUsersFuture).join();
		Map<String, Object> response = new HashMap<>();
		response.put("clients", clientsFuture.join());
		response.put("taskCategories", taskCategoriesFuture.join());
		response.put("assignedUsers", assignedUsersFuture.join());
		return response;
	}

	@PostMapping(value = "/saveTask", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<?> saveTask(@RequestParam(required = false) Integer taskId, @RequestParam Integer userType,
			@RequestParam(required = false) Integer clientId, @RequestParam String startDate,
			@RequestParam Integer taskCategoryId, @RequestParam String description, @RequestParam Integer assignedTo,
			@RequestParam Short priority, @RequestParam String title, @RequestParam Integer addedBy,
			@RequestParam(required = false) Short status,
			@RequestParam(required = false, name = "fileName1") MultipartFile fileName1,
			@RequestParam(required = false, name = "fileName2") MultipartFile fileName2, @RequestParam String endDate,
			@RequestParam(value = "buddyId", required = false) Integer buddyId) {
		Map<String, Object> response = new HashMap<>();
		try {
			boolean isUpdate = taskId != null;
			DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
			LocalDateTime taskStartDate = LocalDateTime.parse(startDate, formatter);
			LocalDateTime taskEndDate = LocalDateTime.parse(endDate, formatter);
			TaskEntity savedTask = taskService.saveTask(taskId, userType, clientId, taskStartDate, taskCategoryId,
					description, assignedTo, priority, title, addedBy, status, fileName1, fileName2, taskEndDate,
					buddyId);
			response.put("success", true);
			response.put("message", isUpdate ? "Task updated successfully" : "Task created successfully");
			response.put("data", savedTask);
			return ResponseEntity.ok(response);
		} catch (Exception e) {
			e.printStackTrace();
			response.put("success", false);
			response.put("message", e.getMessage());
			response.put("data", null);
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
		}
	}

	@PostMapping(value = "/update_task_status", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<?> updateTaskStatus(@ModelAttribute UpdateTaskStatusDTO dto) {
		Map<String, Object> response = new HashMap<>();
		try {
			TaskEntity updatedTask = taskService.updateTaskStatus(dto);
			response.put("success", true);
			response.put("message", "Task status updated successfully");
			response.put("data", updatedTask);
			return ResponseEntity.ok(response);
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("message " + e.getMessage());
			response.put("success", false);
			response.put("message", e.getMessage());
			response.put("data", null);
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
		}
	}

	@GetMapping("/assignee_workload")
	public ResponseEntity<ResponseApi<List<Map<String, Object>>>> getAssigneeWorkload(@RequestParam Integer taskCatId,
			@RequestParam String startDate, @RequestParam String endDate,
			@RequestParam(required = false) Integer excludeUserId) {
		// Only validates the date range (holiday). Employee workload is not checked any more.
		List<Map<String, Object>> data = taskService.getAssigneeWorkload(taskCatId, startDate, endDate, excludeUserId);
		return ResponseEntity.ok(new ResponseApi<List<Map<String, Object>>>(true, "Date range is valid", data));
	}

	private Set<Short> getWeeklyOffDays(LocalDate start, LocalDate end) {

		Set<Short> weeklyOffDays = new HashSet<>();

		for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {

			Short dayOfWeek = (short) date.getDayOfWeek().getValue();

			Short dbDay = (short) ((dayOfWeek == 7) ? 1 : dayOfWeek + 1);

			weeklyOffDays.add(dbDay);
		}

		return weeklyOffDays;
	}

	//new changes
	private static final Set<Integer> TL_EXEC_DESIGNATIONS = new HashSet<>();
	static { TL_EXEC_DESIGNATIONS.addAll(TL_DESIGNATIONS); TL_EXEC_DESIGNATIONS.addAll(EXECUTIVE_DESIGNATIONS); }

	// TL -> own id, Executive -> reporting TL's id, anyone else -> 0
	// Director / TL -> own id, Executive -> reporting TL's id, anyone else -> 0
	private int resolveTeamTlId(Integer userId) {
		UserLoginEntity me = userLoginRepository.findById(userId).orElse(null);
		if (me == null || me.getDesignationId() == null) return 0;
		int d = me.getDesignationId();
		if (DIRECTOR_DESIGNATIONS.contains(d) || TL_DESIGNATIONS.contains(d)) return userId;
		if (EXECUTIVE_DESIGNATIONS.contains(d) && me.getReportingPersonId() != null) return me.getReportingPersonId();
		return 0;
	}
	
	   // POST /api/client/executive   body: { "clientId": 10, "serviceId": 3 }
    @PostMapping("/executive")
    public ResponseEntity<ExecutiveResponse> getExecutive(@RequestBody ExecutiveRequest request) {
        if (request.getClientId() == null || request.getServiceId() == null) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(
        		taskService.getExecutive(request.getClientId(), request.getServiceId()));
    }
}
