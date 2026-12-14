package com.webelement.taskapp.service;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.entity.ReimbursementEntity;
import com.webelement.taskapp.entity.SettingEntity;
import com.webelement.taskapp.entity.SmtpEntity;
import com.webelement.taskapp.entity.TransactionEntity;
import com.webelement.taskapp.repo.ReimbursementRepository;
import com.webelement.taskapp.repo.SettingRepository;
import com.webelement.taskapp.repo.SmtpRepo;

import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
// import your ResponseApi

@Service
@RequiredArgsConstructor
public class ReimbursementService {

	private static final Set<String> ALLOWED_EXT = Set.of("pdf", "jpg", "jpeg", "png");
	private static final long MAX_FILE_SIZE = 5L * 1024 * 1024; // 5 MB
	private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999.99"); // decimal(6,2)

	private static final short STATUS_ACTIVE = 1;
	private static final short STATUS_DELETED = 3;

	private static final short APPROVAL_PENDING = 0;
	private static final short APPROVAL_APPROVED = 1;
	private static final short APPROVAL_REJECTED = 2;

	@Value("${app.reimbursement.upload-dir}")
	private String uploadDir;

	private final ReimbursementRepository reimbursementRepository;
	private final SettingRepository settingRepository;
	private final CommonFunction commonFunction;
	private final MailService mailService;
	private final SmtpRepo smtpRepo;
	
	private BigDecimal getLimitForLoginType(Integer loginType) {
	    if (loginType == null) {
	        return null; // no limit configured
	    }
	    Optional<SettingEntity> opt = settingRepository.findFirstByOrderBySettingIdAsc();
	    if (opt.isEmpty()) {
	        return null;
	    }
	    SettingEntity s = opt.get();

	    Integer limit;
	    switch (loginType) {
	        case 1:
	            limit = s.getAmount1();
	            break;
	        case 2:
	            limit = s.getAmount2();
	            break;
	        case 3:
	            limit = s.getAmount3();
	            break;
	        case 4:
	            limit = s.getAmount4();
	            break;
	        default:
	            limit = null;
	    }
	    return (limit == null || limit <= 0) ? null : BigDecimal.valueOf(limit);
	}

	// ===================== SAVE (ADD / EDIT) =====================
	public ResponseEntity<?> saveReimbursement(Integer reimbursementId, BigDecimal amount, String dateStr,
			String remarks, Integer addedBy, MultipartFile file,Short status,Integer loginType,HttpServletRequest httpRequest) {
		System.out.println("loginType : "+loginType);
		boolean isEdit = reimbursementId != null && reimbursementId > 0;
		
		BigDecimal limit = getLimitForLoginType(loginType);
		System.out.println("limit : "+limit);

		// ---- validations ----
		if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
			return bad("Amount is required and must be greater than 0");
		}
//		if (amount.compareTo(MAX_AMOUNT) > 0) {
//			return bad("Amount cannot be more than " + MAX_AMOUNT);
//		}
//		if (amount.scale() > 2) {
//			return bad("Amount can have at most 2 decimal places");
//		}
		
		// status is only accepted on update: 1 = Active, 2 = Inactive
		if (isEdit && status != null && status != 1 && status != 2) {
		    return bad("Invalid status");
		}

		LocalDate localDate;
		try {
			localDate = LocalDate.parse(dateStr); // yyyy-MM-dd
		} catch (Exception e) {
			return bad("Valid date is required (yyyy-MM-dd)");
		}
		if (localDate.isAfter(LocalDate.now())) {
			return bad("Date cannot be a future date");
		}

		if (remarks != null && remarks.length() > 500) {
			return bad("Remarks cannot be more than 500 characters");
		}
		if (addedBy == null || addedBy <= 0) {
			return bad("Added by is required");
		}
		
		if (limit != null) {
		    BigDecimal alreadyUsed = reimbursementRepository.sumForMonth(
		            addedBy, localDate, isEdit ? reimbursementId : 0);
		    BigDecimal total = alreadyUsed.add(amount);
		    if (total.compareTo(limit) > 0) {
		        BigDecimal remaining = limit.subtract(alreadyUsed).max(BigDecimal.ZERO);
		        return bad("Monthly limit of " + limit.toPlainString() + " exceeded. "
		                + "Already claimed: " + alreadyUsed.toPlainString()
		                + ", remaining: " + remaining.toPlainString());
		    }
		}

		boolean hasFile = file != null && !file.isEmpty();

		ReimbursementEntity entity;
		String oldFileName = null;

