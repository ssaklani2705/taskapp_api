package com.webelement.taskapp.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.dto.ApiResponse;
import com.webelement.taskapp.dto.UserActiveDTO;
import com.webelement.taskapp.dto.UserClientCountDTO;
import com.webelement.taskapp.dto.UserInfo;
import com.webelement.taskapp.entity.UserLoginEntity;
import com.webelement.taskapp.repo.UserLoginRepository;
import com.webelement.taskapp.service.UserManagementService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/admin")
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@RequiredArgsConstructor
public class UserManagementController {

	private final UserManagementService userService;
	private final UserLoginRepository accessLogRepo;

	@GetMapping("/allReportingPersons")
	public ResponseEntity<List<UserActiveDTO>> getAllReportingPersons() {
		return ResponseEntity.ok(userService.getAllReportingPersons());
	}
	
	@GetMapping("/allReportingPersonsforIndex")
	public ResponseEntity<List<UserActiveDTO>> getAllReportingPersons(
	        @RequestParam(defaultValue = "0") Integer serviceId) {
	    return ResponseEntity.ok(userService.getAllReportingPersons(serviceId));
	}

	@GetMapping("/get-list")
	public Map<String, Object> findBasicUserInfo(@RequestParam() int page, @RequestParam() int size,
			@RequestParam() int statusIndex, @RequestParam() String search, @RequestParam() int departmentId,
			@RequestParam() int designationId, @RequestParam(defaultValue = "0") int weeklyOff,
			@RequestParam(defaultValue = "0") Integer companyId, @RequestParam(defaultValue = "0") Integer shiftId,
			@RequestParam(defaultValue = "0") Integer roleId, @RequestParam(defaultValue = "0") Integer serviceId,
			@RequestParam(defaultValue = "0") Integer reportingPersonId) {

		Page<UserInfo> userPage = userService.findBasicUserInfo(page, size, statusIndex, search, departmentId,
				designationId, weeklyOff, companyId, shiftId, roleId, serviceId,reportingPersonId);


		Map<String, Object> response = new HashMap<>();
		response.put("data", userPage.getContent());
		response.put("totalElements", userPage.getTotalElements());
		return response;
	}

	@GetMapping("/getUserManagementDetails/{userId}")
	public ResponseEntity<?> getUserById(@PathVariable int userId) {
		UserLoginEntity user = userService.getUserById(userId);
		if (user != null) {
			return ResponseEntity.ok(user);
		} else {
			return ResponseEntity.notFound().build();
		}
	}

	@PostMapping("/saveUserDetail")
	public ResponseEntity<?> saveUserDetail(@RequestBody UserLoginEntity userRequest, HttpServletRequest httpRequest)
			throws Exception {
		return userService.saveUserDetail(userRequest, httpRequest);
	}

	@PostMapping("/deleteUser")
	public ResponseEntity<ResponseApi<String>> deleteUser(@RequestParam int userId, @RequestParam int createdBy) throws Exception {
		return userService.deleteUser(userId, createdBy);
	}

	@GetMapping("/active")
	public ResponseEntity<List<UserActiveDTO>> getActiveUsers() {
		return ResponseEntity.ok(userService.getActiveUsers());
	}

	@GetMapping("/active_users")
	public ResponseEntity<List<UserActiveDTO>> getUsersList() {
		return ResponseEntity.ok(accessLogRepo.findAllUsers());
	}

	 @GetMapping("/reportingPersons")
	 public ResponseEntity<List<UserActiveDTO>> getReportingPersons(@RequestParam Integer designationId,
	 		@RequestParam(defaultValue = "0") Integer userId) {
	 	return ResponseEntity.ok(userService.getReportingPersons(designationId, userId));
	 }
	 
	 @GetMapping("/check-greathr")
	 public boolean checkGreatHr(@RequestParam String empId, @RequestParam(required = false) Integer userId) {
	     String v = empId.trim();
	     return userId == null
	         ? accessLogRepo.existsByGreatHrEmpIdIgnoreCase(v)
	         : accessLogRepo.existsByGreatHrEmpIdIgnoreCaseAndUserIdNot(v, userId);
	 }
	 
	 @PostMapping(value = "/upload-users-excel", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
		public ApiResponse<List<UserLoginEntity>> uploadUsersExcel(@RequestParam("file") MultipartFile file,
				@RequestParam("userId") Integer userId, HttpServletRequest request) {


			try {


				if (file == null || file.isEmpty()) {
					return new ApiResponse<>(false, "Please select an Excel file", null, null);
				}


				String fileName = file.getOriginalFilename();


				if (fileName == null
						|| !(fileName.toLowerCase().endsWith(".xls") || fileName.toLowerCase().endsWith(".xlsx"))) {


					return new ApiResponse<>(false, "Invalid file format. Only .xls and .xlsx files are allowed.", null,
							null);
				}


				List<UserLoginEntity> users = userService.readUsersFromExcel(file);


				if (users == null || users.isEmpty()) {
					return new ApiResponse<>(false, "No user records found in the Excel file.", null, null);
				}


				return userService.saveUsersFromExcel(users, userId, request);


			} catch (Exception e) {


				e.printStackTrace();


				return new ApiResponse<>(false, e.getMessage() != null ? e.getMessage() : "User Excel upload failed.", null,
						null);
			}
		}
	 
	 @GetMapping("/user-client-counts")
	 public ResponseEntity<Page<UserClientCountDTO>> getUserClientCounts(@RequestParam(defaultValue = "0") int page,
	 		@RequestParam(defaultValue = "10") int size, @RequestParam(required = false) String search,
	 		@RequestParam(defaultValue = "0") Integer serviceId,
	 		@RequestParam(required = false) String userIds) {
	 	return ResponseEntity.ok(userService.getUserClientCounts(page, size, search, serviceId, userIds));
	 }
	 
	 
	 @GetMapping("/getInfo/{userId}")
		public Map<String, Object> info(@PathVariable Integer userId) {
			return userService.getDeleteInfo(userId);
		}

		@PostMapping("/{userId}")
		public ResponseEntity<Map<String, Object>> delete(@PathVariable Integer userId,
				@RequestParam(required = false) Integer newUserId, @RequestParam Integer deletedBy) {
			Map<String, Object> body = new HashMap<>();
			try {
				userService.deleteUser(userId, newUserId, deletedBy);
				body.put("success", true);
				body.put("message", "User deleted successfully.");
				return ResponseEntity.ok(body);
			} catch (IllegalArgumentException e) {
				body.put("success", false);
				body.put("message", e.getMessage());
				return ResponseEntity.badRequest().body(body);
			}
		}
}
