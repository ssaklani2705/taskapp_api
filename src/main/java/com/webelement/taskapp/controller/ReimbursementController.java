package com.webelement.taskapp.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.webelement.taskapp.entity.ReimbursementEntity;
import com.webelement.taskapp.repo.ReimbursementRepository;
import com.webelement.taskapp.repo.UserLoginRepository;
import com.webelement.taskapp.service.ReimbursementService;

@RestController
@RequestMapping("/admin/reimbursement")
public class ReimbursementController {

	@Autowired
	private ReimbursementService reimbursementService;
	@Autowired
	private ReimbursementRepository repository;
	
	@Autowired
	private UserLoginRepository userLoginRepository;

	// Add / Edit (multipart: fields + file)
	@PostMapping(value = "/save", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<?> save(
	        @RequestParam(value = "reimbursementId", required = false) Integer reimbursementId, // null/0 = add, >0 = update
	        @RequestParam("amount") BigDecimal amount,
	        @RequestParam("date") String date,
	        @RequestParam(value = "remarks", required = false) String remarks,
	        @RequestParam("addedBy") Integer addedBy,
	        @RequestParam(value = "status", required = false) Short status,   // <-- add
	        @RequestParam(value = "file", required = false) MultipartFile file) {
	    return reimbursementService.saveReimbursement(reimbursementId, amount, date, remarks, addedBy, file,status);
	}

	// List (page is 1-based)
	@GetMapping("/list")
	public ResponseEntity<?> list(
	    @RequestParam(defaultValue = "1") int page,
	    @RequestParam(defaultValue = "10") int size,
	    @RequestParam(required = false) Integer addedBy,
	    @RequestParam(defaultValue = "") String remarks,
	    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
	    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
	    @RequestParam(required = false) Short status,
	    @RequestParam(required = false) Short approvalStatus) {

	  LocalDate from = (dateFrom != null) ? dateFrom : LocalDate.of(1900, 1, 1);
	  LocalDate to   = (dateTo != null)   ? dateTo   : LocalDate.of(2999, 12, 31);

	  if (from.isAfter(to)) {
	    return ResponseEntity.badRequest()
	        .body(Map.of("success", false, "message", "From Date cannot be after To Date"));
	  }

	  // start of the From day, and start of the day AFTER To (so the To date is fully included)
	  Date fromDate   = Date.from(from.atStartOfDay(ZoneId.systemDefault()).toInstant());
	  Date toNextDate = Date.from(to.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant());

	  Pageable pageable = PageRequest.of(Math.max(page, 1) - 1, size,
	      Sort.by(Sort.Direction.DESC, "reimbursementId"));
	  
	 

	  Page<ReimbursementEntity> result =
	      repository.search(addedBy, remarks.trim(), fromDate, toNextDate, status, approvalStatus, pageable);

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
	  data.put("content", result.getContent());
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
	public ResponseEntity<?> delete(@PathVariable Integer id) {
		return reimbursementService.deleteReimbursement(id);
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
}