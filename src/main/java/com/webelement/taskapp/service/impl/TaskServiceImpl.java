package com.webelement.taskapp.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;
import javax.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.webelement.taskapp.Exceptions.ApiException;
import com.webelement.taskapp.Exceptions.DuplicateTaskTitleException;
import com.webelement.taskapp.Exceptions.FileValidationException;
import com.webelement.taskapp.Exceptions.InvalidRequestException;
import com.webelement.taskapp.Exceptions.WorkloadFetchException;
import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.common.ExecutiveResponse;
import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.controller.TaskMailService;
import com.webelement.taskapp.dto.ApiResponse;
import com.webelement.taskapp.dto.ClientAssignmentCheckDTO;
import com.webelement.taskapp.dto.DepartmentFilterProjection;
import com.webelement.taskapp.dto.TaskDetailsDTO;
import com.webelement.taskapp.dto.TaskEditDTO;
import com.webelement.taskapp.dto.TaskRatingSummaryProjection;
import com.webelement.taskapp.dto.TaskReassigneDTO;
import com.webelement.taskapp.dto.UpdateTaskStatusDTO;
import com.webelement.taskapp.entity.ClientEntity;
import com.webelement.taskapp.entity.ReassignEntity;
import com.webelement.taskapp.entity.ReopenEntity;
import com.webelement.taskapp.entity.TaskEntity;
import com.webelement.taskapp.entity.TransactionEntity;
import com.webelement.taskapp.entity.UserLoginEntity;
import com.webelement.taskapp.repo.ClientRepository;
import com.webelement.taskapp.repo.HolidayRepo;
import com.webelement.taskapp.repo.ReopenRepository;
import com.webelement.taskapp.repo.TaskReassignRepo;
import com.webelement.taskapp.repo.TaskRepository;
import com.webelement.taskapp.repo.UserLoginRepository;
import com.webelement.taskapp.service.TaskService;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

	static final Logger logger = LoggerFactory.getLogger(TaskServiceImpl.class);
	private final TaskRepository taskRepository;
	private final CommonFunction commonFunction;
	private final HttpServletRequest httpRequest;
	private final TaskMailService taskMailService;
	private final ClientRepository clientRepository;
	private final HolidayRepo holidayRepository;
	private final UserLoginRepository userLoginRepository;
	private final TaskReassignRepo taskReassigned;
	private final Executor mailExecutor;
	private final ReopenRepository reopenRepository;
	private final UserLoginRepository userRepository;

	@Value("${task.upload-dir}")
	private String uploadDir;

	@Override
	public ResponseEntity<ApiResponse<?>> updateTaskBuddy(Integer taskId, Integer buddyId, Integer userId,
			String remark, LocalDateTime date, LocalDateTime endDate) {

		Optional<TaskEntity> optionalTask = taskRepository.findById(taskId);
		if (optionalTask.isEmpty()) {
			throw ApiException.notFound("Task not found");
		}
		if (buddyId == null || buddyId == 0) {
			throw ApiException.badRequest("Buddy is required");
		}
		if (date == null) {
			throw ApiException.badRequest("Start Date & Time is required");
		}
		if (endDate == null) {
			throw ApiException.badRequest("End Date & Time is required");
		}
		if (endDate.isBefore(date)) {
			throw ApiException.badRequest("End Date & Time cannot be before Start Date & Time");
		}

		TaskEntity task = optionalTask.get();

		if (task.getAssignedTo() == null || task.getAssignedTo() == 0) {
			throw ApiException.badRequest("Assign a user to the task before adding a buddy");
		}
		if (buddyId.equals(task.getAssignedTo())) {
			throw ApiException.badRequest("Buddy cannot be the same as the assigned user");
		}

		Integer oldBuddyId = task.getBuddyId();

		boolean isChange = oldBuddyId != null && oldBuddyId != 0;

		if (isChange && buddyId.equals(oldBuddyId)) {
			throw ApiException.badRequest("Selected user is already the buddy of this task");
		}

		if (isChange && (remark == null || remark.trim().isEmpty())) {
			throw ApiException.badRequest("Remarks are required");
		}

		// Get old buddy name before updating
		String oldBuddyName = null;

		if (isChange) {
			oldBuddyName = userLoginRepository.findById(oldBuddyId).map(UserLoginEntity::getFirstName)
					.orElse("Unknown");
		}

		// Update buddy
		task.setBuddyId(buddyId);
		task.setModificationDate(LocalDateTime.now());

		TaskEntity savedTask = taskRepository.save(task);

		// Get new buddy name
		String newBuddyName = userLoginRepository.findById(buddyId).map(UserLoginEntity::getFirstName)
				.orElse("Unknown");

		String action;

		if (isChange) {
			action = "Task buddy changed from " + oldBuddyName + " to " + newBuddyName
					+ (remark != null && !remark.trim().isEmpty() ? ". Remarks: " + remark.trim() : "");
		} else {
			action = "Task buddy added: " + newBuddyName
					+ (remark != null && !remark.trim().isEmpty() ? ". Remarks: " + remark.trim() : "");
		}

		commonFunction.createHistoryAccess(userId, commonFunction.resolveClientIp(httpRequest),
				commonFunction.getLocalIp(), action, 10, savedTask.getTaskId(), -1);

		try {
			taskMailService.sendTaskBuddyAssignedMail(savedTask, remark);// For mail
		} catch (Exception e) {
			logger.error("Buddy mail failed for task {}: {}", taskId, e.getMessage(), e);
		}

		return ResponseEntity.ok(
				new ApiResponse<>(true, isChange ? "Buddy changed successfully" : "Buddy added successfully", null));
	}

