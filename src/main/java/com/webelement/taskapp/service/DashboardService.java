package com.webelement.taskapp.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.dto.ClientDashboardDTO;
import com.webelement.taskapp.dto.ClientSummaryDTO;
import com.webelement.taskapp.dto.DashboardMetricDTO;
import com.webelement.taskapp.dto.ElectionDueDTO;
import com.webelement.taskapp.dto.StatusCountsResponse;
import com.webelement.taskapp.dto.TaskDashboardItem;
import com.webelement.taskapp.dto.TaskDashboardResponse;
import com.webelement.taskapp.dto.TaskEditDTO;
import com.webelement.taskapp.dto.TaskGroupResponse;
import com.webelement.taskapp.entity.TaskEntity;
import com.webelement.taskapp.repo.ClientRepository;
import com.webelement.taskapp.repo.ReimbursementRepository;
import com.webelement.taskapp.repo.SettingRepository;
import com.webelement.taskapp.repo.SmtpRepo;
import com.webelement.taskapp.repo.TaskRepository;
import com.webelement.taskapp.repo.UserLoginRepository;

import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DashboardService {

	private static final short TODO = 1;
	private static final short DONE = 5;
	private static final short ST_ASSIGNED = 1;
	private static final short ST_ASSIGNEE_CLOSURE = 2;
	private static final short ST_REOPEN = 3;
	private static final short ST_ASSIGNEE_RECLOSURE = 4;
	private static final short ST_ASSIGNOR_CLOSURE = 5;
	private static final Set<Integer> DIRECTOR_IDS = Set.of(3, 4, 5);   // ADJUST to your real IDs
	private static final Set<Integer> TL_IDS       = Set.of(6, 8);      // CRM TL, Accounts TL
	private static final Set<Integer> EXECUTIVE_IDS = Set.of(7, 9);     // CRM Exec, Accounts Exec

	

	// inside the class
	
	
	private final TaskRepository taskRepository;
	private final ClientRepository clientRepository;
	private final UserLoginRepository reposatory;
//	public List<ClientDashboardDTO> findDashboardClients(Integer userId, String isAdmin, String loginType) {
//		List<Object[]> result = taskRepository.findDashboardClients(userId, isAdmin, loginType);
//		return result.stream().map(row -> new ClientDashboardDTO((Integer) row[0], (String) row[1]))
//				.collect(Collectors.toList());
//	}
	
	public List<ClientDashboardDTO> findDashboardClients(Integer userId, String isAdmin, String loginType) {
		Integer designationId = reposatory.findDesignationIdByUserId(userId);
		int loginLevel = resolveLoginLevel(designationId);
		List<Integer> teamIds = resolveTeamIds(userId, loginLevel);
		int hasTeamIds = teamIds.isEmpty() ? 0 : 1;
		if (teamIds.isEmpty()) teamIds = List.of(-1);

		return taskRepository.findDashboardTasks(userId, isAdmin, loginType, 0, "N",
					loginLevel, hasTeamIds, teamIds).stream()
				.filter(t -> t.getClient() != null)
				.collect(Collectors.toMap(TaskEntity::getClientId, t -> t.getClient().getName(),
						(a, b) -> a, java.util.LinkedHashMap::new))
				.entrySet().stream()
				.map(e -> new ClientDashboardDTO(e.getKey(), e.getValue()))
				.sorted(java.util.Comparator.comparing(ClientDashboardDTO::getClientName,
						String.CASE_INSENSITIVE_ORDER))
				.collect(Collectors.toList());
	}

	public TaskDashboardResponse getDashboard(Integer userId, String isAdmin, Integer selectedClientId, String isHod) {
		LocalDate today = LocalDate.now();
		LocalDateTime startOfWeek = today.with(DayOfWeek.MONDAY).atStartOfDay();
		LocalDateTime endOfWeek = today.with(DayOfWeek.SUNDAY).atTime(LocalTime.MAX);
		LocalDateTime startOfToday = today.atStartOfDay();
		LocalDateTime startOfTomorrow = today.plusDays(1).atStartOfDay();
		LocalDateTime now = LocalDateTime.now();
		
		Integer designationId = reposatory.findDesignationIdByUserId(userId);
		int loginLevel = resolveLoginLevel(designationId);
		List<Integer> teamIds = resolveTeamIds(userId, loginLevel);
		int hasTeamIds = teamIds.isEmpty() ? 0 : 1;
		if (teamIds.isEmpty()) {
			teamIds = List.of(-1); // IN () with an empty list breaks the query
		}

		List<TaskEntity> tasks = taskRepository.findDashboardTasks(userId, isAdmin, "other",
				selectedClientId, isHod, loginLevel, hasTeamIds, teamIds);
//		List<TaskEntity> tasks = taskRepository.findDashboardTasks(userId, isAdmin, "other", selectedClientId, isHod);
		
		
		
		if (tasks == null || tasks.isEmpty()) {
			return TaskDashboardResponse.builder()
					.myTasksToday(DashboardMetricDTO.builder().count(0).taskStatusIds(Collections.emptyList()).build())
					.dueThisWeek(DashboardMetricDTO.builder().count(0).taskStatusIds(Collections.emptyList()).build())
					.overdue(DashboardMetricDTO.builder().count(0).taskStatusIds(Collections.emptyList()).build())
					.todo(TaskGroupResponse.builder().count(0).tasks(Collections.emptyList()).build())
					.inProgress(TaskGroupResponse.builder().count(0).tasks(Collections.emptyList()).build())
					.done(TaskGroupResponse.builder().count(0).tasks(Collections.emptyList()).build())
					.statusCounts(new StatusCountsResponse()).build();
		}

		List<TaskEntity> tasksToday = tasks.stream().filter(task -> {
			LocalDateTime taskDate = task.getDate();
			return taskDate != null && !taskDate.isBefore(startOfToday) && taskDate.isBefore(startOfTomorrow);
		}).collect(Collectors.toList());
		List<TaskEntity> dueThisWeek = tasks.stream().filter(task -> {
			LocalDateTime taskStartDate = task.getDate();
			if (taskStartDate == null) {
				return false;
			}
			boolean notClosed = task.getTaskStatus() == null || task.getTaskStatus() != 5;
			return notClosed && !taskStartDate.isBefore(startOfWeek) && !taskStartDate.isAfter(endOfWeek);
		}).collect(Collectors.toList());

		List<TaskEntity> overdueTasks = tasks.stream().filter(task -> {
			LocalDateTime dueDateTime = getDueDateTime(task);
			return dueDateTime != null && dueDateTime.isBefore(now) && !isDone(task);
		}).collect(Collectors.toList());

		List<TaskEntity> todoTasks = tasks.stream()
				.filter(task -> task.getTaskStatus() == null
						|| task.getTaskStatus() == TODO
						|| (isUnassigned(task) && !isDone(task)))
				.collect(Collectors.toList());

		List<TaskEntity> inProgressTasks = tasks.stream()
				.filter(task -> !isUnassigned(task)
						&& task.getTaskStatus() != null
						&& Arrays.asList((short) 2, (short) 3, (short) 4).contains(task.getTaskStatus()))
				.collect(Collectors.toList());
		
		List<TaskEntity> doneTasks = tasks.stream()
				.filter(task -> task.getTaskStatus() != null && task.getTaskStatus() == DONE)
				.collect(Collectors.toList());
		DashboardMetricDTO myTasksTodayMetric = DashboardMetricDTO.builder().count(tasksToday.size())
				.taskStatusIds(getStatusIds(tasksToday)).build();
		DashboardMetricDTO dueThisWeekMetric = DashboardMetricDTO.builder().count(dueThisWeek.size())
				.taskStatusIds(getStatusIds(dueThisWeek)).build();
		DashboardMetricDTO overdueMetric = DashboardMetricDTO.builder().count(overdueTasks.size())
				.taskStatusIds(getStatusIds(overdueTasks)).build();
		return TaskDashboardResponse.builder().myTasksToday(myTasksTodayMetric).dueThisWeek(dueThisWeekMetric)
				.overdue(overdueMetric)
				.todo(TaskGroupResponse.builder().count(todoTasks.size()).tasks(toDashboardItems(todoTasks)).build())
				.inProgress(TaskGroupResponse.builder().count(inProgressTasks.size())
						.tasks(toDashboardItems(inProgressTasks)).build())
				.done(TaskGroupResponse.builder().count(doneTasks.size()).tasks(toDashboardItems(doneTasks)).build())
				.statusCounts(buildStatusCounts(tasks)).build();
	}

	private StatusCountsResponse buildStatusCounts(List<TaskEntity> tasks) {
		return StatusCountsResponse.builder().unassigned((int) countUnassigned(tasks))
				.assigned((int) countByStatus(tasks, ST_ASSIGNED))
				.assigneeClosure((int) countByStatus(tasks, ST_ASSIGNEE_CLOSURE))
				.reOpen((int) countByStatus(tasks, ST_REOPEN))
				.assigneeReClosure((int) countByStatus(tasks, ST_ASSIGNEE_RECLOSURE))
				.assignorClosure((int) countByStatus(tasks, ST_ASSIGNOR_CLOSURE)).build();
	}

	private long countByStatus(List<TaskEntity> tasks, short status) {
		return tasks.stream().filter(t -> t.getTaskStatus() != null && t.getTaskStatus() == status).count();
	}

//	private long countUnassigned(List<TaskEntity> tasks) {
//		return tasks.stream().filter(t -> t.getAssignedTo() == null || t.getAssignedTo() == 0).count();
//	}
	
	private long countUnassigned(List<TaskEntity> tasks) {
		return tasks.stream().filter(t -> isUnassigned(t) && !isDone(t)).count();
	}

	private LocalDateTime getDueDateTime(TaskEntity task) {
		if (task == null || task.getDate() == null || task.getTaskCategoryId() == null) {
			return null;
		}
		String dueTime = taskRepository.findDueTimeByTaskCategoryId(task.getTaskCategoryId());
		if (dueTime == null || dueTime.trim().isEmpty()) {
			return null;
		}
		try {
			long dueHours = Long.parseLong(dueTime.trim());
			return task.getDate().plusHours(dueHours);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private boolean isDone(TaskEntity task) {
		return task != null && task.getTaskStatus() != null && task.getTaskStatus() == DONE;
	}

	private List<TaskDashboardItem> toDashboardItems(List<TaskEntity> tasks) {
		return tasks.stream().map(this::toDashboardItem).collect(Collectors.toList());
	}

	private TaskDashboardItem toDashboardItem(TaskEntity task) {
		return TaskDashboardItem.builder().taskId(task.getTaskId()).clientId(task.getClientId())
				.clientName(task.getClient() != null ? task.getClient().getName() : null)
				.taskCategoryId(task.getTaskCategoryId())
				.taskCategoryName(task.getTaskCategory() != null ? task.getTaskCategory().getName() : null)
				.dueDateTime(task.getEndDate())
				.assignedUser(task.getAssignedUser() != null ? task.getAssignedUser().getFirstName() : null)
				.assignedByUser(task.getAssignedByUser() != null ? task.getAssignedByUser().getFirstName() : null)
				.title(task.getTitle()).taskStatus(task.getTaskStatus()).date(task.getDate())
				.priority(String.valueOf(task.getPriority())).assignedTo(task.getAssignedTo())
				.addedBy(task.getAddedBy()).build();
	}

	public Page<TaskEditDTO> getTasksByStatus(int page, int size, Integer clientId, Integer userId, String permission) {
		Pageable pageable = PageRequest.of(page, size);
		Page<TaskEditDTO> taskList = taskRepository.findTasksByStatus(pageable, clientId, userId);
		return taskList;
	}

	public Double getTotalOutstanding(Integer clientId, Integer userId) {
		return clientRepository.getTotalOutstanding(clientId, userId);
	}

	// NEW
	public int countOfActiveTask(Integer clientId, Integer userId) {
		return taskRepository.countOfActiveTask(clientId, userId);
	}

	public int countOfCompletedTask(Integer clientId, Integer userId) {
		return taskRepository.countOfCompletedTask(clientId, userId);
	}

	public int countOfPendingTask(Integer clientId, Integer userId) {
		return taskRepository.countOfPendingTask(clientId, userId);
	}

	public int countOfAssignedTask(Integer clientId, Integer userId) {
		return taskRepository.countOfAssignedTask(clientId, userId);
	}

	public int countOfAssigneeClosureTask(Integer clientId, Integer userId) {
		return taskRepository.countOfAssigneeClosureTask(clientId, userId);
	}

	public int countOfReOpenTask(Integer clientId, Integer userId) {
		return taskRepository.countOfReOpenTask(clientId, userId);
	}

	public int countOfAssigneeReClosureTask(Integer clientId, Integer userId) {
		return taskRepository.countOfAssigneeReClosureTask(clientId, userId);
	}

	public int countOfUnAssigneeTask(Integer clientId, Integer userId) {
		return taskRepository.countOfUnassignedTask(clientId, userId);
	}

	private List<Short> getStatusIds(List<TaskEntity> tasks) {
		return tasks.stream().map(TaskEntity::getTaskStatus).filter(Objects::nonNull).distinct().sorted()
				.collect(Collectors.toList());
	}
	
	private boolean isUnassigned(TaskEntity task) {
		return task.getAssignedTo() == null || task.getAssignedTo() == 0;
	}
	
	public ClientSummaryDTO getClientSummary() {
		// Run on 04-Dec-2026 this gives 01-Jan-2027 to 31-Jan-2027
		YearMonth nextMonth = YearMonth.now(ZoneId.of("Asia/Kolkata")).plusMonths(1);

		List<ElectionDueDTO> elections = clientRepository
				.findElectionsDue(nextMonth.atDay(1), nextMonth.atEndOfMonth());

		return new ClientSummaryDTO(
				clientRepository.countActiveClients(),
				clientRepository.sumActiveMembers(),
				clientRepository.sumActiveOutstanding(),
				nextMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
				elections,
				clientRepository.findActiveOutstanding());
	}
	
//	private long countUnassigned(List<TaskEntity> tasks) {
//		return tasks.stream().filter(t -> isUnassigned(t) && !isDone(t)).count();
//	}
	
	//new changes

	/** 2 = Director, 3 = TL, 4 = Executive, 1 = System Admin / CGM / others */
	private int resolveLoginLevel(Integer designationId) {
		if (designationId == null) return 1;
		if (DIRECTOR_IDS.contains(designationId)) return 2;
		if (TL_IDS.contains(designationId)) return 3;
		if (EXECUTIVE_IDS.contains(designationId)) return 4;
		return 1;
	}

	/** Self + direct reportees (+ their reportees for a Director). Empty for executives. */
	private List<Integer> resolveTeamIds(Integer userId, int loginLevel) {
		Set<Integer> ids = new LinkedHashSet<>();
		if (loginLevel == 3 || loginLevel == 2) {
			ids.add(userId);
			List<Integer> level1 = reposatory.findUserIdsByReportingIds(List.of(userId));
			ids.addAll(level1);
			if (loginLevel == 2 && !level1.isEmpty()) {
				ids.addAll(reposatory.findUserIdsByReportingIds(level1));
			}
		}
		return new ArrayList<>(ids);
	}
}