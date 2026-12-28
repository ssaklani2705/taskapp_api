package com.webelement.taskapp.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.webelement.taskapp.dto.ApiResponse;
import com.webelement.taskapp.dto.TaskCategoryDTO;
import com.webelement.taskapp.service.TaskCategoryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/admin/taskcategory")
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@RequiredArgsConstructor
public class TaskCategoryController {

	private final TaskCategoryService taskCategoryService;

//	@PreAuthorize("@perm.has(5)")
	@GetMapping("/getTaskCategoryDetails")
	public Map<String, Object> findTaskCategoryDetails(@RequestParam int page, @RequestParam int size,
	        @RequestParam int statusIndex, @RequestParam(required = false) String search,
	        @RequestParam int serviceId,
	        @RequestParam(defaultValue = "0") int userType) {          // new

	    Page<TaskCategoryDTO> pageData = taskCategoryService.findTaskCategoryDetails(page, size, statusIndex, search,
	            serviceId, userType);
	    Map<String, Object> response = new HashMap<>();
	    response.put("data", pageData.getContent());
	    response.put("totalElements", pageData.getTotalElements());
	    return response;
	}

	@GetMapping("task/category/employee-available")
	public boolean isEmployeeAvailableForTaskCategoryForTask(@RequestParam("taskCategoryId") Integer taskCategoryId) {
		return taskCategoryService.isEmployeeAvailableForTaskCategoryForTask(taskCategoryId);
	}

	@PostMapping("/saveTaskCategory")
	public ResponseEntity<ApiResponse<TaskCategoryDTO>> saveTaskCategory(@RequestBody TaskCategoryDTO dto,
			HttpServletRequest httpRequest) {

		try {

			ApiResponse<TaskCategoryDTO> response = taskCategoryService.addOrUpdate(dto, httpRequest);

			return ResponseEntity.ok(response);

		} catch (Exception e) {

			return ResponseEntity.ok(new ApiResponse<>(false, e.getMessage(), null));
		}
	}

//	@PreAuthorize("@perm.has(5)")
	@GetMapping("/{taskcategoryId}")
	public ApiResponse<TaskCategoryDTO> getTaskCategoryById(@PathVariable Integer taskcategoryId) {
		try {
			return taskCategoryService.getById(taskcategoryId);
		} catch (Exception e) {
			return new ApiResponse<>(false, e.getMessage(), null);
		}
	}

//	@PreAuthorize("@perm.has(5, 'delete')")
	@PostMapping("/deleteTaskCategory")
	public ResponseEntity<ApiResponse<String>> deleteTaskCategory(@RequestBody TaskCategoryDTO dto,
			HttpServletRequest httpRequest) {

		return taskCategoryService.deleteTaskCategory(dto.getTaskcategoryId(), dto.getUserId(), httpRequest);
	}

	@GetMapping("/active")
	public List<TaskCategoryDTO> getActiveTaskCategories(@RequestParam(required = false) Integer serviceId) {
		
		return taskCategoryService.getActiveTaskCategories(serviceId);
	}

	@GetMapping("generic/active")
	public List<TaskCategoryDTO> getActiveTaskCategoriesForRecurring(@RequestParam("isAdmin") String isAdmin,
			@RequestParam("loginType") String loginType, @RequestParam("userId") Integer userId,
			@RequestParam("isHod") String isHod) {

		return taskCategoryService.getActiveTaskCategoriesForRecurring(userId, isAdmin, loginType, isHod);
	}
	
//	@GetMapping("recurring/active")
//	public List<TaskCategoryDTO> getActiveTaskCategoriesForRecurringFInal(@RequestParam("isAdmin") String isAdmin,
//			@RequestParam("loginType") String loginType, @RequestParam("userId") Integer userId,
//			@RequestParam("isHod") String isHod,@RequestParam("clientId") Integer clientId) {
//
//		return taskCategoryService.getActiveTaskCategoriesForRecurringFInal(userId, isAdmin, loginType, isHod,clientId);
//	}

	@GetMapping("recurring/category/employee-available")
	public boolean isEmployeeAvailableForTaskCategory(@RequestParam("taskCategoryId") Integer taskCategoryId) {
		return taskCategoryService.isEmployeeAvailableForTaskCategory(taskCategoryId);
	}

	@GetMapping("recurringForindex/active")
	public List<TaskCategoryDTO> getActiveTaskCategoriesForRecurringForIndex(@RequestParam("isAdmin") String isAdmin,
			@RequestParam("loginType") String loginType, @RequestParam("userId") Integer userId) {

		return taskCategoryService.getActiveTaskCategoriesForRecurringForIndex(userId, isAdmin, loginType);
	}

	@GetMapping("/department/{departmentId}")
	public List<TaskCategoryDTO> getCategoriesByDepartmentId(@PathVariable Integer departmentId) {
		return taskCategoryService.getCategoriesByDepartmentId(departmentId);
	}

	@GetMapping("/departments")
	public List<TaskCategoryDTO> getCategoriesByDepartmentIds(
			@RequestParam("departmentIds") List<Integer> departmentIds) {

		return taskCategoryService.getCategoriesByDepartmentIds(departmentIds);
	}
	
	@GetMapping("recurring/active")
	public List<TaskCategoryDTO> getActiveTaskCategoriesForRecurringFInal(@RequestParam("isAdmin") String isAdmin,
			@RequestParam("loginType") String loginType, @RequestParam("userId") Integer userId,
			@RequestParam("isHod") String isHod, @RequestParam(value = "clientId", required = false) Integer clientId,
			@RequestParam(defaultValue = "false") boolean recurringGst) {


		return taskCategoryService.getActiveTaskCategoriesForRecurringFInal(userId, isAdmin, loginType, isHod, clientId,
				recurringGst);
	}
}