//	public Page<TaskRatingSummaryProjection> getTaskRatingSummary(LocalDate fromDate, LocalDate toDate, String username,
//			List<Integer> departmentIds, int page, int size) {
//		LocalDateTime fromDateTime = fromDate != null ? fromDate.atStartOfDay() : null;
//		LocalDateTime toDateTime = toDate != null ? toDate.plusDays(1).atStartOfDay() : null;
//		String usernameFilter = (username == null || username.trim().isEmpty()) ? null : username.trim();
//		String departmentIdsFilter = null;
//		if (departmentIds != null && !departmentIds.isEmpty()) {
//			departmentIdsFilter = departmentIds.stream().filter(id -> id != null && id > 0).distinct()
//					.map(String::valueOf).collect(java.util.stream.Collectors.joining(","));
//			if (departmentIdsFilter.isEmpty()) {
//				departmentIdsFilter = null;
//			}
//		}
//		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "name"));
//		return taskRepository.findTaskRatingSummary(fromDateTime, toDateTime, usernameFilter, departmentIdsFilter,
//				pageable);
//	}
	
	public Page<TaskRatingSummaryProjection> getTaskRatingSummary(LocalDate fromDate, LocalDate toDate, String username,
			List<Integer> departmentIds, int page, int size, Integer userId, Integer loginLevel) {

		LocalDateTime fromDateTime = fromDate != null ? fromDate.atStartOfDay() : null;
		LocalDateTime toDateTime = toDate != null ? toDate.plusDays(1).atStartOfDay() : null;
		String usernameFilter = (username == null || username.trim().isEmpty()) ? null : username.trim();
		String departmentIdsFilter = null;
		if (departmentIds != null && !departmentIds.isEmpty()) {
			departmentIdsFilter = departmentIds.stream().filter(id -> id != null && id > 0).distinct()
					.map(String::valueOf).collect(java.util.stream.Collectors.joining(","));
			if (departmentIdsFilter.isEmpty()) {
				departmentIdsFilter = null;
			}
		}

		int level = (loginLevel == null) ? 1 : loginLevel;
		List<Integer> teamIds = resolveTeamIds(userId, level);
		int hasTeamIds = teamIds.isEmpty() ? 0 : 1;
		if (teamIds.isEmpty()) {
			teamIds = Collections.singletonList(-1);   // IN () with an empty list breaks the query
		}

		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "name"));
		return taskRepository.findTaskRatingSummary(fromDateTime, toDateTime, usernameFilter, departmentIdsFilter,
				userId, level, hasTeamIds, teamIds, pageable);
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

	public List<DepartmentFilterProjection> getRatingReportDepartments(String username) {

		return taskRepository.findRatingReportDepartments(username);
	}

	public ClientAssignmentCheckDTO checkClientAssigned(Integer managerId) {
		boolean hasActiveClient = clientRepository.existsByManagerIdAndStatus(managerId, ACTIVE_STATUS);
		if (!hasActiveClient) {
			return new ClientAssignmentCheckDTO(false,
					"No client is currently assigned. Please assign a client to proceed.");
		}
		return new ClientAssignmentCheckDTO(true, "");
	}

	@Override
	public ResponseEntity<ApiResponse<?>> updateTaskAssignedUser(Integer taskId, Integer assignedTo, Integer userId,
			String remark, LocalDateTime date, LocalDateTime endDate, Integer buddyId) {
		Optional<TaskEntity> optionalTask = taskRepository.findById(taskId);
		if (optionalTask.isEmpty()) {
			throw ApiException.notFound("Task not found");
		}
		if (date == null) {
			throw ApiException.badRequest("Start Date & Time is required");

		}
		if (endDate == null) {
			throw ApiException.badRequest("End Date & Time is required");

		}
		if (endDate.isBefore(date)) {
			throw ApiException.badRequest("End Date & Time cannot be before Start Date & Time");
		}
		// ADD
		if (buddyId != null && buddyId.equals(assignedTo)) {
			throw ApiException.badRequest("Buddy cannot be the same as the assigned user");
		}
		TaskEntity task = optionalTask.get();
		Integer oldAssigneeId = task.getAssignedTo();
		boolean isNewAssignment = (oldAssigneeId == null || oldAssigneeId == 0);
		task.setAssignedTo(assignedTo);
		task.setBuddyId(buddyId);
		if (task.getAddedBy() == null || task.getAddedBy() == 0) {
			task.setAddedBy(userId);
		}
		task.setTaskStatus((short) 1);
		task.setDate(date);
		task.setEndDate(endDate);
		task.setModificationDate(LocalDateTime.now());
		task.setCloseRemarks(remark);
		TaskEntity savedTask = taskRepository.save(task);

		saveTaskReassignment(taskId, oldAssigneeId, assignedTo, userId);

		String assignedUserName = "Unknown";

		if (savedTask.getAssignedTo() != null) {
			assignedUserName = userLoginRepository.findById(savedTask.getAssignedTo())
					.map(UserLoginEntity::getFirstName).orElse("Unknown");
		}

		String action;
		if (isNewAssignment) {
			// new assignee: no old user name at all
			action = "Task assigned to " + assignedUserName;
		} else {
			String oldAssignedUserName = userLoginRepository.findById(oldAssigneeId).map(UserLoginEntity::getFirstName)
					.orElse("Unknown");
			action = "Task reassigned from " + oldAssignedUserName + " to " + assignedUserName;
		}

		if (remark != null && !remark.trim().isEmpty()) {
			action += ". Remarks: " + remark.trim();
		}

		commonFunction.createHistoryAccess(userId, commonFunction.resolveClientIp(httpRequest),
				commonFunction.getLocalIp(), action, 10, savedTask.getTaskId(), -1);

		try {

			if (assignedTo != null && assignedTo != 0) {
				if (isNewAssignment) {
					taskMailService.sendTaskAssignedMail(savedTask);//For Mail
				} else if (!oldAssigneeId.equals(assignedTo)) {
					// real reassignment (old assignee existed and is different)
					taskMailService.sendTaskReassignMail(savedTask, oldAssigneeId);//For Mail
				}
			}
		} catch (Exception e) {
			logger.error("Failed to send task mail for task {}", savedTask.getTaskId(), e);
		}
		return ResponseEntity.ok(new ApiResponse<>(true, "User assigned successfully", null));
	}

	
	// ===================== 3. SERVICE IMPL =====================
	@Override
	public Page<TaskDetailsDTO> findTaskDetails(int page, int size, int statusIndex, String search, Integer clientId,
			Integer taskCategoryId, Integer assignedTo, Integer priority, String fromDate, String toDate,
			String isAdmin, Integer userId, LinkedHashSet<Short> taskStatusIds, String loginType,
			String dashboardFilter, String isHod, boolean ignoreTaskStatusFilter, Integer taskId,
			Integer assignedToMe, Integer assignedByMe, List<Integer> assignedToIds,
			List<Integer> teamIds, Integer loginLevel) {

		LinkedHashSet<Integer> statusIdsParam = taskStatusIds.stream().map(Short::intValue)
				.collect(Collectors.toCollection(LinkedHashSet::new));

		// IN () must not be empty, so send a flag plus a dummy id
		int hasAssignedToIds = (assignedToIds == null || assignedToIds.isEmpty()) ? 0 : 1;
		List<Integer> assigneeParam = hasAssignedToIds == 1 ? assignedToIds : List.of(-1);

		int hasTeamIds = (teamIds == null || teamIds.isEmpty()) ? 0 : 1;
		List<Integer> teamParam = hasTeamIds == 1 ? teamIds : List.of(-1);

		LocalDate today = LocalDate.now();
		LocalDateTime currentTime = LocalDateTime.now();
		LocalDateTime startOfToday = today.atStartOfDay();
		LocalDateTime startOfTomorrow = today.plusDays(1).atStartOfDay();
		LocalDateTime startOfWeek = today.with(DayOfWeek.MONDAY).atStartOfDay();
		LocalDateTime endOfWeek = today.with(DayOfWeek.SUNDAY).atTime(LocalTime.MAX);
		
		isHod="Y";

		return taskRepository.findTaskDetails(PageRequest.of(page, size), statusIndex, search, clientId, taskCategoryId,
				assignedTo, priority, fromDate, toDate, isAdmin, userId, statusIdsParam, loginType, dashboardFilter,
				startOfToday, startOfTomorrow, startOfWeek, endOfWeek, currentTime, isHod, taskId, assignedToMe,
				assignedByMe, hasAssignedToIds, assigneeParam, hasTeamIds, teamParam,loginLevel);
	}

	

	@Transactional
	@Override
	public TaskEntity saveTask(Integer taskId, Integer userType, Integer clientId, LocalDateTime date,
			Integer taskCategoryId, String description, Integer assignedTo, Short priority, String title,
			Integer addedBy, Short status, MultipartFile pdfFile, MultipartFile zipFile, LocalDateTime endDate,
			Integer buddyId) throws Exception {
		boolean isUpdate = taskId != null;

		if (buddyId != null && buddyId.equals(assignedTo)) {
			throw new IllegalArgumentException("Buddy cannot be the same as the assigned user.");
		}

//		if (title != null && clientId != null) {
//			String trimmedTitle = title.trim();
//			boolean isDuplicate = isUpdate
//					? taskRepository.existsByTitleIgnoreCaseAndClientIdAndTaskIdNot(trimmedTitle, clientId, taskId)
//					: taskRepository.existsByTitleIgnoreCaseAndClientId(trimmedTitle, clientId);
//			if (isDuplicate) {
//				throw new DuplicateTaskTitleException(
//						"A task with the title '" + trimmedTitle + "' already exists for this client");
//			}
//		}

		TaskEntity task;
		if (isUpdate) {
			task = taskRepository.findById(taskId)
					.orElseThrow(() -> new RuntimeException("Task not found with id: " + taskId));
		} else {
			task = new TaskEntity();
			task.setRegistrationDate(LocalDateTime.now());
			task.setStatus((short) 1);
			task.setAddedBy(addedBy);
			task.setTaskStatus((short) 1);
		}
		task.setTitle(title);
		task.setClientId(clientId);
		task.setDate(date);
		task.setTaskCategoryId(taskCategoryId);
		task.setDescription(description);
		task.setAssignedTo(assignedTo);
		task.setBuddyId(buddyId); // ADD
		task.setPriority(priority);
		task.setEndDate(endDate);
		task.setUserType(userType);
		if (isUpdate) {
			if (status != null) {
				task.setStatus(status);
			}
			task.setModificationDate(LocalDateTime.now());
		}

		if (pdfFile != null && !pdfFile.isEmpty()) {
			commonFunction.validateFile(pdfFile, ALLOWED_EXTENSIONS_DOC_ONLY);
			String fileName = commonFunction.saveFile(pdfFile, getExtension(pdfFile));
			task.setFileName1(fileName);
		}
		if (zipFile != null && !zipFile.isEmpty()) {
			commonFunction.validateFile(zipFile, ALLOWED_EXTENSIONS_DOC_OR_ZIP);
			String fileName = commonFunction.saveFile(zipFile, getExtension(zipFile));
			task.setFileName2(fileName);
		}
		TaskEntity savedTask = taskRepository.save(task);
		String action;
		if (isUpdate) {
			action = "Task Updated";
		} else {
			String assignedUserName = "Unknown";
			if (savedTask.getAssignedTo() != null) {
				assignedUserName = userLoginRepository.findById(savedTask.getAssignedTo())
						.map(UserLoginEntity::getFirstName).orElse("Unknown");
			}
			action = "Task Added and Assigned to " + assignedUserName;
		}

		commonFunction.createHistoryAccess(addedBy, commonFunction.resolveClientIp(httpRequest),
				commonFunction.getLocalIp(), action, 10, savedTask.getTaskId(), -1);
		taskMailService.sendTaskAssignedMail(savedTask);//FOr mail

		return savedTask;
	}

	public TaskEditDTO getTaskById(Integer taskId) {
		List<TransactionEntity> history = commonFunction.getTransactionLogs(10, taskId);
		
		TaskEditDTO taskDto = taskRepository.findTaskById(taskId)
				.orElseThrow(() -> new RuntimeException("Task not found with ID: " + taskId));

		taskDto.setTransactionHistory(history);
		return taskDto;
	}

	public ResponseEntity<ResponseApi<String>> deleteTask(int taskId, int createdBy) {
		Optional<TaskEntity> existingTask = taskRepository.findById(taskId);
		if (!existingTask.isPresent()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ResponseApi<>(false, "Task not found", null));
		}
		int updatedRows = taskRepository.deleteTask((short) 3, taskId);
		if (updatedRows > 0) {
			commonFunction.createHistoryAccess(createdBy, commonFunction.resolveClientIp(httpRequest),
					commonFunction.getLocalIp(), "Task Deleted", 1, taskId, -1);
			return ResponseEntity.ok(new ResponseApi<>(true, "Task deleted successfully", null));
		} else {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(new ResponseApi<>(false, "Failed to delete task", null));
		}
	}

	@Transactional
	@Override
	public TaskEntity updateTaskStatus(UpdateTaskStatusDTO dto) throws Exception {
		TaskEntity task = taskRepository.findByIdForUpdate(dto.getTaskId())
				.orElseThrow(() -> new RuntimeException("Task not found"));
		Short currentStatus = task.getTaskStatus();
		Short nextStatus;
		boolean isReopen = false;
		boolean isAssignorClosure = false;
		if (currentStatus == 2 || currentStatus == 4) {
			Short selectedStatus = Short.valueOf(dto.getSelectedTaskStatusId());
			if (selectedStatus == 3) {
				isReopen = true;
				Integer reopenCount = task.getReopenCount() == null ? 1 : task.getReopenCount();
				if (reopenCount >= 3) {
					throw new RuntimeException("Task can only be reopened 3 times.");
				}
				task.setReopenCount(reopenCount + 1);
			}

			if (selectedStatus == 5) {
				isAssignorClosure = true;
				validateRating(dto.getRating());
			}

			nextStatus = TaskConstants.REOPEN_FLOW.get(selectedStatus);
			if (nextStatus == null) {
				throw new RuntimeException("Please select a valid task status.");
			}
		} else {
			nextStatus = TaskConstants.STATUS_FLOW.get(currentStatus);
			if (nextStatus == null) {
				if (currentStatus == 5) {
					throw new RuntimeException("This task is already closed and cannot be updated.");
				}
				throw new RuntimeException("Invalid task status: " + currentStatus);
			}
		}

		// ... after task.setCloseRemarks(...), task.setModificationDate(...)
		if (isAssignorClosure) {
			task.setRating(dto.getRating());
			task.setCloseDateTime(LocalDateTime.now());
		}

		String oldStatus = TaskConstants.STATUS_LABELS.getOrDefault(currentStatus, "Unknown");
		String newStatus = TaskConstants.STATUS_LABELS.getOrDefault(nextStatus, "Unknown");
		String statusPrefix = newStatus.trim().replaceAll("\\s+", "_").replaceAll("[^a-zA-Z0-9_]", "").toUpperCase();
		String remark = dto.getDescription() == null ? "" : dto.getDescription().trim();

		String actionMessage = buildActionMessage(dto, currentStatus, nextStatus, newStatus, isReopen);
		if (!remark.isEmpty()) {
			actionMessage += " Remarks: " + remark;
		}
		
		if (isAssignorClosure && dto.getRating() != null) {
		    actionMessage += ", Rating: " + formatRating(dto.getRating()) + "/5.";
		}
		task.setTaskStatus(nextStatus);
		task.setCloseRemarks(remark);
		task.setModificationDate(LocalDateTime.now());
		if (dto.getFileName3() != null && !dto.getFileName3().isEmpty()) {
			commonFunction.validateFile(dto.getFileName3(), ALLOWED_EXTENSIONS_DOC_ONLY);
			String fileName = commonFunction.saveFileNew(dto.getFileName3(), getExtension(dto.getFileName3()),
					statusPrefix);
			task.setFileName3(fileName);
		}
		if (dto.getFileName4() != null && !dto.getFileName4().isEmpty()) {
			commonFunction.validateFile(dto.getFileName4(), ALLOWED_EXTENSIONS_DOC_OR_ZIP);
			String fileName = commonFunction.saveFileNew(dto.getFileName4(), getExtension(dto.getFileName4()),
					statusPrefix);
			task.setFileName4(fileName);
		}
		TaskEntity savedTask = taskRepository.save(task);
		if (isReopen) {
		    LocalDateTime reopenDateTime = LocalDateTime.now();
		    ReopenEntity reopen = new ReopenEntity();
		    reopen.setTaskId(savedTask.getTaskId());
		    reopen.setAssignedToId(savedTask.getAssignedTo());
		    reopen.setReopenById(dto.getUserId());
		    reopen.setReopenDate(reopenDateTime);
		    reopen.setDescription(dto.getDescription());
		    reopen.setRegDate(reopenDateTime);
		    reopenRepository.save(reopen);
		}
		commonFunction.createHistoryAccess(dto.getUserId(), commonFunction.resolveClientIp(httpRequest),
				commonFunction.getLocalIp(), actionMessage, 10, savedTask.getTaskId(), -1);
		logger.debug("Sending mail over here {}", savedTask.toString());
		taskMailService.sendTaskStatusMail(savedTask, oldStatus, newStatus);//FOr Mail
		return savedTask;
	}

	private void validateRating(Double rating) {
		if (rating == null) {
			throw new RuntimeException("Please give a rating before closing the task.");
		}
		if (rating < 0.5 || rating > 5.0) {
			throw new RuntimeException("Rating must be between 0.5 and 5.");
		}
		double twice = rating * 2;
		if (Math.abs(twice - Math.rint(twice)) > 1e-9) {
			throw new RuntimeException("Rating must be in steps of 0.5 (e.g. 3.5).");
		}
	}

	private String getExtension(MultipartFile file) {
		String originalFilename = file.getOriginalFilename();
		if (originalFilename == null || !originalFilename.contains(".")) {
			return "";
		}
		return originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase();
	}

	private String buildActionMessage(UpdateTaskStatusDTO dto, Short currentStatus, Short nextStatus, String newStatus,
			boolean isReopen) {
		Integer userId = dto.getUserId();
		boolean isSystemActor = (userId == null || userId == -1);
		if (isSystemActor) {
			return "Task added by the system.";
		}
		String actorName = resolveUserName(userId);
		if (isReopen) {
			return "Task reopened by " + actorName + ".";
		}
		// Closed scenario
		if (nextStatus == 5) {
			return "Task closed by " + actorName + ".";
		}
		// Added and assigned scenario
		if ("Assigned".equalsIgnoreCase(newStatus)) {
			return "Task added and assigned to " + actorName + ".";
		}

		// Fallback: generic status change — now includes actor name
		String oldStatus = TaskConstants.STATUS_LABELS.getOrDefault(currentStatus, "Unknown");
		return "Task status updated from " + oldStatus + " to " + newStatus + " by " + actorName + ".";
	}

	private String resolveUserName(Integer userId) {
		if (userId == null) {
			return "Unknown";
		}
		return userLoginRepository.findById(userId).map(UserLoginEntity::getFirstName).orElse("Unknown");
	}

	@Override
	public boolean canDisableChangeManager(TaskEntity task, Integer userId) {
		// Status 5 => closed, locked for everyone, no exceptions
		if (task.getTaskStatus() == 5) {
			return true;
		}

		boolean selfAssigned = task.getAddedBy() != null && task.getAddedBy().equals(task.getAssignedTo());

		if (selfAssigned) {
			// Any other status => self-assigned user can always change manager
			return false;
		}

		boolean addedByMatch = task.getAddedBy() != null && task.getAddedBy().equals(userId)
				&& (task.getTaskStatus() == 1 || task.getTaskStatus() == 3);

		boolean assignedToMatch = task.getAssignedTo() != null && task.getAssignedTo().equals(userId)
				&& (task.getTaskStatus() == 2 || task.getTaskStatus() == 4);

		return addedByMatch || assignedToMatch;
	}

	@Override
	public List<Map<String, Object>> getAssigneeWorkload(Integer categoryId, String startDateTime, String endDateTime,
			Integer excludeUserId) {
		if (categoryId == null || categoryId <= 0) {
			throw new InvalidRequestException("Invalid category id");
		}

		LocalDateTime start = parseStartDateTime(startDateTime);
		LocalDateTime end = parseStartDateTime(endDateTime);

		// Only the holiday is validated. Employee workload is not checked any more,
		// and weekly off is applied in the Assigned To list query.
		long holidayCount = holidayRepository.countHolidayOverlap(start.toLocalDate(), end.toLocalDate());
		if (holidayCount > 0) {
			throw new InvalidRequestException("Selected date range falls on a holiday.");
		}

		return new ArrayList<Map<String, Object>>();
	}

	private LocalDateTime parseStartDateTime(String value) {
		if (value == null || value.trim().isEmpty()) {
			return LocalDateTime.now();
		}

		String v = value.trim();

		try {
			return v.length() == 10 ? LocalDate.parse(v).atStartOfDay() : LocalDateTime.parse(v, DATE_TIME_FMT);
		} catch (DateTimeParseException e) {
			throw new InvalidRequestException("Invalid start date. Use yyyy-MM-dd HH:mm:ss");
		}
	}

	private int toWeeklyOffDay(LocalDate date) {
		return (date.getDayOfWeek().getValue() % 7) + 1;
	}

	public ReassignEntity objectMapper(TaskReassigneDTO dto) {
		if (dto == null) {
			return null;
		}

		// System.err.print(dto.toString() + "reqst dto ");

		return ReassignEntity.builder().taskId(dto.getTaskId()).currentUserId(dto.getPreviousAssigneeId())
				.newUserId(dto.getNewAssigneeId()).status(dto.getStatus()).registrationDate(LocalDateTime.now())
				.modificationDate(LocalDateTime.now()).assignedById(dto.getAssignedById()).build();
	}

	private void saveTaskReassignment(Integer taskId, Integer oldAssigneeId, Integer assignedTo, Integer assignedById) {

		// System.err.println("{ }" + taskId +" " + oldAssigneeId + " " + assignedTo);

		TaskReassigneDTO dto = new TaskReassigneDTO();
		dto.setNewAssigneeId(assignedTo);
		dto.setPreviousAssigneeId(oldAssigneeId);
		dto.setTaskId(taskId);
		dto.setStatus((short) 1);
		dto.setAssignedById(assignedById);

		ReassignEntity entity = objectMapper(dto);
		taskReassigned.save(entity);
	}
	
	private String formatRating(Number rating) {
	    double value = rating.doubleValue();
	    if (value == Math.rint(value)) {
	        return String.valueOf((long) value);   // 5.0 -> "5"
	    }
	    return String.valueOf(value);              // 4.5 -> "4.5"
	}

	
	private void addClientContactEmailsByCategory(TaskEntity task, ClientEntity client, Set<String> ccSet) {

	    if (task == null || client == null || task.getTaskCategoryId() == null) {
	        return;
	    }

	    String configuredCategories = client.getServiceWithTaskCategoryId();
	    String emailSentTo = client.getEmailSentTo();

	    if (configuredCategories == null || configuredCategories.trim().isEmpty()
	            || emailSentTo == null || emailSentTo.trim().isEmpty()) {
	        return;
	    }

	    String selectedCategoryId = String.valueOf(task.getTaskCategoryId());

	    boolean categoryMatched = Arrays.stream(configuredCategories.split(","))
	            .map(String::trim)
	            .anyMatch(selectedCategoryId::equals);

	    if (!categoryMatched) {
	        return;
	    }

	    Set<String> selectedContacts = Arrays.stream(emailSentTo.split(","))
	            .map(String::trim)
	            .collect(Collectors.toSet());

	    if (selectedContacts.contains("1")) commonFunction.addEmail(ccSet, client.getContactEmail1());
	    if (selectedContacts.contains("2")) commonFunction.addEmail(ccSet, client.getContactEmail2());
	    if (selectedContacts.contains("3")) commonFunction.addEmail(ccSet, client.getContactEmail3());
	}
	
	  public static final int SERVICE_ACCOUNTS = 2;
	  public static final int SERVICE_CRM = 3;
	@Override
    public ExecutiveResponse getExecutive(Integer clientId, Integer serviceId) {
        Integer executiveId = null;

        if (clientId != null && serviceId != null) {
            switch (serviceId) {
                case SERVICE_CRM:
                    executiveId = clientRepository.findCrmExecutiveByClientId(clientId);
                    break;
                case SERVICE_ACCOUNTS:
                    executiveId = clientRepository.findAccExecutiveByClientId(clientId);
                    break;
                default:
                    break; // other services have no executive
            }
        }
     // ... after executiveId is resolved:
        String executiveName = null;
        if (executiveId != null) {
            executiveName = userRepository.findById(executiveId)
                    .map(UserLoginEntity::getFirstName)
                    .orElse(null);
        }
        return new ExecutiveResponse(clientId, serviceId, executiveId, executiveName);
    }
}