		if (isEdit) {
			Optional<ReimbursementEntity> existing = reimbursementRepository.findById(reimbursementId);
			if (existing.isEmpty() || existing.get().getStatus() == STATUS_DELETED) {
				return bad("Reimbursement not found");
			}
			entity = existing.get();
			if (entity.getApprovalStatus() != null && entity.getApprovalStatus() != APPROVAL_PENDING) {
				return bad("Approved or rejected reimbursement cannot be edited");
			}
			oldFileName = entity.getFileName();
		} else {
			if (!hasFile) {
				return bad("Attachment (pdf or image) is required");
			}
			entity = new ReimbursementEntity();
			entity.setAddedBy(addedBy);
			entity.setApprovalStatus(APPROVAL_PENDING);
			entity.setStatus(STATUS_ACTIVE);
			entity.setRegdate(new Timestamp(System.currentTimeMillis()));
		}

		// ---- file ----
		String newFileName = null;
		if (hasFile) {
			String error = validateFile(file);
			if (error != null) {
				return bad(error);
			}
			try {
				newFileName = storeFile(file);
			} catch (IOException e) {
				e.printStackTrace();
				return ResponseEntity.status(500).body(new ResponseApi<>(false, "Failed to store file", "Error"));
			}
			entity.setFileName(newFileName);
		}

		entity.setAmount(amount);
		entity.setDate(localDate);
		entity.setRemarks(remarks == null ? null : remarks.trim());
		if (isEdit && status != null) {
		    entity.setStatus(status);        // new records always stay Active (set earlier as 1)
		}
		entity.setModdate(new Timestamp(System.currentTimeMillis()));

