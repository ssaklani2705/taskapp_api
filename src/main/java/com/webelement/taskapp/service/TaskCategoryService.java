package com.webelement.taskapp.service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.dto.ApiResponse;
import com.webelement.taskapp.dto.TaskCategoryDTO;
import com.webelement.taskapp.entity.TaskCategoryEntity;
import com.webelement.taskapp.entity.TransactionEntity;
import com.webelement.taskapp.entity.UserLoginEntity;
import com.webelement.taskapp.repo.ReimbursementRepository;
import com.webelement.taskapp.repo.SettingRepository;
import com.webelement.taskapp.repo.SmtpRepo;
import com.webelement.taskapp.repo.TaskCategoryRepository;
import com.webelement.taskapp.repo.UserLoginRepository;

import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TaskCategoryService {

	private final TaskCategoryRepository taskCategoryRepository;
	private final CommonFunction commonFunction;
	private final UserLoginRepository userLoginRepository;

	public ApiResponse<TaskCategoryDTO> addOrUpdate(TaskCategoryDTO dto, HttpServletRequest httpRequest) {

		Timestamp timestamp = Timestamp.valueOf(LocalDateTime.now());

		String name = dto.getName() == null ? "" : dto.getName().trim();

		if (name.isEmpty()) {
			return new ApiResponse<>(false, "Task Category name is required", null);
		}

		Integer type = dto.getCategoryType();
		if (type == null || (type != 1 && type != 2)) {
			return new ApiResponse<>(false, "Task Category type is required", null);
		}
		if (type == 2 && (dto.getServiceId() == null || dto.getServiceId() <= 0)) {
			return new ApiResponse<>(false, "Service is required for External task categories", null);
		}

		// Internal: service is optional, store NULL instead of 0
		Integer serviceId = (dto.getServiceId() == null || dto.getServiceId() <= 0) ? null : dto.getServiceId();

		// ADD
		if (dto.getTaskcategoryId() == null || dto.getTaskcategoryId() == 0) {

			if (taskCategoryRepository.existsByNameIgnoreCaseAndStatusNot(name, 3)) {

				return new ApiResponse<>(false, "Task Category name already exists", null);
			}
		}

		// UPDATE
		else {

			TaskCategoryEntity existing = taskCategoryRepository.findByNameIgnoreCase(name);

			if (existing != null && !existing.getTaskcategoryId().equals(dto.getTaskcategoryId())
					&& existing.getStatus() != 3) {

				return new ApiResponse<>(false, "Task Category name already exists", null);
			}
		}

		TaskCategoryEntity entity;

		// UPDATE
		if (dto.getTaskcategoryId() != null && dto.getTaskcategoryId() > 0) {

			entity = taskCategoryRepository.findById(dto.getTaskcategoryId())
					.orElseThrow(() -> new RuntimeException("Task Category Record not found"));

//			entity.setDepartmentId(dto.getDepartmentId());
			entity.setName(name);
			entity.setUserId(dto.getUserId());
			entity.setServiceId(dto.getServiceId());
			entity.setCategoryType(type); // new
			entity.setDuedatetime(dto.getDueDateTime());

			if (dto.getStatus() != null) {
				entity.setStatus(dto.getStatus());
			}

			entity.setModdate(timestamp);
		}

		// ADD
		else {

			entity = new TaskCategoryEntity();

//			entity.setDepartmentId(dto.getDepartmentId());
			entity.setServiceId(dto.getServiceId());
			entity.setCategoryType(type); // new
			entity.setName(name);
			entity.setUserId(dto.getUserId());
			entity.setStatus(1);
			entity.setRegdate(timestamp);
			entity.setDuedatetime(dto.getDueDateTime());
		}

		TaskCategoryEntity saved = taskCategoryRepository.save(entity);

		TaskCategoryDTO responseDto = new TaskCategoryDTO();

		responseDto.setTaskcategoryId(saved.getTaskcategoryId());

		responseDto.setDepartmentId(saved.getDepartmentId());

		responseDto.setName(saved.getName());

		responseDto.setStatus(saved.getStatus());

		responseDto.setUserId(saved.getUserId());

		responseDto.setRegdate(saved.getRegdate());

		responseDto.setModdate(saved.getModdate());

		boolean isNew = dto.getTaskcategoryId() == null || dto.getTaskcategoryId() == 0;

		String action = isNew ? "Task Category Added" : "Task Category Updated";

		commonFunction.createHistoryAccess(dto.getUserId(), commonFunction.resolveClientIp(httpRequest),
				commonFunction.getLocalIp(), action, 5, saved.getTaskcategoryId(), -1);

		return new ApiResponse<>(true, "Task Category saved successfully", responseDto);
	}

	public ApiResponse<TaskCategoryDTO> getById(Integer taskcategoryId) {

		TaskCategoryEntity entity = taskCategoryRepository.findById(taskcategoryId)
				.orElseThrow(() -> new RuntimeException("Task Category Record not found"));

		TaskCategoryDTO dto = new TaskCategoryDTO();

		dto.setTaskcategoryId(entity.getTaskcategoryId());
//		dto.setDepartmentId(entity.getDepartmentId());
		dto.setName(entity.getName());
		dto.setStatus(entity.getStatus());
		dto.setUserId(entity.getUserId());
		dto.setRegdate(entity.getRegdate());
		dto.setModdate(entity.getModdate());
		dto.setDueDateTime(entity.getDuedatetime());
		dto.setServiceId(entity.getServiceId());
		dto.setCategoryType(entity.getCategoryType());

		List<TransactionEntity> history = commonFunction.getTransactionLogs(5, taskcategoryId);

		if (history != null && !history.isEmpty()) {
			dto.setTransactionHistory(history);
		}

		return new ApiResponse<>(true, "Task Category fetched successfully", dto);
	}

	public Page<TaskCategoryDTO> findTaskCategoryDetails(int page, int size, int statusIndex, String search,
	        int serviceId, int userType) {
	    return taskCategoryRepository.findTaskCategoryDetails(PageRequest.of(page, size), statusIndex, search,
	            serviceId, userType);
	}

	public ResponseEntity<ApiResponse<String>> deleteTaskCategory(Integer taskcategoryId, Integer userId,
			HttpServletRequest httpRequest) {

		Integer taskCategoryExist = taskCategoryRepository.existsByTaskCategoryId(taskcategoryId);
		if (taskCategoryExist != null && taskCategoryExist > 0) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiResponse<>(false,
					"Task Category is assigned to one or more task and cannot be deleted", null));
		}

		Integer userUsageCount = userLoginRepository.countActiveUsersUsingTaskCategory(taskcategoryId);
		if (userUsageCount != null && userUsageCount > 0) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiResponse<>(false,
					"Task Category is assigned to one or more active users and cannot be deleted", null));
		}

		Optional<TaskCategoryEntity> existing = taskCategoryRepository.findById(taskcategoryId);

		if (!existing.isPresent()) {

			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(new ApiResponse<>(false, "Task Category not found", null));
		}

		int updatedRows = taskCategoryRepository.softDelete(3, taskcategoryId);

		if (updatedRows > 0) {

			commonFunction.createHistoryAccess(userId, commonFunction.resolveClientIp(httpRequest),
					commonFunction.getLocalIp(), "Task Category Deleted", 5, taskcategoryId, -1);

			return ResponseEntity.ok(new ApiResponse<>(true, "Task Category deleted successfully", null));
		}

		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(new ApiResponse<>(false, "Failed to delete Task Category", null));
	}

	public List<TaskCategoryDTO> getActiveTaskCategories(Integer serviceId) {

		List<TaskCategoryEntity> list = taskCategoryRepository.findByTaskCategory(serviceId);

		return list.stream().map(t -> new TaskCategoryDTO(t.getTaskcategoryId(), t.getName(), t.getDepartmentId(),
				t.getDepartment() != null ? t.getDepartment().getName() : null)).collect(Collectors.toList());
	}
	
	public List<TaskCategoryDTO> getActiveTaskCategoriesForRecurring(Integer userId, String isAdmin, String loginType,
			String isHod) {


		// Get user's designation and service
		Integer designationId = userLoginRepository.findDesignationIdByUserId(userId);


		Integer serviceId = userLoginRepository.findServiceIdByUserId(userId);


		// System Admin and CGM: All active categories
		if (designationId != null && (designationId == 1 || designationId == 2)) {


			return taskCategoryRepository.findAllActiveCategories(1);
		}


		// Other users: Categories linked to their service
		if (serviceId != null) {


			return taskCategoryRepository.findActiveExternalCategoriesByServiceId(1, 2, serviceId);
		}


		// Existing Admin logic
		if ("Y".equalsIgnoreCase(isAdmin)) {
			return taskCategoryRepository.findByStatusWithDepartment(1);
		}


		List<TaskCategoryDTO> list = taskCategoryRepository.findByStatusWithDepartment(1);


		// Manager logic
		if ("manager".equalsIgnoreCase(loginType)) {


			Set<Integer> excludedDepartments = Set.of(2, 3, 4, 5);


			return list.stream()
					.filter(t -> t.getDepartmentId() == null || !excludedDepartments.contains(t.getDepartmentId()))
					.collect(Collectors.toList());
		}


		// Employee logic
		String taskcategoryIds = userLoginRepository.findTaskcategoryIdsByUserId(userId);


		if (taskcategoryIds == null || taskcategoryIds.trim().isEmpty()) {
			return Collections.emptyList();
		}


		Set<Integer> allowedCategoryIds = Arrays.stream(taskcategoryIds.split(",")).map(String::trim)
				.filter(value -> !value.isEmpty()).map(Integer::valueOf).collect(Collectors.toSet());


		return list.stream().filter(t -> allowedCategoryIds.contains(t.getTaskcategoryId()))
				.collect(Collectors.toList());
	}

