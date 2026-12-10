package com.webelement.taskapp.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import javax.servlet.http.HttpServletRequest;
import javax.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.dto.ApprovalRequest;
import com.webelement.taskapp.entity.ReimbursementEntity;
import com.webelement.taskapp.entity.SettingEntity;
import com.webelement.taskapp.entity.SmtpEntity;
import com.webelement.taskapp.entity.UserLoginEntity;
import com.webelement.taskapp.repo.ReimbursementRepository;
import com.webelement.taskapp.repo.SettingRepository;
import com.webelement.taskapp.repo.SmtpRepo;
import com.webelement.taskapp.repo.UserLoginRepository;
import com.webelement.taskapp.service.MailService;
import com.webelement.taskapp.service.ReimbursementService;

import lombok.AllArgsConstructor;

@RestController
@AllArgsConstructor
@RequestMapping("/admin/reimbursement")
public class ReimbursementController {

	
	private final  ReimbursementService reimbursementService;
	
	private final ReimbursementRepository repository;
	
	
	private final UserLoginRepository userLoginRepository;
	
	private final CommonFunction commonFunction;
	
	
	private final SettingRepository settingRepository;

	
	private final MailService mailService;

	
	private final SmtpRepo smtpRepo;
	
	public static final int HISTORY_MODULE_ID = 24; // replace 0 with your Reimbursement module number