		try {
			ReimbursementEntity saved = reimbursementRepository.save(entity);
			
			addHistory(addedBy, saved.getReimbursementId(),
					isEdit ? "Reimbursement Updated" : "Reimbursement Added", httpRequest);

			// remove the replaced file only after the new record is saved
			if (newFileName != null && oldFileName != null) {
				deleteFileQuietly(oldFileName);
			}
			return ResponseEntity.ok(new ResponseApi<>(true,
					isEdit ? "Reimbursement updated successfully" : "Reimbursement saved successfully",
					saved.getReimbursementId()));
		} catch (Exception e) {
			e.printStackTrace();
			if (newFileName != null) {
				deleteFileQuietly(newFileName); // do not leave an orphan file
			}
			return ResponseEntity.status(500).body(new ResponseApi<>(false, "Failed to save reimbursement", "Error"));
		}
	}

	// ===================== LIST =====================
	public ResponseEntity<?> getReimbursementList(int page, int size, Integer addedBy, Short approvalStatus) {
		Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 100),
				Sort.by(Sort.Direction.DESC, "reimbursementId"));

		Page<ReimbursementEntity> result;
		if (addedBy != null && approvalStatus != null) {
			result = reimbursementRepository.findByStatusNotAndAddedByAndApprovalStatus(STATUS_DELETED, addedBy,
					approvalStatus, pageable);
		} else if (addedBy != null) {
			result = reimbursementRepository.findByStatusNotAndAddedBy(STATUS_DELETED, addedBy, pageable);
		} else if (approvalStatus != null) {
			result = reimbursementRepository.findByStatusNotAndApprovalStatus(STATUS_DELETED, approvalStatus,
					pageable);
		} else {
			result = reimbursementRepository.findByStatusNot(STATUS_DELETED, pageable);
		}
		return ResponseEntity.ok(new ResponseApi<>(true, "Success", result));
	}

	// ===================== GET BY ID =====================
	public ResponseEntity<?> getReimbursementById(Integer id) {
		Optional<ReimbursementEntity> opt = reimbursementRepository.findById(id);
		if (opt.isEmpty() || opt.get().getStatus() == STATUS_DELETED) {
			return bad("Reimbursement not found");
		}
		ReimbursementEntity entity = opt.get();

		List<TransactionEntity> history = commonFunction.getTransactionLogs(24, id);
		if (history != null && !history.isEmpty()) {
			entity.setTransactionHistory(history);
		}

		return ResponseEntity.ok(new ResponseApi<>(true, "Success", entity));
	}

	// ===================== APPROVE / REJECT =====================
	public ResponseEntity<?> updateApprovalStatus(Integer id, Short approvalStatus) {
		if (approvalStatus == null || (approvalStatus != APPROVAL_APPROVED && approvalStatus != APPROVAL_REJECTED)) {
			return bad("Invalid approval status");
		}
		Optional<ReimbursementEntity> opt = reimbursementRepository.findById(id);
		if (opt.isEmpty() || opt.get().getStatus() == STATUS_DELETED) {
			return bad("Reimbursement not found");
		}
		ReimbursementEntity entity = opt.get();
		if (entity.getApprovalStatus() != null && entity.getApprovalStatus() != APPROVAL_PENDING) {
			return bad("Reimbursement is already processed");
		}
		entity.setApprovalStatus(approvalStatus);
		entity.setModdate(new Timestamp(System.currentTimeMillis()));
		reimbursementRepository.save(entity);
		return ResponseEntity.ok(new ResponseApi<>(true,
				approvalStatus == APPROVAL_APPROVED ? "Reimbursement approved" : "Reimbursement rejected", id));
	}

	// ===================== DELETE (soft) =====================
	public ResponseEntity<?> deleteReimbursement(Integer id,HttpServletRequest httpRequest) {
		Optional<ReimbursementEntity> opt = reimbursementRepository.findById(id);
		if (opt.isEmpty() || opt.get().getStatus() == STATUS_DELETED) {
			return bad("Reimbursement not found");
		}
		ReimbursementEntity entity = opt.get();
		entity.setStatus(STATUS_DELETED);
		entity.setModdate(new Timestamp(System.currentTimeMillis()));
		reimbursementRepository.save(entity);
//		addHistory(userId, id, "Reimbursement Deleted", httpRequest);
		return ResponseEntity.ok(new ResponseApi<>(true, "Reimbursement deleted successfully", id));
	}

	// ===================== FILE DOWNLOAD / VIEW =====================
	public Resource loadFile(Integer id) throws IOException {
		Optional<ReimbursementEntity> opt = reimbursementRepository.findById(id);
		if (opt.isEmpty() || opt.get().getStatus() == STATUS_DELETED || opt.get().getFileName() == null) {
			return null;
		}
		Path file = resolveSafe(opt.get().getFileName());
		if (file == null || !Files.exists(file)) {
			return null;
		}
		return new UrlResource(file.toUri());
	}

	public String contentTypeOf(String fileName) {
		String ext = extensionOf(fileName);
		switch (ext) {
		case "pdf":
			return "application/pdf";
		case "png":
			return "image/png";
		default:
			return "image/jpeg";
		}
	}

	public String fileNameOf(Integer id) {
		return reimbursementRepository.findById(id).map(ReimbursementEntity::getFileName).orElse(null);
	}

	// ===================== HELPERS =====================
	private String validateFile(MultipartFile file) {
		if (file.getSize() > MAX_FILE_SIZE) {
			return "File size cannot be more than 5 MB";
		}
		String original = file.getOriginalFilename();
		String ext = extensionOf(original);
		if (!ALLOWED_EXT.contains(ext)) {
			return "Only pdf, jpg, jpeg and png files are allowed";
		}
		// check the real file content, not just the extension
		try (InputStream in = file.getInputStream()) {
			byte[] head = in.readNBytes(8);
			if (!matchesSignature(ext, head)) {
				return "File content does not match its type";
			}
		} catch (IOException e) {
			return "Unable to read file";
		}
		return null;
	}

	private boolean matchesSignature(String ext, byte[] h) {
		if (h.length < 4) {
			return false;
		}
		switch (ext) {
		case "pdf":
			return h[0] == 0x25 && h[1] == 0x50 && h[2] == 0x44 && h[3] == 0x46; // %PDF
		case "png":
			return (h[0] & 0xFF) == 0x89 && h[1] == 0x50 && h[2] == 0x4E && h[3] == 0x47;
		case "jpg":
		case "jpeg":
			return (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
		default:
			return false;
		}
	}

	private String storeFile(MultipartFile file) throws IOException {
		Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
		Files.createDirectories(dir);

		String ext = extensionOf(file.getOriginalFilename());
		String storedName = UUID.randomUUID().toString().replace("-", "") + "." + ext; // never use the user's name

		Path target = dir.resolve(storedName).normalize();
		if (!target.startsWith(dir)) {
			throw new IOException("Invalid path");
		}
		try (InputStream in = file.getInputStream()) {
			Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
		}
		return storedName;
	}

	private Path resolveSafe(String fileName) {
		Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
		Path file = dir.resolve(fileName).normalize();
		return file.startsWith(dir) ? file : null;
	}

	private void deleteFileQuietly(String fileName) {
		try {
			Path file = resolveSafe(fileName);
			if (file != null) {
				Files.deleteIfExists(file);
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	private String extensionOf(String name) {
		if (name == null || !name.contains(".")) {
			return "";
		}
		return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
	}

	private ResponseEntity<?> bad(String message) {
		return ResponseEntity.badRequest().body(new ResponseApi<>(false, message, "Invalid"));
	}
	
	
	private void addHistory(Integer userId, Integer recordId, String action, HttpServletRequest request) {
		try {
			commonFunction.createHistoryAccess(userId, commonFunction.resolveClientIp(request),
					commonFunction.getLocalIp(), action, 24, recordId, -1);
		} catch (Exception e) {
			e.printStackTrace(); // the claim is already saved, so don't report it as failed
		}
	}
	
	
	
	
}