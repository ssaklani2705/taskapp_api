package com.webelement.taskapp.service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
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

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.webelement.taskapp.Exceptions.ApiException;
import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.dto.ApiResponse;
import com.webelement.taskapp.dto.ModulePermissionDTO;
import com.webelement.taskapp.dto.RoleResponse;
import com.webelement.taskapp.dto.UserActiveDTO;
import com.webelement.taskapp.dto.UserClientCountDTO;
import com.webelement.taskapp.dto.UserInfo;
import com.webelement.taskapp.entity.ClientEntity;
import com.webelement.taskapp.entity.CompanyEntity;
import com.webelement.taskapp.entity.CompanyShiftEntity;
import com.webelement.taskapp.entity.DepartmentEntity;
import com.webelement.taskapp.entity.DesignationEntity;
import com.webelement.taskapp.entity.MailLogEntity;
import com.webelement.taskapp.entity.PermissionEntity;
import com.webelement.taskapp.entity.RoleEntity;
import com.webelement.taskapp.entity.ServiceEntity;
import com.webelement.taskapp.entity.SmtpEntity;
import com.webelement.taskapp.entity.TaskCategoryEntity;
import com.webelement.taskapp.entity.TaskEntity;
import com.webelement.taskapp.entity.TransactionEntity;
import com.webelement.taskapp.entity.UserLoginEntity;
import com.webelement.taskapp.repo.ClientRepository;
import com.webelement.taskapp.repo.CompanyRepo;
import com.webelement.taskapp.repo.CompanyShiftRepo;
import com.webelement.taskapp.repo.DepartmentRepository;
import com.webelement.taskapp.repo.DesignationRepository;
import com.webelement.taskapp.repo.MailLogRepo;
import com.webelement.taskapp.repo.PermissionRepo;
import com.webelement.taskapp.repo.RoleRepository;
import com.webelement.taskapp.repo.ServiceRepo;
import com.webelement.taskapp.repo.SmtpRepo;
import com.webelement.taskapp.repo.TaskCategoryRepository;
import com.webelement.taskapp.repo.TaskRepository;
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

	private final MailLogRepo mailLogRepo;
	private final Executor taskExecutor;
	// with the other final fields (Lombok @RequiredArgsConstructor injects them)
	private final RoleRepository roleRepository;
	private final ServiceRepo serviceRepository;

	private final CompanyRepo companyRepository;
	@Value("${paths:}")
	private String paths;
	@Value("${file_maillog:}")
	private String file_maillog;

	@Value("${client_file_path:}")
	private String uploadBasePath;

	private final ClientRepository clientRepository;
	private final CompanyShiftRepo companyShiftRepository;

	private final MailService mailService;

	private final SmtpRepo smtpRepo;
	private final TaskRepository taskRepository;

	private HttpServletRequest httpRequest;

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
			int designationId, int weeklyOff, Integer companyId, Integer shiftId, Integer roleId, Integer serviceId,
			Integer reportingPersonId) {

		Page<UserInfo> pageData = loginRepository.findBasicUserInfo(PageRequest.of(page, size), statusIndex, search,
				departmentId, designationId, weeklyOff, companyId, shiftId, roleId, serviceId, reportingPersonId);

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

	@Transactional
	public ResponseEntity<ResponseApi<String>> deleteUser(int userId, int createdBy) {

		validateUserDeletion(userId);

		if (loginRepository.deleteUser(3, userId) == 0) {
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to delete user");
		}

		commonFunction.createHistoryAccess(createdBy, commonFunction.resolveClientIp(httpRequest),
				commonFunction.getLocalIp(), "User Deleted", 1, userId, -1);

		return ResponseEntity.ok(new ResponseApi<>(true, "User deleted successfully", null));
	}

	private void validateUserDeletion(int userId) {

		// user not found
		UserLoginEntity user = loginRepository.findById(userId)
				.orElseThrow(() -> ApiException.notFound("User not found"));

		// manager assigned
		if (clientRepository.existsByManagerId(userId)) {
			throw ApiException.badRequest(
					"User cannot be deleted because the user is assigned as a manager to one or more clients.");
		}

//		 Integer roleId = user.getRoleId();
//		    String roleName = roleRepository.findById(roleId)
//		            .map(RoleEntity::getName)
//		            .orElse("Unknown role");
//		    

//		List<String> clients = clientRepository.findClientsByExecutiveOrTl(userId).stream()
//				.map(ClientEntity::getName).collect(Collectors.toList());

		// open task assignments
//		Short closedStatus = 3; // use your "closed" status value
//		List<String> tasks = taskRepository.findOpenTasksByUser(userId).stream().map(t-> t.getTitle() +" - "+ t.getClient().getName()).collect(Collectors.toList());
//
//		Map<String, List<String>> data = new LinkedHashMap<>();
//		data.put("clients", clients);
//		data.put("tasks", tasks);
//
//		if (!tasks.isEmpty()) {
//			throw ApiException.conflictedException("Please re-assign or close the assigned task.", data);
//		}

//		if (!clients.isEmpty()) {
//			throw ApiException.conflictedException("User is assigned to clients. Do you want to delete?", data);
//		}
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
				.map(obj -> ModulePermissionDTO.builder().userId(toInt(obj, 0)).moduleId(toInt(obj, 1))
						.name(toStr(obj, 2)).type(toInt(obj, 3)).addPer(toStr(obj, 4)).editPer(toStr(obj, 5))
						.deletePer(toStr(obj, 6)).approvePer(toStr(obj, 7)).adminApprovePer(toStr(obj, 8))
						.viewPer(toStr(obj, 9)).exportExcel(toStr(obj, 10)).sequence(toInt(obj, 11)).build())
				.sorted(Comparator
						.comparing(ModulePermissionDTO::getType, Comparator.nullsLast(Comparator.naturalOrder()))
						.thenComparing(ModulePermissionDTO::getSequence,
								Comparator.nullsLast(Comparator.naturalOrder()))
						.thenComparing(ModulePermissionDTO::getName,
								Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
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
			userRequest.setServiceId(null); // never store a stale service for these designations
		} else if (userRequest.getServiceId() == null || userRequest.getServiceId() <= 0) {
			return ResponseEntity.badRequest().body(new ResponseApi<>(false, "Service is required", "Invalid"));
		}

		// ---- reporting person ----
		Integer designation = userRequest.getDesignationId();
		if (designation != null && REPORTING_RULES.containsKey(designation)) {
			Integer rp = userRequest.getReportingPersonId();
			if (rp == null || rp <= 0) {
				return ResponseEntity.badRequest()
						.body(new ResponseApi<>(false, "Reporting Person is required", "Invalid"));
			}
			boolean allowed = getReportingPersons(designation, userRequest.getUserId()).stream()
					.anyMatch(u -> u.getUserId() == rp.intValue());
			if (!allowed) {
				return ResponseEntity.badRequest().body(
						new ResponseApi<>(false, "Invalid Reporting Person for the selected designation", "Invalid"));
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
		String password = null;
		if (!isEdit) {

			String fNameRaw = userRequest.getFirstName(); // e.g. "Sunil Saklani" or "Sunil"
			String fName = "";
			// Handle null / empty
			if (fNameRaw != null && !fNameRaw.trim().isEmpty()) {
				// Get only first word
				String firstWord = fNameRaw.trim().split("\\s+")[0];

				// Capitalize first letter, lower rest
				fName = firstWord.substring(0, 1).toUpperCase() + firstWord.substring(1).toLowerCase();

				// Append @123
				fName = fName + "@123";
			}

			password = fName;
			uid = createUser(userRequest, password, 0);

			// Optionally send welcome/reset email
			String ip = commonFunction.resolveClientIp(httpRequest);
			String subject = "Task App :: Login Credentials";
			int type = 1;

			sendUserCreationEmail(userRequest, password, uid, ip, subject, type);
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

	/**
	 * Single department: prefer departmentId, fall back to first of departmentIds.
	 */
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

	int uid;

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
//			user.setPassword(commonFunction.cipher(password)); // keep your encryption logic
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

			user.setGreatHrEmpId(greatHr); // <-- add here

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
		if (greatHr != null
				&& loginRepository.existsByGreatHrEmpIdIgnoreCaseAndUserIdNot(greatHr, request.getUserId())) {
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

		existing.setGreatHrEmpId(greatHr); // <-- add here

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

	// designation -> { designation the reporting person must have, service id (0 =
	// any) }
	private static final Map<Integer, int[]> REPORTING_RULES = Map.of(3, new int[] { 2, 0 }, // Director -> CGM
			4, new int[] { 3, 0 }, // Sales TL -> Director
			5, new int[] { 4, 1 }, // Sales Exec -> Sales TL, service Sales
			6, new int[] { 3, 0 }, // CRM TL -> Director
			7, new int[] { 6, 3 }, // CRM Exec -> CRM TL, service CRM
			8, new int[] { 3, 0 }, // Accounts TL -> Director
			9, new int[] { 8, 2 }, // Accounts Exec -> Accounts TL, service Accounts
			10, new int[] { 3, 0 }, // Taxation TL -> Director
			11, new int[] { 10, 4 } // Taxation Exec -> Taxation TL, service Taxation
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

		CompletableFuture.allOf(moduleFuture, historyFuture).join();

		user.setModule(moduleFuture.join());
		user.setTransactionhistory(historyFuture.join());

		return user;
	}

	private String normalize(String s) {
		return (s == null || s.trim().isEmpty()) ? null : s.trim();
	}

	public List<UserActiveDTO> getAllReportingPersons() {
		// rule[0] is the designation a reporting person must have: 2, 3, 4, 6, 8, 10
		Set<Integer> designationIds = REPORTING_RULES.values().stream().map(rule -> rule[0])
				.collect(Collectors.toSet());

		return loginRepository.findAllReportingCandidates(designationIds);
	}

	// designations that are not tied to a service: always shown (CGM)
//	private static final Set<Integer> SERVICE_INDEPENDENT_REPORTING_DESIGNATIONS = Set.of(2);
//	public List<UserActiveDTO> getAllReportingPersons(Integer serviceId) {
//	    // 2 CGM, 3 Director, 4 / 6 / 8 / 10 TLs
//	    Set<Integer> designationIds = REPORTING_RULES.values().stream()
//	            .map(rule -> rule[0])
//	            .collect(Collectors.toSet());
//
//	    return loginRepository.findAllReportingCandidates(designationIds,
//	            SERVICE_INDEPENDENT_REPORTING_DESIGNATIONS,
//	            serviceId == null ? 0 : serviceId);
//	}
//	public List<UserActiveDTO> getAllReportingPersons(Integer serviceId) {
//	    // every designation that can be a reporting person: 2, 3, 4, 6, 8, 10
//	    Set<Integer> designationIds = REPORTING_RULES.values().stream()
//	            .map(rule -> rule[0])
//	            .collect(Collectors.toSet());
//
//	    // designations tied to one service (the TLs): rule[1] != 0
//	    Set<Integer> serviceSpecific = REPORTING_RULES.values().stream()
//	            .filter(rule -> rule[1] != 0)
//	            .map(rule -> rule[0])
//	            .collect(Collectors.toSet());
//
//	    // not tied to a service (CGM, Director): always shown
//	    Set<Integer> common = new HashSet<>(designationIds);
//	    common.removeAll(serviceSpecific);
//
//	    return loginRepository.findAllReportingCandidates(designationIds, common,
//	            serviceId == null ? 0 : serviceId);
//	}

	private static final int DIRECTOR_DESIGNATION_ID = 3;
	private static final Set<Integer> SERVICE_INDEPENDENT_REPORTING_DESIGNATIONS = Set.of(2);

	// selected service -> services whose Directors are also shown
	// Taxation (4) also shows the Accounts (2) Director (Gitanjali)
	private static final Map<Integer, Set<Integer>> DIRECTOR_SERVICE_SHARING = Map.of(4, Set.of(4, 2));

	public List<UserActiveDTO> getAllReportingPersons(Integer serviceId) {
		int sid = serviceId == null ? 0 : serviceId;

		Set<Integer> designationIds = REPORTING_RULES.values().stream().map(rule -> rule[0])
				.collect(Collectors.toSet());

		Set<Integer> directorServiceIds = DIRECTOR_SERVICE_SHARING.getOrDefault(sid, Set.of(sid));

		return loginRepository.findAllReportingCandidates(designationIds, SERVICE_INDEPENDENT_REPORTING_DESIGNATIONS,
				DIRECTOR_DESIGNATION_ID, directorServiceIds, sid);
	}

	private int sendUserCreationEmail(UserLoginEntity userRequest, String password, int uid, String ip, String subject,
			int type) throws Exception {
		String usernameN = userRequest.getEmail();
		int ccv = 0;
		if (usernameN != null && !usernameN.isEmpty()) {
			String websitePath = paths;
//			String link = websitePath + "recoapp/Forgotpassword?emailId=" + commonFunction.cipher(usernameN)
			String link = websitePath + "forgot-password?emailId=" + commonFunction.cipher(usernameN) + "&userId="
					+ commonFunction.cipher(Integer.toString(uid));
			String mailBody = commonFunction.getForgotMessageCreate(userRequest.getFirstName(), link, websitePath);
			String filePath = commonFunction.createFolder(file_maillog);
			String fname = commonFunction.writeHTMLFile(mailBody, file_maillog + "/" + filePath,
					"np-" + System.currentTimeMillis());
			String[] to = { usernameN };
//			String[] to = { "sunil.saklani@webelementinc.com" };
//			to [0]= "sunil.saklani@webelementinc.com";
			String cc[] = new String[0];
			String bcc[] = new String[0];
//			String subject = "";
//			subject = "RECO: Login Credentials";

			SmtpEntity findLatestSmtpDetail = smtpRepo.findLatestSmtpDetails();
//			System.out.println("findLatestSmtpDetail : " + findLatestSmtpDetail);
			ccv = mailService.postMailAttach(to, cc, bcc, mailBody, subject, "", "", -1, "", findLatestSmtpDetail);
			String iplocal = commonFunction.getLocalIp();
			if (ccv > 0) {
				@SuppressWarnings("static-access")
				String linksentdate = commonFunction.getDateAfter(commonFunction.currDate1(), 4, 24,
						"yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm:ss");
//				System.out.println("linksentdate : " + linksentdate);
				updateForgotpasswordlink(userRequest.getEmail(), password, linksentdate);

				createMailLog(type, userRequest.getFirstName(), usernameN, "", "", "", subject, filePath + "/" + fname,
						ip, iplocal, 1);
				// "/" + fname, ipAddrStr, iplocal, 1);

			} else {
				createMailLog(type, userRequest.getFirstName(), usernameN, "", "", "", subject, filePath + "/" + fname,
						ip, iplocal, 2);
			}
		}
		return ccv;
	}

	private void createMailLog(int type, String name, String to, String cc, String bcc, String from, String subject,
			String filename, String ip, String iplocal, int status) {
		MailLogEntity log = new MailLogEntity();
		log.setType(type);
		log.setName(name);
		log.setTo(to);
		log.setCc(cc);
		log.setBcc(bcc);
		log.setFrom(from);
		log.setSubject(subject);
		log.setStatus(status);
		log.setFilename(filename);
		log.setRegDate(LocalDateTime.now());
		log.setModDate(LocalDateTime.now());
		log.setIpAddress(ip);
		log.setLocalIp(iplocal);
		mailLogRepo.save(log);

	}

	public List<UserLoginEntity> readUsersFromExcel(MultipartFile file) throws IOException {

		List<UserLoginEntity> users = new ArrayList<>();

		try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {

			Sheet sheet = workbook.getSheetAt(0);

			if (sheet == null || sheet.getLastRowNum() < 1) {
				throw new IllegalArgumentException("Excel file is empty");
			}

			validateUserExcelHeaders(sheet.getRow(0));

			for (int i = 1; i <= sheet.getLastRowNum(); i++) {

				Row row = sheet.getRow(i);

				if (row == null || isEmptyRow(row)) {
					continue;
				}

				try {
					UserLoginEntity user = new UserLoginEntity();

					user.setExcelRowNumber(i + 1);

					user.setFirstName(toCamelCase(getCellValue(row, 1)));
					user.setEmail(getCellValue(row, 2));
					LocalDate expiryDate = getDateCellValue(row, 3);
					user.setExpiryDate(expiryDate != null ? java.sql.Date.valueOf(expiryDate) : null);
					user.setMobileNo(getCellValue(row, 4));
					user.setTelephone(getCellValue(row, 5));
					user.setGreatHrEmpId(getCellValue(row, 6));

					String departmentName = getCellValue(row, 7);
					user.setDepartmentNameForExcel(departmentName);

					String roleName = getCellValue(row, 8);
					user.setRoleNameForExcel(roleName);

					String designationName = getCellValue(row, 9);
					user.setDesignationNameForExcel(designationName);

					String serviceName = getCellValue(row, 10);
					user.setServiceNameForExcel(serviceName);

					user.setReportingPersonEmailForExcel(getCellValue(row, 11));

					String companyName = getCellValue(row, 12);
					user.setCompanyNameForExcel(companyName);

					user.setShiftNameForExcel(getCellValue(row, 13));

					user.setWeeklyOffNameForExcel(getCellValue(row, 14));

					users.add(user);

				} catch (Exception e) {

					String errorMessage = e.getMessage() != null ? e.getMessage() : "Unknown error";

					throw new IllegalArgumentException("Error at Excel Row " + (i + 1) + ": " + errorMessage, e);
				}
			}
		}

		return users;
	}

	public ApiResponse<List<UserLoginEntity>> saveUsersFromExcel(List<UserLoginEntity> users, Integer userId,
			HttpServletRequest request) {

		List<UserLoginEntity> validUsers = new ArrayList<>();
		List<UserLoginEntity> savedUsers = new ArrayList<>();
		List<Map<String, String>> failedRecords = new ArrayList<>();

		Set<String> excelEmails = new HashSet<>();
		Set<String> excelGreatHrIds = new HashSet<>();

		// Load active master records once.
		List<DepartmentEntity> departments = departmentRepository.findAllActiveDepartments();
		List<DesignationEntity> designations = designationRepository.findByStatusOrderBySequenceAsc(1);
		List<RoleResponse> roles = roleRepository.findActiveRoles();
		List<ServiceEntity> services = serviceRepository.findByStatus(Short.valueOf((short) 1));
		List<CompanyEntity> companies = companyRepository.activeCompany();

		for (UserLoginEntity user : users) {

			List<String> reasons = new ArrayList<>();

			String email = trimValue(user.getEmail()).toLowerCase();
			String greatHr = trimValue(user.getGreatHrEmpId());
			String departmentName = trimValue(user.getDepartmentNameForExcel());
			String roleName = trimValue(user.getRoleNameForExcel());
			String designationName = trimValue(user.getDesignationNameForExcel());
			String serviceName = trimValue(user.getServiceNameForExcel());
			String reportingEmail = trimValue(user.getReportingPersonEmailForExcel()).toLowerCase();
			String companyName = trimValue(user.getCompanyNameForExcel());
			String shiftName = trimValue(user.getShiftNameForExcel());
			String weeklyOffName = trimValue(user.getWeeklyOffNameForExcel());

			try {

				// 1. USER NAME
				if (trimValue(user.getFirstName()).isEmpty()) {
					reasons.add("User Name is required");
				}

				// 2. EMAIL
				if (email.isEmpty()) {
					reasons.add("Email ID is required");
				} else if (!email.matches("^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$".toLowerCase())) {
					reasons.add("Invalid Email ID: " + email);
				} else {
					user.setEmail(email);

					if (loginRepository.checkDuplicacy(0, email) > 0) {
						reasons.add("Email ID already exists: " + email);
					}

					if (!excelEmails.add(email)) {
						reasons.add("Duplicate Email ID in uploaded file: " + email);
					}
				}

				// 3. EXPIRY DATE
				if (user.getExpiryDate() == null) {
					reasons.add("Expiry Date is required");
				} else {
					LocalDate expiryDate = new java.sql.Date(user.getExpiryDate().getTime()).toLocalDate();

					if (expiryDate.isBefore(LocalDate.now(ZoneId.of("Asia/Kolkata")))) {
						reasons.add("Expiry Date cannot be in the past");
					}
				}

				// 4. MOBILE NUMBER
				String mobile = trimValue(user.getMobileNo());

				if (mobile.isEmpty()) {
					reasons.add("Mobile Number is required");
				} else if (!mobile.matches("^[0-9]{1,10}$")) {
					reasons.add("Mobile Number must contain a maximum of 10 digits");
				} else {
					user.setMobileNo(mobile);
				}

				// 5. TELEPHONE NUMBER
				String telephone = trimValue(user.getTelephone());

				if (!telephone.isEmpty() && !telephone.matches("^[0-9]{1,15}$")) {
					reasons.add("Telephone Number must contain a maximum of 15 digits");
				} else {
					user.setTelephone(telephone.isEmpty() ? null : telephone);
				}

				// 6. GREYTHR EMPLOYEE ID
				if (!greatHr.isEmpty()) {
					user.setGreatHrEmpId(greatHr);

					if (loginRepository.existsByGreatHrEmpIdIgnoreCase(greatHr)) {
						reasons.add("greytHR Employee ID already exists: " + greatHr);
					}

					if (!excelGreatHrIds.add(greatHr.toLowerCase())) {
						reasons.add("Duplicate greytHR Employee ID in uploaded file: " + greatHr);
					}
				} else {
					user.setGreatHrEmpId(null);
				}

				// 7. DEPARTMENT
				DepartmentEntity department = null;

				if (departmentName.isEmpty()) {
					reasons.add("Department is required");
				} else {
					department = departments.stream()
							.filter(d -> d.getName() != null && d.getName().equalsIgnoreCase(departmentName))
							.findFirst().orElse(null);

					if (department == null) {
						reasons.add("Invalid or inactive Department: " + departmentName);
					} else {
						user.setDepartmentIdsCsv(String.valueOf(department.getDepartmentId()));
					}
				}

				// 8. ROLE
				RoleResponse role = null;

				if (roleName.isEmpty()) {
					reasons.add("Role is required");
				} else {
					role = roles.stream().filter(r -> r.getName() != null && r.getName().equalsIgnoreCase(roleName))
							.findFirst().orElse(null);

					if (role == null) {
						reasons.add("Invalid or inactive Role: " + roleName);
					} else {
						user.setRoleId(role.getRoleId());
					}
				}

				// 9. DESIGNATION
				DesignationEntity designation = null;

				if (designationName.isEmpty()) {
					reasons.add("Designation is required");
				} else {
					designation = designations.stream()
							.filter(d -> d.getName() != null && d.getName().equalsIgnoreCase(designationName))
							.findFirst().orElse(null);

					if (designation == null) {
						reasons.add("Invalid or inactive Designation: " + designationName);
					} else {
						user.setDesignationId(designation.getDesignationId());
					}
				}

				// 10. SERVICE AND REPORTING PERSON
				Integer designationId = designation != null ? designation.getDesignationId() : null;

				boolean serviceNotNeeded = designationId != null && NO_SERVICE_DESIGNATION_IDS.contains(designationId);

				if (serviceNotNeeded) {

					user.setServiceId(null);
					user.setReportingPersonId(null);

				} else if (designationId != null) {

					int[] reportingRule = REPORTING_RULES.get(designationId);

					// SERVICE
					ServiceEntity service = null;

					if (serviceName.isEmpty()) {
						reasons.add("Service is required");
					} else {
						service = services.stream()
								.filter(s -> s.getName() != null && s.getName().equalsIgnoreCase(serviceName))
								.findFirst().orElse(null);

						if (service == null) {
							reasons.add("Invalid or inactive Service: " + serviceName);
						} else {
							user.setServiceId(service.getServiceId());

							if (reportingRule != null && reportingRule[1] > 0
									&& reportingRule[1] != service.getServiceId()) {
								reasons.add("Selected Service is invalid for Designation: " + designationName);
							}
						}
					}

					// REPORTING PERSON
					if (reportingRule == null) {
						user.setReportingPersonId(null);
						reasons.add("Reporting Person rule is not configured for Designation: " + designationName);

					} else if (reportingEmail.isEmpty()) {
						reasons.add("Reporting Person is required");

					} else if (!reportingEmail.matches("^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$".toLowerCase())) {
						reasons.add("Invalid Reporting Person Email: " + reportingEmail);

					} else {
						Integer reportingDesignationId = reportingRule[0];

						Optional<Integer> reportingUserId = loginRepository
								.findActiveUserIdByEmailAndDesignation(reportingEmail, reportingDesignationId);

						if (!reportingUserId.isPresent()) {
							reasons.add("Reporting Person must be an active user with the required designation: "
									+ reportingEmail);
							user.setReportingPersonId(null);

						} else {
							Integer candidateId = reportingUserId.get();

							boolean allowed = getReportingPersons(designationId, 0).stream()
									.anyMatch(r -> r.getUserId() == candidateId.intValue());

							if (!allowed) {
								reasons.add(
										"Invalid Reporting Person for selected Designation/Service: " + reportingEmail);
								user.setReportingPersonId(null);
							} else {
								user.setReportingPersonId(candidateId);
							}
						}
					}

				} else {
					user.setServiceId(null);
					user.setReportingPersonId(null);
				}

				// 11. COMPANY
				CompanyEntity company = null;

				if (companyName.isEmpty()) {
					reasons.add("Company is required");
				} else {
					company = companies.stream()
							.filter(c -> c.getCompanyName() != null && c.getCompanyName().equalsIgnoreCase(companyName))
							.findFirst().orElse(null);

					if (company == null) {
						reasons.add("Invalid or inactive Company: " + companyName);
					} else {
						user.setCompanyId(company.getCompanyId());
					}
				}

				// 12. SHIFT (OPTIONAL)
				if (shiftName.isEmpty()) {
					user.setShiftId(null);
				} else if (company == null) {
					reasons.add("Shift cannot be validated because Company is invalid");
					user.setShiftId(null);
				} else {
					List<CompanyShiftEntity> shifts = companyRepository.activeCompanyShiftList(company.getCompanyId());

					CompanyShiftEntity shift = shifts.stream()
							.filter(s -> s.getShiftName() != null && s.getShiftName().equalsIgnoreCase(shiftName))
							.findFirst().orElse(null);

					if (shift == null) {
						reasons.add("Invalid or inactive Shift for selected Company: " + shiftName);
						user.setShiftId(null);
					} else {
						user.setShiftId(shift.getShiftId());
					}
				}

				if (weeklyOffName.isEmpty()) {
					user.setWeeklyOff(null);
				} else {
					Integer weeklyOff = getWeeklyOffId(weeklyOffName);

					if (weeklyOff == null) {
						reasons.add("Invalid Weekly off: " + weeklyOffName
								+ ". Allowed values: Sunday, Monday, Tuesday, Wednesday, Thursday, Friday, Saturday");
						user.setWeeklyOff(null);
					} else {
						user.setWeeklyOff(weeklyOff.shortValue());
					}
				}

				user.setStatus((short) 1);

				if (!reasons.isEmpty()) {
					addFailedUserRecord(failedRecords, user, String.join("; ", reasons));
					continue;
				}

				validUsers.add(user);

			} catch (Exception e) {
				String reason = e.getMessage() != null ? e.getMessage() : "Unknown error";
				addFailedUserRecord(failedRecords, user, "Exception: " + reason);
			}
		}

		int emailSentCount = 0;
		int emailFailedCount = 0;

		if (!validUsers.isEmpty()) {

			Timestamp timestamp = new Timestamp(System.currentTimeMillis());

			for (UserLoginEntity user : validUsers) {
				user.setRegDate(timestamp);
				user.setModDate(timestamp);
			}

			savedUsers = loginRepository.saveAll(validUsers);

			String ip = commonFunction.resolveClientIp(request);
			String subject = "Task App :: Login Credentials";
			int type = 1;

			for (UserLoginEntity savedUser : savedUsers) {
				try {
					String firstName = savedUser.getFirstName();
					String password = "";

					if (firstName != null && !firstName.trim().isEmpty()) {
						String firstWord = firstName.trim().split("\\s+")[0];

						password = firstWord.substring(0, 1).toUpperCase() + firstWord.substring(1).toLowerCase();

						password = password + "@123";
					}

					int emailStatus = sendUserCreationEmail(savedUser, password, savedUser.getUserId(), ip, subject,
							type);

					if (emailStatus > 0) {
						emailSentCount++;
					} else {
						emailFailedCount++;
					}

				} catch (Exception e) {
					emailFailedCount++;
					e.printStackTrace();
				}
			}

			System.out.println("User creation emails sent: " + emailSentCount);
			System.out.println("User creation emails failed: " + emailFailedCount);
		}

		for (UserLoginEntity saved : savedUsers) {
			commonFunction.createHistoryAccess(userId, commonFunction.resolveClientIp(request),
					commonFunction.getLocalIp(), "User Added from Excel", 1, saved.getUserId(), -1);
		}

//		String msg = String.format("Users processed. Added: %d, Failed: %d", savedUsers.size(), failedRecords.size());
		String msg = String.format("Users processed. Added: %d, Failed: %d, Emails Sent: %d, Emails Failed: %d",
				savedUsers.size(), failedRecords.size(), emailSentCount, emailFailedCount);

		String downloadPath = null;

		if (!failedRecords.isEmpty()) {
			try {
				String fileName = "failed_users_" + System.currentTimeMillis() + ".xlsx";

				File dir = new File(uploadBasePath);

				if (!dir.exists()) {
					dir.mkdirs();
				}

				String fullPath = uploadBasePath + File.separator + fileName;

				exportFailedUsersToExcel(failedRecords, fullPath);

				downloadPath = ServletUriComponentsBuilder.fromCurrentContextPath().path("/uploads/").path(fileName)
						.toUriString();

				System.out.println("USER PATH: " + uploadBasePath);

			} catch (Exception e) {
				msg += ". Failed to export failed records: " + e.getMessage();
			}
		}

		return new ApiResponse<>(true, msg, savedUsers, downloadPath);
	}

	private void addFailedUserRecord(List<Map<String, String>> failedRecords, UserLoginEntity user, String reason) {

		Map<String, String> map = new LinkedHashMap<>();

		map.put("Excel Row Number", user.getExcelRowNumber() != null ? user.getExcelRowNumber().toString() : "");

		map.put("User Name", trimValue(user.getFirstName()));
		map.put("User Name (Email)", trimValue(user.getEmail()));

		map.put("Expiry Date (DD-MM-YYYY)",
				user.getExpiryDate() != null ? new java.text.SimpleDateFormat("dd-MM-yyyy").format(user.getExpiryDate())
						: "");

		map.put("Mobile Number", trimValue(user.getMobileNo()));
		map.put("Telephone Number", trimValue(user.getTelephone()));
		map.put("greytHR - Employee ID", trimValue(user.getGreatHrEmpId()));

		map.put("Department", trimValue(user.getDepartmentNameForExcel()));
		map.put("Role", trimValue(user.getRoleNameForExcel()));
		map.put("Designation", trimValue(user.getDesignationNameForExcel()));
		map.put("Service", trimValue(user.getServiceNameForExcel()));
		map.put("Reporting Person (Email ID)", trimValue(user.getReportingPersonEmailForExcel()));
		map.put("Company", trimValue(user.getCompanyNameForExcel()));
		map.put("Shift", trimValue(user.getShiftNameForExcel()));
		map.put("Weekly off", trimValue(user.getWeeklyOffNameForExcel()));

		map.put("Import Status", "Unsuccessful");
		map.put("Reason", reason);

		failedRecords.add(map);
	}

	private void exportFailedUsersToExcel(List<Map<String, String>> failedRecords, String fullPath) throws IOException {

		if (failedRecords == null || failedRecords.isEmpty()) {
			return;
		}

		try (Workbook workbook = new XSSFWorkbook()) {

			Sheet sheet = workbook.createSheet("Failed Users");

			List<String> headers = new ArrayList<>(failedRecords.get(0).keySet());

			Row headerRow = sheet.createRow(0);

			for (int c = 0; c < headers.size(); c++) {
				headerRow.createCell(c).setCellValue(headers.get(c));
			}

			for (int r = 0; r < failedRecords.size(); r++) {

				Row row = sheet.createRow(r + 1);
				Map<String, String> record = failedRecords.get(r);

				for (int c = 0; c < headers.size(); c++) {
					String key = headers.get(c);
					row.createCell(c).setCellValue(record.getOrDefault(key, ""));
				}
			}

			for (int c = 0; c < headers.size(); c++) {
				sheet.autoSizeColumn(c);
			}

			File outFile = new File(fullPath);

			if (outFile.getParentFile() != null) {
				outFile.getParentFile().mkdirs();
			}

			try (FileOutputStream fos = new FileOutputStream(outFile)) {
				workbook.write(fos);
			}
		}
	}

	private void validateUserExcelHeaders(Row headerRow) {

		if (headerRow == null) {
			throw new IllegalArgumentException("Excel header row is missing");
		}

		List<String> expectedHeaders = Arrays.asList("Sr No.", "User Name", "User Name (Email)",
				"Expiry Date (DD-MM-YYYY)", "Mobile Number", "Telephone Number", "greytHR - Employee ID", "Department",
				"Role", "Designation", "Service", "Reporting Person (Email ID)", "Company", "Shift", "Weekly off");

		if (headerRow.getLastCellNum() != expectedHeaders.size()) {
			throw new IllegalArgumentException("Invalid Excel column count. Expected: " + expectedHeaders.size()
					+ ", Found: " + headerRow.getLastCellNum());
		}

		for (int i = 0; i < expectedHeaders.size(); i++) {

			String actual = getCellValue(headerRow, i);
			String expected = expectedHeaders.get(i);

			actual = actual == null ? "" : actual.replace("*", "").trim();

			if (!expected.equalsIgnoreCase(actual)) {
				throw new IllegalArgumentException(
						"Invalid Excel header at column " + (i + 1) + ". Expected: " + expected + ", Found: " + actual);
			}
		}
	}

	private String getCellValue(Row row, int cellIndex) {
		Cell cell = row.getCell(cellIndex);

		if (cell == null) {
			return "";
		}

		DataFormatter formatter = new DataFormatter();

		return formatter.formatCellValue(cell).trim();
	}

	private boolean isEmptyRow(Row row) {
		if (row == null) {
			return true;
		}

		for (int i = 0; i < row.getLastCellNum(); i++) {
			Cell cell = row.getCell(i);

			if (cell != null && cell.getCellType() != CellType.BLANK && !getCellValue(row, i).trim().isEmpty()) {
				return false;
			}
		}

		return true;
	}

	private LocalDate getDateCellValue(Row row, int cellIndex) {

		Cell cell = row.getCell(cellIndex);

		if (cell == null || cell.getCellType() == CellType.BLANK) {
			return null;
		}

		if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {

			return DateUtil.getLocalDateTime(cell.getNumericCellValue()).toLocalDate();
		}

		String value = getCellValue(row, cellIndex);

		if (value == null || value.trim().isEmpty()) {
			return null;
		}

		try {
			DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-uuuu")
					.withResolverStyle(ResolverStyle.STRICT);

			return LocalDate.parse(value.trim(), formatter);

		} catch (DateTimeParseException e) {
			throw new IllegalArgumentException(
					"Invalid date at column " + (cellIndex + 1) + ": " + value + ". Expected format DD-MM-YYYY");
		}
	}

	private String toCamelCase(String input) {
		if (input == null || input.trim().isEmpty()) {
			return input;
		}

		return Arrays.stream(input.trim().toLowerCase().split("\\s+"))
				.map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
				.collect(Collectors.joining(" "));
	}

	private Integer getWeeklyOffId(String weeklyOff) {

		if (weeklyOff == null || weeklyOff.trim().isEmpty()) {
			return null;
		}

		switch (weeklyOff.trim().toLowerCase()) {
		case "sunday":
			return 1;
		case "monday":
			return 2;
		case "tuesday":
			return 3;
		case "wednesday":
			return 4;
		case "thursday":
			return 5;
		case "friday":
			return 6;
		case "saturday":
			return 7;
		default:
			return null;
		}
	}

	private String trimValue(String value) {
		return value == null ? "" : value.trim();
	}

	public Page<UserClientCountDTO> getUserClientCounts(int page, int size, String search, Integer serviceId) {

		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "userName"));

		return loginRepository.findUserClientCounts(pageable, search != null ? search.trim() : null, serviceId);
	}
	
	//USER DELETE FUNCTIONALITY

	private static final int ACTIVE = 1;
	private static final int DELETED = 3;

	private final UserLoginRepository repo;

	/** i_taskstatus: 1 Assigned, 2 Assignee Closure, 3 Re-Open, 4 Assignee Re-Closure (5 Assignor Closure = closed) */
	private final List<Short> openStatuses;

//	public UserDeleteService(UserLoginRepository repo,
//			@Value("${app.task.open-statuses:1,2,3,4}") List<Short> openStatuses) {
//		this.repo = repo;
//		this.openStatuses = openStatuses;
//	}
	
	// open = every task status except 5 (final closed)
	private static final List<Short> OPEN_STATUSES =
			Arrays.asList((short) 1, (short) 2, (short) 3, (short) 4);

//	private long countClients(UserLoginEntity user) {
//		if (user.getDesignationId() == null) {
//			return 0;
//		}
//		return repo.countAssignedClients(user.getUserId(), user.getDesignationId());
//	}

	// not readOnly: findForDelete takes a row lock
	@Transactional
	public Map<String, Object> getDeleteInfo(Integer userId) {
		UserLoginEntity user = findUser(userId);

//		long clientCount = countClients(user);
//		long taskCount = repo.countOpenTasks(userId, openStatuses);
//		long userCount = repo.countReportees(userId);
//		boolean needsReassign = clientCount + taskCount + userCount > 0;

		long clientCount = countClients(user);
		long taskCount = repo.countOpenTasks(userId, OPEN_STATUSES);
		long userCount = repo.countReportees(userId);
		boolean needsReassign = clientCount + taskCount + userCount > 0;

		List<Map<String, Object>> candidates = new ArrayList<>();
		if (needsReassign) {
			for (UserLoginEntity c : findCandidates(user)) {
				Map<String, Object> row = new HashMap<>();
				row.put("userId", c.getUserId());
				row.put("firstName", c.getFirstName());
				candidates.add(row);
			}
		}

		Map<String, Object> info = new HashMap<>();
		info.put("userId", userId);
		info.put("userName", user.getFirstName());
		info.put("reportingPersonId", user.getReportingPersonId());
		info.put("clientCount", clientCount);
		info.put("taskCount", taskCount);
		info.put("userCount", userCount);
		info.put("candidates", candidates);
		return info;
	}

	/** Reassigns everything and deletes the user. All or nothing. */
	@Transactional
	public void deleteUser(Integer userId, Integer newUserId, Integer deletedBy) {
		if (userId.equals(deletedBy)) {
			throw new IllegalArgumentException("You cannot delete your own account.");
		}

		UserLoginEntity user = findUser(userId);

		// counted again here: data may have changed since the screen was opened
		long clientCount = countClients(user);
		long taskCount = repo.countOpenTasks(userId, openStatuses);
		long userCount = repo.countReportees(userId);

		if (clientCount + taskCount + userCount > 0) {
			boolean valid = newUserId != null
					&& findCandidates(user).stream().anyMatch(c -> c.getUserId().equals(newUserId));
			if (!valid) {
				throw new IllegalArgumentException("Please select a valid user to take over.");
			}

			if (clientCount > 0) {
				reassignClients(user.getDesignationId(), userId, newUserId);
			}
			if (taskCount > 0) {
				repo.reassignAssignedTo(userId, newUserId, openStatuses);
				repo.reassignAddedBy(userId, newUserId, openStatuses);
				repo.reassignBuddy(userId, newUserId, openStatuses);
			}
			if (userCount > 0) {
				repo.reassignReportees(userId, newUserId);
			}
		}

		repo.deleteUser(DELETED, userId); // soft delete
	}

	private UserLoginEntity findUser(Integer userId) {
		return repo.findForDelete(userId)
				.orElseThrow(() -> new IllegalArgumentException("User not found or already deleted."));
	}

	/** Active users with the same designation under the same reporting person */
	private List<UserLoginEntity> findCandidates(UserLoginEntity user) {
		if (user.getDesignationId() == null) {
			return Collections.emptyList();
		}
		List<UserLoginEntity> list = new ArrayList<>(repo.findByReportingPersonIdAndDesignationIdAndStatusAndUserIdNot(
				user.getReportingPersonId(), user.getDesignationId(), ACTIVE, user.getUserId()));
		list.sort(Comparator.comparing(UserLoginEntity::getFirstName,
				Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
		return list;
	}

	private long countClients(UserLoginEntity user) {
		Integer designationId = user.getDesignationId();
		return designationId == null ? 0 : repo.countAssignedClients(user.getUserId(), designationId);
	}

	/** only called when countClients is above 0, so designationId is 6 to 9 */
	private void reassignClients(int designationId, Integer userId, Integer newUserId) {
		switch (designationId) {
		case 6:
			repo.reassignCrmTl(userId, newUserId);
			break;
		case 7:
			repo.reassignCrmExecutive(userId, newUserId);
			break;
		case 8:
			repo.reassignAccountTl(userId, newUserId);
			break;
		case 9:
			repo.reassignAccountExecutive(userId, newUserId);
			break;
		default:
			throw new IllegalStateException("No client column for designation " + designationId);
		}
	}
	
}