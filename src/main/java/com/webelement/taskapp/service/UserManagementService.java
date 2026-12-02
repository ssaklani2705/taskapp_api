package com.webelement.taskapp.service;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

import javax.servlet.http.HttpServletRequest;
import javax.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.dto.ModulePermissionDTO;
import com.webelement.taskapp.dto.UserActiveDTO;
import com.webelement.taskapp.dto.UserInfo;
import com.webelement.taskapp.entity.CompanyShiftEntity;
import com.webelement.taskapp.entity.DepartmentEntity;
import com.webelement.taskapp.entity.DesignationEntity;
import com.webelement.taskapp.entity.PermissionEntity;
import com.webelement.taskapp.entity.RoleEntity;
import com.webelement.taskapp.entity.ServiceEntity;
import com.webelement.taskapp.entity.TaskCategoryEntity;
import com.webelement.taskapp.entity.TransactionEntity;
import com.webelement.taskapp.entity.UserLoginEntity;
import com.webelement.taskapp.repo.ClientRepository;
import com.webelement.taskapp.repo.CompanyRepo;
import com.webelement.taskapp.repo.CompanyShiftRepo;
import com.webelement.taskapp.repo.DepartmentRepository;
import com.webelement.taskapp.repo.DesignationRepository;
import com.webelement.taskapp.repo.PermissionRepo;
import com.webelement.taskapp.repo.RoleRepository;
import com.webelement.taskapp.repo.ServiceRepo;
import com.webelement.taskapp.repo.TaskCategoryRepository;
import com.webelement.taskapp.repo.UserLoginRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserManagementService {

	private final UserLoginRepository loginRepository;
	private final CommonFunction commonFunction;
	private final PermissionRepo permissionRepo;
	private final DepartmentRepository departmentRepository;
	private final DesignationRepository designationRepository;
	private final TaskCategoryRepository taskCategoryRepository;
	private final Executor taskExecutor;
	// with the other final fields (Lombok @RequiredArgsConstructor injects them)
	private final RoleRepository roleRepository;
	private final ServiceRepo serviceRepository;
	
	private final CompanyRepo companyRepository;
	@Value("${paths:}")
	private String paths;
	@Value("${file_maillog:}")
	private String file_maillog;
	
	private final ClientRepository clientRepository;
	private final CompanyShiftRepo companyShiftRepository;
	

	private static String toCsv(List<Integer> ids) {
		if (ids == null || ids.isEmpty()) {
			return "";
		}
		return ids.stream().filter(Objects::nonNull).distinct().map(String::valueOf).collect(Collectors.joining(","));
	}

	private static List<Integer> toIdList(String csv) {
		if (csv == null || csv.trim().isEmpty()) {
			return new ArrayList<>();
		}
		return Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).map(Integer::valueOf)
				.distinct().collect(Collectors.toList());
	}

	public List<UserActiveDTO> getActiveUsers() {
		return loginRepository.findActiveManager();
	}
	
	public Page<UserInfo> findBasicUserInfo(int page, int size, int statusIndex, String search, int departmentId,
			int designationId, int weeklyOff, Integer companyId, Integer shiftId, Integer roleId,
			Integer serviceId) {

		Page<UserInfo> pageData = loginRepository.findBasicUserInfo(PageRequest.of(page, size), statusIndex, search,
				departmentId, designationId, weeklyOff, companyId, shiftId, roleId, serviceId);

		Map<Integer, String> departmentNames = new HashMap<>();
		for (DepartmentEntity d : departmentRepository.findAll()) {
			departmentNames.put(d.getDepartmentId(), d.getName());
		}

		// the query returns the department id CSV in departmentName; turn it into names
		pageData.getContent().forEach(user -> {
			String names = toIdList(user.getDepartmentName()).stream().map(departmentNames::get)
					.filter(Objects::nonNull).collect(Collectors.joining(", "));
			user.setDepartmentName(names);
		});

		return pageData;
	}

	private static final String[] WEEK_DAYS = { "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday",
			"Saturday" };

	private String toWeeklyOffName(Short weeklyOff) {
		if (weeklyOff == null || weeklyOff < 1 || weeklyOff > 7) {
			return "";
		}
		return WEEK_DAYS[weeklyOff - 1];
	}

	public ResponseEntity<ResponseApi<String>> deleteUser(int userId, int createdBy, HttpServletRequest httpRequest) {
		Optional<UserLoginEntity> existingUser = loginRepository.findById(userId);
		boolean isManagerAssigned = clientRepository.existsByManagerId(userId);
		if (isManagerAssigned) {
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ResponseApi<>(false,
					"User cannot be deleted because the user is assigned as a manager to one or more clients.", null));
		}
		if (!existingUser.isPresent()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ResponseApi<>(false, "User not found", null));
		}
		int updatedRows = loginRepository.deleteUser(3, userId);
		if (updatedRows > 0) {
			commonFunction.createHistoryAccess(createdBy, commonFunction.resolveClientIp(httpRequest),
					commonFunction.getLocalIp(), "User Deleted", 1, userId, -1);
			return ResponseEntity.ok(new ResponseApi<>(true, "User deleted successfully", null));
		} else {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(new ResponseApi<>(false, "Failed to delete user", null));
		}
	}

	public List<TransactionEntity> getTransactionLogs(int moduleId, Integer recordId) {
		List<Object[]> results = loginRepository.getTransactionLogs(moduleId, recordId);
		return results.stream().map(obj -> {
			TransactionEntity dto = new TransactionEntity();
			dto.setEntryDate((String) obj[0]);
			dto.setName((String) obj[1]);
			dto.setAction((String) obj[2]);
			dto.setUserId(obj[3] != null ? ((Number) obj[3]).intValue() : null);
			dto.setFlag((String) obj[4]);
			return dto;
		}).collect(Collectors.toList());
	}

	public List<ModulePermissionDTO> getPermissionsByUserId(int userId) {
	    List<Object[]> results = loginRepository.getModulePermissions(userId);

	    return results.stream()
	            .map(obj -> ModulePermissionDTO.builder()
	                    .userId(toInt(obj, 0))
	                    .moduleId(toInt(obj, 1))
	                    .name(toStr(obj, 2))
	                    .type(toInt(obj, 3))
	                    .addPer(toStr(obj, 4))
	                    .editPer(toStr(obj, 5))
	                    .deletePer(toStr(obj, 6))
	                    .approvePer(toStr(obj, 7))
	                    .adminApprovePer(toStr(obj, 8))
	                    .viewPer(toStr(obj, 9))
	                    .exportExcel(toStr(obj, 10))
	                    .sequence(toInt(obj, 11))
	                    .build())
	            .sorted(Comparator
	                    .comparing(ModulePermissionDTO::getType, Comparator.nullsLast(Comparator.naturalOrder()))
	                    .thenComparing(ModulePermissionDTO::getSequence, Comparator.nullsLast(Comparator.naturalOrder()))
	                    .thenComparing(ModulePermissionDTO::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
	            .collect(Collectors.toList());
	}

	private static Integer toInt(Object[] row, int index) {
	    return row.length > index && row[index] != null ? ((Number) row[index]).intValue() : null;
	}

	private static String toStr(Object[] row, int index) {
		return row.length > index && row[index] != null ? row[index].toString() : null;
	}

	private static final List<Integer> NO_SERVICE_DESIGNATION_IDS = List.of(1, 2); // System Admin, CGM
	public ResponseEntity<?> saveUserDetail(UserLoginEntity userRequest, HttpServletRequest httpRequest)
			throws Exception {
		boolean isEdit = userRequest.getUserId() > 0;

		// ---- single department (required) ----
		Integer departmentId = resolveSingleDepartmentId(userRequest);
		if (departmentId == null) {
			return ResponseEntity.badRequest().body(new ResponseApi<>(false, "Department is required", "Invalid"));
		}
		userRequest.setDepartmentId(departmentId);
		userRequest.setDepartmentIds(List.of(departmentId));

		// ---- role & service (required) ----
		if (userRequest.getRoleId() == null || userRequest.getRoleId() <= 0) {
			return ResponseEntity.badRequest().body(new ResponseApi<>(false, "Role is required", "Invalid"));
		}
//		if (userRequest.getServiceId() == null || userRequest.getServiceId() <= 0) {
//			return ResponseEntity.badRequest().body(new ResponseApi<>(false, "Service is required", "Invalid"));
//		}
		
		// ---- service: required except for System Admin / CGM (designation 1, 2) ----
	    boolean serviceNotNeeded = userRequest.getDesignationId() != null
	            && NO_SERVICE_DESIGNATION_IDS.contains(userRequest.getDesignationId());

	    if (serviceNotNeeded) {
	        userRequest.setServiceId(null);   // never store a stale service for these designations
	    } else if (userRequest.getServiceId() == null || userRequest.getServiceId() <= 0) {
	        return ResponseEntity.badRequest().body(new ResponseApi<>(false, "Service is required", "Invalid"));
	    }
		
		// ---- reporting person ----
		Integer designation = userRequest.getDesignationId();
		if (designation != null && REPORTING_RULES.containsKey(designation)) {
			Integer rp = userRequest.getReportingPersonId();
			if (rp == null || rp <= 0) {
				return ResponseEntity.badRequest().body(new ResponseApi<>(false, "Reporting Person is required", "Invalid"));
			}
			boolean allowed = getReportingPersons(designation, userRequest.getUserId()).stream()
					.anyMatch(u -> u.getUserId() == rp.intValue());
			if (!allowed) {
				return ResponseEntity.badRequest()
						.body(new ResponseApi<>(false, "Invalid Reporting Person for the selected designation", "Invalid"));
			}
		} else {
			userRequest.setReportingPersonId(null); // System Admin / CGM
		}

		if (!isEdit) {
			int isDuplicateEmail = loginRepository.checkDuplicacy(0, userRequest.getEmail());

			if (isDuplicateEmail == 1) {
				return ResponseEntity.status(HttpStatus.CONFLICT)
						.body(new ResponseApi<>(false, "User already exists", "Exist"));
			}
		} else {
			int isDuplicateEmail = loginRepository.checkDuplicacy(userRequest.getUserId(), userRequest.getEmail());

			if (isDuplicateEmail == 1) {
				return ResponseEntity.status(HttpStatus.CONFLICT)
						.body(new ResponseApi<>(false, "Email already used by another user", "Exist"));
			}
		}

		int uid;
		if (!isEdit) {
			uid = createUser(userRequest, userRequest.getPassword(), 0);
			commonFunction.createHistoryAccess(userRequest.getCreatedBy(), commonFunction.resolveClientIp(httpRequest),
					commonFunction.getLocalIp(), "Add User", 1, uid, -1);
		} else {
			uid = updateUser(userRequest);
			commonFunction.createHistoryAccess(userRequest.getCreatedBy(), commonFunction.resolveClientIp(httpRequest),
					commonFunction.getLocalIp(), "Update User", 1, uid, -1);
		}

		return ResponseEntity.ok(
				new ResponseApi<>(true, "Success", isEdit ? "User updated successfully" : "User added successfully"));
	}
	
	/** Single department: prefer departmentId, fall back to first of departmentIds. */
	private Integer resolveSingleDepartmentId(UserLoginEntity req) {
		if (req.getDepartmentId() != null && req.getDepartmentId() > 0) {
			return req.getDepartmentId();
		}
		if (req.getDepartmentIds() != null) {
			return req.getDepartmentIds().stream().filter(Objects::nonNull).filter(id -> id > 0).findFirst()
					.orElse(null);
		}
		return null;
	}

	private String defaultIfNull(String value) {
		return (value != null && !value.isEmpty()) ? value : "N";
	}
	
	public int createUser(UserLoginEntity info, String password, int loginuserId) {
		 String greatHr = normalize(info.getGreatHrEmpId());
		    if (greatHr != null && loginRepository.existsByGreatHrEmpIdIgnoreCase(greatHr)) {
		        throw new ResponseStatusException(HttpStatus.CONFLICT, "Employee ID (Great HR) already exists");
		    }
		try {
			UserLoginEntity user = new UserLoginEntity();
			String rawName = info.getFirstName(); // e.g. "SUNIL SAKLANI"
			String formattedName = "";

			if (rawName != null && !rawName.trim().isEmpty()) {
				formattedName = Arrays.stream(rawName.trim().split("\\s+"))
						.map(word -> word.substring(0, 1).toUpperCase() + word.substring(1).toLowerCase())
						.collect(Collectors.joining(" "));
			}

			Integer departmentId = resolveSingleDepartmentId(info);

			user.setCompanyId(info.getCompanyId());
			user.setShiftId(info.getShiftId());
			user.setFirstName(formattedName);
			user.setMobileNo(info.getMobileNo());
			user.setEmail(info.getEmail());
//			// Admin checkbox removed: new users are never "all modules" admins
//			user.setPermission(info.getPermission() != null && !info.getPermission().isEmpty() ? info.getPermission()
//					: "N");
			user.setPassword(commonFunction.cipher(password)); // keep your encryption logic
			user.setTelephone(info.getTelephone());
			user.setExpiryDate(info.getExpiryDate());
			user.setStatus((short) 1); // status is hardcoded as in JDBC
			String dateStr = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
			Timestamp timestamp = Timestamp.valueOf(dateStr);
			user.setRegDate(timestamp);
			user.setModDate(timestamp);
			user.setQcFlag((short) info.getQcFlag());
			user.setPcb(info.getPcb());
			user.setDesignationId(info.getDesignationId());
			user.setWeeklyOff(info.getWeeklyOff());

			// single department stored in the same CSV column
			user.setDepartmentIdsCsv(departmentId != null ? String.valueOf(departmentId) : "");

			// HOD removed
//			user.setIsHod("N");

			// NEW
			user.setRoleId(info.getRoleId());
			user.setServiceId(info.getServiceId());
			user.setReportingPersonId(info.getReportingPersonId());
			
	        user.setGreatHrEmpId(greatHr);   // <-- add here


			// task categories derived from department + service
//			user.setTaskcategoryIds(toCsv(resolveCategoryIds(departmentId, info.getServiceId())));

			UserLoginEntity savedUser = loginRepository.save(user);
			return savedUser.getUserId();
		} catch (Exception e) {
			e.printStackTrace();
			return 0;
		}
	}

	// Update User
		private int updateUser(UserLoginEntity request) throws Exception {
			UserLoginEntity existing = loginRepository.findById(request.getUserId())
					.orElseThrow(() -> new RuntimeException("User not found"));
			
			String greatHr = normalize(request.getGreatHrEmpId());
		    if (greatHr != null && loginRepository
		            .existsByGreatHrEmpIdIgnoreCaseAndUserIdNot(greatHr, request.getUserId())) {
		        throw new ResponseStatusException(HttpStatus.CONFLICT, "Employee ID (Great HR) already exists");
		    }

			Integer departmentId = resolveSingleDepartmentId(request);

			existing.setCompanyId(request.getCompanyId());
			existing.setShiftId(request.getShiftId());
			existing.setFirstName(request.getFirstName());
			existing.setMobileNo(request.getMobileNo());
			existing.setExpiryDate(request.getExpiryDate());
			existing.setStatus(request.getStatus());
			existing.setTelephone(request.getTelephone());
			existing.setDesignationId(request.getDesignationId());
			existing.setWeeklyOff(request.getWeeklyOff());

			// permission (admin flag) and isHod are intentionally NOT touched here;
			// the form no longer sends them, so existing values are preserved.

			existing.setDepartmentIdsCsv(departmentId != null ? String.valueOf(departmentId) : "");

			// NEW
			existing.setRoleId(request.getRoleId());
			existing.setServiceId(request.getServiceId());
			existing.setReportingPersonId(request.getReportingPersonId());
			
		    existing.setGreatHrEmpId(greatHr);   // <-- add here


//			existing.setTaskcategoryIds(toCsv(resolveCategoryIds(departmentId, request.getServiceId())));

			if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
				String encodedPassword = commonFunction.cipher(request.getPassword());
				existing.setPassword(encodedPassword);
			}
			loginRepository.save(existing);
			return existing.getUserId();
		}

	@Transactional
	public int updateForgotpasswordlink(String username, String password, String linksentdate) throws Exception {
		Timestamp linkDateTs = linksentdate != null && !linksentdate.isEmpty() ? Timestamp.valueOf(linksentdate) : null;
		return loginRepository.updateForgotPasswordLink(username, commonFunction.cipher(password), linkDateTs);
	}
	
	
	public UserLoginEntity getUserById(int userId) {

		UserLoginEntity user = loginRepository.getUserById(userId);

		// add mode (userId 0) or unknown user
		if (user == null) {
			return new UserLoginEntity();
		}

		CompletableFuture<List<TransactionEntity>> historyFuture = CompletableFuture
				.supplyAsync(() -> getTransactionLogs(1, userId), taskExecutor);

		CompletableFuture<String> departmentFuture = CompletableFuture.supplyAsync(() -> resolveDepartmentNames(user),
				taskExecutor);

		CompletableFuture<String> designationFuture = CompletableFuture.supplyAsync(() -> resolveDesignationName(user),
				taskExecutor);

		CompletableFuture<List<String>> categoriesFuture = CompletableFuture
				.supplyAsync(() -> resolveTaskCategories(user), taskExecutor);

		CompletableFuture.allOf(historyFuture, departmentFuture, designationFuture, categoriesFuture).join();

		user.setTransactionhistory(historyFuture.join());

		List<Integer> departmentIds = toIdList(user.getDepartmentIdsCsv());
		user.setDepartmentIds(departmentIds);
		user.setDepartmentId(departmentIds.isEmpty() ? null : departmentIds.get(0));

		if (departmentFuture.join() != null)
			user.setDepartmentName(departmentFuture.join());
		if (designationFuture.join() != null)
			user.setDesignationName(designationFuture.join());
		user.setTaskCategories(categoriesFuture.join());

		// ---------- NEW: role and service names ----------
		if (user.getRoleId() != null) {
			roleRepository.findById(user.getRoleId()).map(RoleEntity::getName).ifPresent(user::setRoleName);
		}

		if (user.getServiceId() != null) {
			serviceRepository.findById(user.getServiceId()).map(ServiceEntity::getName).ifPresent(user::setServiceName);
		}
		
		if (user.getReportingPersonId() != null) {
			loginRepository.findById(user.getReportingPersonId()).map(UserLoginEntity::getFirstName)
					.ifPresent(user::setReportingPersonName);
		}

		if (user.getCompany() != null) {
			user.setCompanyName(user.getCompany().getCompanyName());
		}

		CompanyShiftEntity shift = user.getCompanyShift();
		if (shift != null) {
			DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm");

			user.setShiftName(shift.getShiftName());

			if (shift.getFromTime() != null && shift.getToTime() != null) {
				user.setShiftTime(shift.getFromTime().format(fmt) + " - " + shift.getToTime().format(fmt));
			}
		}

		return user;
	}

	/** Comma separated department names, e.g. "HR, IT" */
	private String resolveDepartmentNames(UserLoginEntity user) {
		List<Integer> ids = toIdList(user.getDepartmentIdsCsv());

		if (ids.isEmpty())
			return null;

		return departmentRepository.findAllById(ids).stream().map(DepartmentEntity::getName)
				.collect(Collectors.joining(", "));
	}

	private String resolveDesignationName(UserLoginEntity user) {
		if (user.getDesignationId() == null)
			return null;
		return designationRepository.findById(user.getDesignationId()).map(DesignationEntity::getName).orElse(null);
	}

	private List<String> resolveTaskCategories(UserLoginEntity user) {
		List<Integer> categoryIds = toIdList(user.getTaskcategoryIds());

		if (categoryIds.isEmpty())
			return List.of();

		return taskCategoryRepository.findAllById(categoryIds).stream().map(TaskCategoryEntity::getName)
				.collect(Collectors.toList());
	}
	
	// designation -> { designation the reporting person must have, service id (0 = any) }
	private static final Map<Integer, int[]> REPORTING_RULES = Map.of(
			3, new int[] { 2, 0 },   // Director        -> CGM
			4, new int[] { 3, 0 },   // Sales TL        -> Director
			5, new int[] { 4, 1 },   // Sales Exec      -> Sales TL, service Sales
			6, new int[] { 3, 0 },   // CRM TL          -> Director
			7, new int[] { 6, 3 },   // CRM Exec        -> CRM TL, service CRM
			8, new int[] { 3, 0 },   // Accounts TL     -> Director
			9, new int[] { 8, 2 },   // Accounts Exec   -> Accounts TL, service Accounts
			10, new int[] { 3, 0 },  // Taxation TL     -> Director
			11, new int[] { 10, 4 }  // Taxation Exec   -> Taxation TL, service Taxation
	);

	public List<UserActiveDTO> getReportingPersons(Integer designationId, Integer excludeUserId) {
		int[] rule = designationId != null ? REPORTING_RULES.get(designationId) : null;
		if (rule == null) {
			return new ArrayList<>(); // System Admin / CGM / unknown: no reporting person
		}
		return loginRepository.findReportingCandidates(rule[0], rule[1], excludeUserId != null ? excludeUserId : 0);
	}
	
	
	
	public RoleEntity getRoleById(int roleId) {

		RoleEntity user = roleRepository.getRoleById(roleId);

		if (user == null) {
			RoleEntity emptyUser = new RoleEntity();
			emptyUser.setModule(getPermissionsByUserId(roleId == 0 ? -1 : roleId));
			return emptyUser;
		}

		int effectiveUserId = "N".equalsIgnoreCase(user.getAdmin()) ? roleId : -1;

		CompletableFuture<List<ModulePermissionDTO>> moduleFuture = CompletableFuture
				.supplyAsync(() -> getPermissionsByUserId(effectiveUserId), taskExecutor);

		CompletableFuture<List<TransactionEntity>> historyFuture = CompletableFuture
				.supplyAsync(() -> getTransactionLogs(1, roleId), taskExecutor);


		CompletableFuture.allOf(moduleFuture, historyFuture)
				.join();

		user.setModule(moduleFuture.join());
		user.setTransactionhistory(historyFuture.join());

		return user;
	}

	private String normalize(String s) {
	    return (s == null || s.trim().isEmpty()) ? null : s.trim();
	}

}