package com.webelement.taskapp.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.dto.UserActiveDTO;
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

<<<<<<< HEAD
	@GetMapping("/getUserManagementDetails")
	public Map<String, Object> findBasicUserInfo(@RequestParam() int page, @RequestParam() int size,
			@RequestParam() int statusIndex, @RequestParam() String search, @RequestParam() int departmentId,
			@RequestParam() int designationId, @RequestParam() int selectedCategoryId,
			@RequestParam(defaultValue = "0") int weeklyOff, @RequestParam(defaultValue = "0") Integer companyId,
			@RequestParam(defaultValue = "0") Integer shiftId) {

		Page<UserInfo> userPage = userService.findBasicUserInfo(page, size, statusIndex, search, departmentId,
				designationId, selectedCategoryId, weeklyOff, companyId, shiftId);
=======
	@GetMapping("/get-list")
	public Map<String, Object> findBasicUserInfo(@RequestParam() int page, @RequestParam() int size,
			@RequestParam() int statusIndex, @RequestParam() String search, @RequestParam() int departmentId,
			@RequestParam() int designationId, @RequestParam(defaultValue = "0") int weeklyOff,
			@RequestParam(defaultValue = "0") Integer companyId, @RequestParam(defaultValue = "0") Integer shiftId,
			@RequestParam(defaultValue = "0") Integer roleId, @RequestParam(defaultValue = "0") Integer serviceId) {

		Page<UserInfo> userPage = userService.findBasicUserInfo(page, size, statusIndex, search, departmentId,
				designationId, weeklyOff, companyId, shiftId, roleId, serviceId);
>>>>>>> 9d324ecd1e12a48a21ccf60a10cc259406b7c7cc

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
	public ResponseEntity<ResponseApi<String>> deleteUser(@RequestParam int userId, @RequestParam int createdBy,
			HttpServletRequest httpRequest) throws Exception {
		return userService.deleteUser(userId, createdBy, httpRequest);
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
}