	// Add / Edit (multipart: fields + file)
	@PostMapping(value = "/save", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<?> save(
	        @RequestParam(value = "reimbursementId", required = false) Integer reimbursementId, // null/0 = add, >0 = update
	        @RequestParam("amount") BigDecimal amount,
	        @RequestParam("date") String date,
	        @RequestParam(value = "remarks", required = false) String remarks,
	        @RequestParam("addedBy") Integer addedBy,
	        @RequestParam("loginType") Integer loginType,
	        @RequestParam(value = "status", required = false) Short status,   // <-- add
	        @RequestParam(value = "file", required = false) MultipartFile file,HttpServletRequest httpRequest) {
	    return reimbursementService.saveReimbursement(reimbursementId, amount, date, remarks, addedBy, file,status,loginType,httpRequest);
	}

	// List (page is 1-based)
	@GetMapping("/list")
	public ResponseEntity<?> list(
	    @RequestParam(defaultValue = "1") int page,
	    @RequestParam(defaultValue = "10") int size,
	    @RequestParam(required = false) List<Integer> addedByIds,
	    @RequestParam(defaultValue = "") String remarks,
	    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
	    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
	    @RequestParam(required = false) Short status,
	    @RequestParam(required = false) Short approvalStatus,
	    @RequestParam(defaultValue = "false") boolean includeTeam,
	    @RequestParam(defaultValue = "N") String isAdmin,
	    @RequestParam(required = false) Integer userId) {

	  LocalDate from = (dateFrom != null) ? dateFrom : LocalDate.of(1900, 1, 1);
	  LocalDate to   = (dateTo != null)   ? dateTo   : LocalDate.of(2999, 12, 31);
	  int me = (userId != null) ? userId : -1;


	  if (from.isAfter(to)) {
	    return ResponseEntity.badRequest()
	        .body(Map.of("success", false, "message", "From Date cannot be after To Date"));
	  }

	  boolean adminUser = "Y".equalsIgnoreCase(isAdmin);

	  // a non-admin must always send the users to show (self / team)
	  if (!adminUser && (addedByIds == null || addedByIds.isEmpty())) {
	    return ResponseEntity.status(HttpStatus.FORBIDDEN)
	        .body(Map.of("success", false, "message", "User filter is required"));
	  }

	  // a person was picked: add everyone under them
	  if (includeTeam && addedByIds != null && !addedByIds.isEmpty()) {
	    Set<Integer> all = new LinkedHashSet<>(addedByIds);
	    List<Integer> level = new ArrayList<>(addedByIds);

	    while (!level.isEmpty()) {
	      List<Integer> next = new ArrayList<>(userLoginRepository.findUserIdsByReportingIds(level));
	      next.removeAll(all);   // also stops any reporting loop in the data
	      all.addAll(next);
	      level = next;
	    }
	    addedByIds = new ArrayList<>(all);
	  }

	  // admin with no user picked = show all claims
	  boolean allUsers = adminUser && (addedByIds == null || addedByIds.isEmpty());
	  List<Integer> ids = allUsers ? List.of(-1) : addedByIds; // placeholder so IN is never empty

//	  Pageable pageable = PageRequest.of(Math.max(page, 1) - 1, size,
//	      Sort.by(Sort.Direction.DESC, "reimbursementId"));
	  Pageable pageable = PageRequest.of(Math.max(page, 1) - 1, size);

	  // dates passed as "yyyy-MM-dd" strings (LocalDate.toString() gives exactly this)
	  Page<ReimbursementEntity> result = repository.search(
	      allUsers, ids,me, remarks.trim(), from.toString(), to.toString(),
	      status, approvalStatus, pageable);

	  List<ReimbursementEntity> rows = result.getContent();

	  Set<Integer> userIds = rows.stream()
	      .map(ReimbursementEntity::getAddedBy)
	      .filter(Objects::nonNull)
	      .collect(Collectors.toSet());

	  if (!userIds.isEmpty()) {
	    Map<Integer, String> names = new HashMap<>();
	    for (Object[] o : repository.findNamesByIds(userIds)) {
	      names.put((Integer) o[0], (String) o[1]);
	    }
	    for (ReimbursementEntity r : rows) {
	      r.setAddedByName(names.get(r.getAddedBy()));
	    }
	  }

	  Map<String, Object> data = new HashMap<>();
	  data.put("content", rows);
	  data.put("totalElements", result.getTotalElements());
	  data.put("totalPages", result.getTotalPages());

	  Map<String, Object> body = new HashMap<>();
	  body.put("success", true);
	  body.put("message", "OK");
	  body.put("data", data);

	  return ResponseEntity.ok(body);
	}
	
	
	
	@GetMapping("/{id}")
	public ResponseEntity<?> getById(@PathVariable Integer id) {
		return reimbursementService.getReimbursementById(id);
	}

	// Approve (1) / Reject (2)
	@PutMapping("/approval")
	public ResponseEntity<?> approval(@RequestParam Integer id, @RequestParam Short approvalStatus) {
		return reimbursementService.updateApprovalStatus(id, approvalStatus);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<?> delete(@PathVariable Integer id,HttpServletRequest httpRequest) {
		return reimbursementService.deleteReimbursement(id,httpRequest);
	}

	// View / download the attachment
	@GetMapping("/file/{id}")
	public ResponseEntity<Resource> file(@PathVariable Integer id,
			@RequestParam(defaultValue = "false") boolean download) throws IOException {

		Resource resource = reimbursementService.loadFile(id);
		if (resource == null) {
			return ResponseEntity.notFound().build();
		}
		String fileName = reimbursementService.fileNameOf(id);

		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(reimbursementService.contentTypeOf(fileName)))
				.header(HttpHeaders.CONTENT_DISPOSITION,
						(download ? "attachment" : "inline") + "; filename=\"" + fileName + "\"")
				.header("X-Content-Type-Options", "nosniff")
				.body(resource);
	}
	
	@GetMapping("/team-users")
	public ResponseEntity<?> teamUsers(@RequestParam(defaultValue = "") List<Integer> ids) {
	  List<Map<String, Object>> users = new ArrayList<>();

	  if (!ids.isEmpty()) {
	    for (Object[] o : repository.findNamesByIds(ids)) {
	      Map<String, Object> m = new HashMap<>();
	      m.put("userId", o[0]);
	      m.put("name", o[1]);
	      users.add(m);
	    }
	  }

	  Map<String, Object> body = new HashMap<>();
	  body.put("success", true);
	  body.put("message", "OK");
	  body.put("data", users);
	  return ResponseEntity.ok(body);
	}
	
//	@PutMapping("/approval/{id}")
//	@Transactional
//	public ResponseEntity<Map<String, Object>> updateApproval(
//	        @PathVariable Integer id,
//	        @RequestBody ApprovalRequest request,
//	        HttpServletRequest httpRequest) {
//
//	    Short action = request.getStatus();
//	    Integer userId = request.getUserId();
//
//	    String remarks = request.getRemarks() == null
//	            ? ""
//	            : request.getRemarks().trim();
//
//	    // Validate approval status
//	    if (action == null || (action != 1 && action != 2)) {
//	        return reply(HttpStatus.BAD_REQUEST, false,
//	                "Invalid approval status.");
//	    }
//
//	    // Validate user
//	    if (userId == null) {
//	        return reply(HttpStatus.BAD_REQUEST, false,
//	                "User is required.");
//	    }
//
//	    // Remarks mandatory for rejection
//	    if (action == 2 && remarks.isEmpty()) {
//	        return reply(HttpStatus.BAD_REQUEST, false,
//	                "Remarks are required to reject.");
//	    }
//
//	    // Remarks length validation
//	    if (remarks.length() > 500) {
//	        return reply(HttpStatus.BAD_REQUEST, false,
//	                "Remarks cannot exceed 500 characters.");
//	    }
//
//	    // Find reimbursement claim
//	    ReimbursementEntity claim = repository.findById(id).orElse(null);
//
//	    if (claim == null || Objects.equals(claim.getStatus(), 3)) {
//	        return reply(HttpStatus.NOT_FOUND, false,
//	                "Reimbursement not found.");
//	    }
//
//	    // Get designation ID from database
//	    Integer designationId =
//	    		userLoginRepository.findDesignationIdByUserId(userId);
//
//	    // Prevent self-approval except designation ID 2
//	    if (Objects.equals(claim.getAddedBy(), userId)
//	            && !Objects.equals(designationId, 2)) {
//
//	        return reply(HttpStatus.FORBIDDEN, false,
//	                "You cannot approve or reject your own claim.");
//	    }
//
//	    // Update approval
//	    int updated = repository.updateApproval(id, action, remarks);
//
//	    if (updated == 0) {
//	        return reply(HttpStatus.CONFLICT, false,
//	                "This claim is no longer pending.");
//	    }
//
//	    // Save history
//	    String historyAction = action == 1
//	            ? "Reimbursement Approved"
//	            : "Reimbursement Rejected";
//
//	    commonFunction.createHistoryAccess(
//	            userId,
//	            commonFunction.resolveClientIp(httpRequest),
//	            commonFunction.getLocalIp(),
//	            historyAction,
//	            24,
//	            id,
//	            -1
//	    );
//
//	    return reply(
//	            HttpStatus.OK,
//	            true,
//	            action == 1
//	                    ? "Reimbursement approved."
//	                    : "Reimbursement rejected."
//	    );
//	}

	private ResponseEntity<Map<String, Object>> reply(HttpStatus code, boolean success, String message) {
	    return ResponseEntity.status(code).body(Map.of("success", success, "message", message));
	}
	
	
	// Summary (one row per user)
	@GetMapping("/summary")
	public ResponseEntity<?> summary(
	    @RequestParam(required = false) List<Integer> addedByIds,
	    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
	    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
	    @RequestParam(defaultValue = "false") boolean includeTeam,
	    @RequestParam(defaultValue = "N") String isAdmin) {

	  LocalDate from = (dateFrom != null) ? dateFrom : LocalDate.of(1900, 1, 1);
	  LocalDate to   = (dateTo != null)   ? dateTo   : LocalDate.of(2999, 12, 31);

	  if (from.isAfter(to)) {
	    return ResponseEntity.badRequest()
	        .body(Map.of("success", false, "message", "From Date cannot be after To Date"));
	  }

	  boolean adminUser = "Y".equalsIgnoreCase(isAdmin);
	  if (!adminUser && (addedByIds == null || addedByIds.isEmpty())) {
	    return ResponseEntity.status(HttpStatus.FORBIDDEN)
	        .body(Map.of("success", false, "message", "User filter is required"));
	  }

	  if (includeTeam && addedByIds != null && !addedByIds.isEmpty()) {
	    addedByIds = expandTeam(addedByIds);
	  }

	  boolean allUsers = adminUser && (addedByIds == null || addedByIds.isEmpty());
	  List<Integer> ids = allUsers ? List.of(-1) : addedByIds;

	  List<Object[]> raw = repository.summary(allUsers, ids, from.toString(), to.toString());

	  Set<Integer> userIds = raw.stream().map(o -> (Integer) o[0])
	      .filter(Objects::nonNull).collect(Collectors.toSet());
	  Map<Integer, String> names = new HashMap<>();
	  if (!userIds.isEmpty()) {
	    for (Object[] o : repository.findNamesByIds(userIds)) {
	      names.put((Integer) o[0], (String) o[1]);
	    }
	  }

	  List<Map<String, Object>> rows = new ArrayList<>();
	  for (Object[] o : raw) {
	    Integer uid = (Integer) o[0];
	    Map<String, Object> m = new LinkedHashMap<>();
	    m.put("addedBy", uid);
	    m.put("addedByName", names.get(uid));
	    m.put("totalRequest", ((Number) o[1]).longValue());
	    m.put("amount", new BigDecimal(o[2].toString()));
	    m.put("approvedCount", ((Number) o[3]).longValue());
	    m.put("pendingCount", ((Number) o[4]).longValue());
	    m.put("rejectedCount", ((Number) o[5]).longValue());
	    m.put("approvedAmount", new BigDecimal(o[6].toString()));
	    m.put("pendingAmount", new BigDecimal(o[7].toString()));
	    m.put("rejectedAmount", new BigDecimal(o[8].toString()));
	    rows.add(m);
	  }
	  rows.sort(Comparator.comparing(m -> String.valueOf(m.get("addedByName")).toLowerCase()));

	  Map<String, Object> body = new HashMap<>();
	  body.put("success", true);
	  body.put("message", "OK");
	  body.put("data", rows);
	  return ResponseEntity.ok(body);
	}

	// shared by list() and summary(): the picked users plus everyone under them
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
	
	// Team tree: returns userId, name, reportingId for the given ids
	@GetMapping("/team-tree")
	public ResponseEntity<?> teamTree(@RequestParam List<Integer> ids) {
	  Set<Integer> idSet = new LinkedHashSet<>(ids);
	  Map<Integer, Integer> parentOf = new HashMap<>();

	  // direct reports of each id (uses your existing repository method)
	  for (Integer parent : idSet) {
	    for (Integer child : userLoginRepository.findUserIdsByReportingIds(List.of(parent))) {
	      if (idSet.contains(child)) {
	        parentOf.put(child, parent);
	      }
	    }
	  }

	  Map<Integer, String> names = new HashMap<>();
	  if (!idSet.isEmpty()) {
	    for (Object[] o : repository.findNamesByIds(idSet)) {
	      names.put((Integer) o[0], (String) o[1]);
	    }
	  }

	  List<Map<String, Object>> rows = new ArrayList<>();
	  for (Integer id : idSet) {
	    Map<String, Object> m = new LinkedHashMap<>();
	    m.put("userId", id);
	    m.put("name", names.get(id));
	    m.put("reportingId", parentOf.get(id)); // null if the manager is outside this list
	    rows.add(m);
	  }

	  Map<String, Object> body = new HashMap<>();
	  body.put("success", true);
	  body.put("message", "OK");
	  body.put("data", rows);
	  return ResponseEntity.ok(body);
	}
	
	
	@PutMapping("/approval/{id}")
	@Transactional
	public ResponseEntity<Map<String, Object>> updateApproval(
	        @PathVariable Integer id,
	        @RequestBody ApprovalRequest request,
	        HttpServletRequest httpRequest) {

	    Short action = request.getStatus();
	    Integer userId = request.getUserId();

	    String remarks = request.getRemarks() == null
	            ? ""
	            : request.getRemarks().trim();

	    if (action == null || (action != 1 && action != 2)) {
	        return reply(HttpStatus.BAD_REQUEST, false,
	                "Invalid approval status.");
	    }

	    if (userId == null) {
	        return reply(HttpStatus.BAD_REQUEST, false,
	                "User is required.");
	    }

	    if (action == 2 && remarks.isEmpty()) {
	        return reply(HttpStatus.BAD_REQUEST, false,
	                "Remarks are required to reject.");
	    }

	    if (remarks.length() > 500) {
	        return reply(HttpStatus.BAD_REQUEST, false,
	                "Remarks cannot exceed 500 characters.");
	    }

	    ReimbursementEntity claim = repository.findById(id).orElse(null);

	    if (claim == null || Objects.equals(claim.getStatus(), 3)) {
	        return reply(HttpStatus.NOT_FOUND, false,
	                "Reimbursement not found.");
	    }

	 // Get designation ID from database
	    Integer designationId =
	            userLoginRepository.findDesignationIdByUserId(userId);

	    // Admin (1) and designation 2 can approve/reject any claim, including their own
	    boolean canApproveAny = Objects.equals(designationId, 1)
	            || Objects.equals(designationId, 2);

	    // Everyone else cannot act on their own claim
	    if (Objects.equals(claim.getAddedBy(), userId) && !canApproveAny) {
	        return reply(HttpStatus.FORBIDDEN, false,
	                "You cannot approve or reject your own claim.");
	    }

	    // Update approval
	    int updated = repository.updateApproval(id, action, remarks);

	    if (updated == 0) {
	        return reply(HttpStatus.CONFLICT, false,
	                "This claim is no longer pending.");
	    }

	    String historyAction = action == 1
	            ? "Reimbursement Approved"
	            : "Reimbursement Rejected";

	    commonFunction.createHistoryAccess(
	            userId,
	            commonFunction.resolveClientIp(httpRequest),
	            commonFunction.getLocalIp(),
	            historyAction,
	            24,
	            id,
	            -1
	    );

	    // ================= SEND APPROVAL / REJECTION EMAIL =================

	    sendReimbursementApprovalEmail(claim, action, remarks, userId);

	    return reply(
	            HttpStatus.OK,
	            true,
	            action == 1
	                    ? "Reimbursement approved."
	                    : "Reimbursement rejected."
	    );
	}
	
	private void sendReimbursementApprovalEmail(
        ReimbursementEntity claim,
        Short action,
        String remarks,
        Integer userId) {

    try {

        // Fetch active email settings
        SettingEntity setting = settingRepository
                .findFirstByStatusOrderBySettingIdAsc((short) 1)
                .orElse(null);

        if (setting == null || setting.getEmailIds() == null
                || setting.getEmailIds().trim().isEmpty()) {
            System.out.println("No notification email configured.");
            return;
        }

        // Get email recipients
        String[] to = Arrays.stream(setting.getEmailIds().split(","))
                .map(String::trim)
                .filter(email -> !email.isEmpty())
                .distinct()
                .toArray(String[]::new);

        if (to.length == 0) {
            return;
        }

        // Fetch approver name from t_userlogin
        String approverName = userLoginRepository.findById(userId)
                .map(UserLoginEntity::getFirstName)
                .filter(name -> name != null && !name.trim().isEmpty())
                .orElse("Unknown User");
        
     

        // Fetch claim-by name (the user who added the claim)
        String claimBy = claim.getAddedBy() == null
                ? "Unknown User"
                : userLoginRepository.findById(claim.getAddedBy())
                    .map(UserLoginEntity::getFirstName)
                    .filter(name -> name != null && !name.trim().isEmpty())
                    .orElse("Unknown User");

        // Claim date (dd-MM-yyyy)
        String claimDate = claim.getDate() != null
                ? claim.getDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
                : "";

        // Get reimbursement amount
        String amount = claim.getAmount() != null
                ? claim.getAmount().toPlainString()
                : "0";

        String statusText = action == 1 ? "Approved" : "Rejected";

//        String subject = "Reimbursement Claim ID: "
//                + claim.getReimbursementId() + " - " + statusText;
        
        String subject = "Reimbursement Claim "+ " - "+ statusText;

        // Generate email body
        String mailBody = commonFunction.getReimbursementApprovalMailTemplate(
        		claimDate,
                claimBy,
                statusText,
                remarks,
                approverName,
                amount
        );

        if (mailBody == null || mailBody.trim().isEmpty()) {
            System.err.println("Email template is empty.");
            return;
        }

        // SMTP configuration
        SmtpEntity smtp = smtpRepo.findLatestSmtpDetails();

        if (smtp == null) {
            System.err.println("SMTP configuration not found.");
            return;
        }

        // Send email
        Integer result = mailService.postMailAttach(
                to,
                new String[0],
                new String[0],
                mailBody,
                subject,
                "",
                "",
                -1,
                "",
                smtp
        );

        System.out.println("Reimbursement email result: " + result);

    } catch (Exception e) {
        e.printStackTrace();
    }
}
	
}