//	public List<TaskCategoryDTO> getActiveTaskCategoriesForRecurring(Integer userId, String isAdmin, String loginType,
//			String isHod) {
//
//		// All active categories, with department already joined
//		List<TaskCategoryDTO> list = taskCategoryRepository.findByStatusWithDepartment(1);
//
//		// ADMIN: all active categories
//		if ("Y".equalsIgnoreCase(isAdmin)) {
//			return list;
//		}
//
//		// MANAGER: all active categories except departments 2, 3, 4, 5
//		if ("manager".equalsIgnoreCase(loginType)) {
//			Set<Integer> excludedDepartments = Set.of(2, 3, 4, 5);
//
//			return list.stream()
//					.filter(t -> t.getDepartmentId() == null || !excludedDepartments.contains(t.getDepartmentId()))
//					.collect(Collectors.toList());
//		}
//
//		// EMPLOYEE: only the categories assigned in t_userlogin
//		String taskcategoryIds = userLoginRepository.findTaskcategoryIdsByUserId(userId);
//
//		if (taskcategoryIds == null || taskcategoryIds.trim().isEmpty()) {
//			return Collections.emptyList();
//		}
//
//		Set<Integer> allowedCategoryIds = Arrays.stream(taskcategoryIds.split(",")).map(String::trim)
//				.filter(value -> !value.isEmpty()).map(value -> {
//					try {
//						return Integer.valueOf(value);
//					} catch (NumberFormatException e) {
//						return null;
//					}
//				}).filter(Objects::nonNull).collect(Collectors.toSet());
//
//		return list.stream().filter(t -> allowedCategoryIds.contains(t.getTaskcategoryId()))
//				.collect(Collectors.toList());
//	}

	private static final int EMPLOYEE_ONLY_TYPE = 1; // i_type = 1: hidden from managers

	public List<TaskCategoryDTO> getActiveTaskCategoriesForRecurringFInal(Integer userId, String isAdmin,
			String loginType, String isHod, Integer clientId, boolean recurringGst) {


		UserLoginEntity userLogin = userLoginRepository.findById(userId).orElse(null);


		if (userLogin == null) {
			return Collections.emptyList();
		}


		Integer designationId = userLogin.getDesignationId();
		Integer serviceId = userLogin.getServiceId();


		// System Admin and CGM: Show all active categories
		if (designationId != null && (designationId == 1 || designationId == 2)) {


			return taskCategoryRepository.findAllActiveCategories(1);
		}


		// Other users must have a service assigned
		if (serviceId == null) {
			return Collections.emptyList();
		}


		// GST filtering applies only to Taxation service (serviceId = 4)
//		boolean gstOnly = serviceId == 4 && recurringGst;
//
//		return taskCategoryRepository.findActiveCategoriesByService(1, serviceId, gstOnly);
		boolean taxationService = serviceId == 4;


		return taskCategoryRepository.findActiveCategoriesByService(1, serviceId, taxationService, recurringGst);
	}


	public List<TaskCategoryDTO> getActiveTaskCategoriesForRecurringForIndex(Integer userId, String isAdmin,
			String loginType) {


		// Active categories that have recurring records, with department joined
		List<TaskCategoryDTO> list = taskCategoryRepository.findByStatusForIndex(1);


		if ("Y".equalsIgnoreCase(isAdmin)) {
			return list;
		}


		// EMPLOYEE: only the categories assigned in t_userlogin
		String taskcategoryIds = userLoginRepository.findTaskcategoryIdsByUserId(userId);


		if (taskcategoryIds == null || taskcategoryIds.trim().isEmpty()) {
			return Collections.emptyList();
		}


		Set<Integer> allowedCategoryIds = Arrays.stream(taskcategoryIds.split(",")).map(String::trim)
				.filter(value -> !value.isEmpty()).map(value -> {
					try {
						return Integer.valueOf(value);
					} catch (NumberFormatException e) {
						return null;
					}
				}).filter(Objects::nonNull).collect(Collectors.toSet());


		return list.stream().filter(t -> allowedCategoryIds.contains(t.getTaskcategoryId()))
				.collect(Collectors.toList());
	}

	

	public List<TaskCategoryDTO> getCategoriesByDepartmentId(Integer departmentId) {
		return taskCategoryRepository.findCategoriesByDepartmentId(departmentId);
	}

	public List<TaskCategoryDTO> getCategoriesByDepartmentIds(List<Integer> departmentIds) {
		if (departmentIds == null || departmentIds.isEmpty()) {
			return new ArrayList<>();
		}
		return taskCategoryRepository.findCategoriesByDepartmentIds(departmentIds);
	}

	public boolean isEmployeeAvailableForTaskCategory(Integer taskCategoryId) {
		if (taskCategoryId == null) {
			return false;
		}
		long count = userLoginRepository.countEmployeesByTaskCategoryId(taskCategoryId);
		return count > 0;
	}

	public boolean isEmployeeAvailableForTaskCategoryForTask(Integer taskCategoryId) {
		if (taskCategoryId == null) {
			return false;
		}
		long count = userLoginRepository.countEmployeesByTaskCategoryIdForTask(taskCategoryId);
		return count > 0;
	}

}
