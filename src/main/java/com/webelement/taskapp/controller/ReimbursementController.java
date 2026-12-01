package com.webelement.taskapp.controller;

import java.io.IOException;
import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.webelement.taskapp.service.ReimbursementService;

@RestController
@RequestMapping("/admin/reimbursement")
public class ReimbursementController {

	@Autowired
	private ReimbursementService reimbursementService;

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
			@RequestParam(required = false) Short approvalStatus) {
		return reimbursementService.getReimbursementList(page, size, addedBy, approvalStatus);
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
}