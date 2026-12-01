package com.webelement.taskapp.service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.servlet.http.HttpServletRequest;
import javax.transaction.Transactional;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import com.webelement.taskapp.Exceptions.ClientValidationException;
import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.dto.ApiResponse;
import com.webelement.taskapp.dto.ClientDTO;
import com.webelement.taskapp.dto.UserActiveDTO;
import com.webelement.taskapp.entity.ClientEntity;
import com.webelement.taskapp.entity.StateEntity;
import com.webelement.taskapp.entity.TransactionEntity;
import com.webelement.taskapp.entity.UserLoginEntity;
import com.webelement.taskapp.repo.ClientRepository;
import com.webelement.taskapp.repo.PlanRepo;
import com.webelement.taskapp.repo.StateRepository;
import com.webelement.taskapp.repo.UserLoginRepository;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClientService {

	private final ClientRepository clientRepository;
	private final StateRepository stateRepository;
	private final UserLoginRepository userLoginRepository;
	private final PlanRepo planRepo;
	private final CommonFunction commonFunction;

	@Value("${client_file_path}")
	private String uploadBasePath;

//	public ApiResponse<ClientEntity> addOrUpdateClient(ClientEntity client, HttpServletRequest httpRequest) {
//		boolean isNew = (client.getClientId() == null || client.getClientId() == 0);
//		String location = client.getLocation() != null ? client.getLocation().trim() : "";
//		if (location.isEmpty()) {
//			throw new ClientValidationException("Location is required.");
//		}
//		client.setLocation(location);
//
//		if (client.getStateId() != null && !stateRepository.existsById(client.getStateId())) {
//			throw new RuntimeException("Invalid stateId: " + client.getStateId());
//		}
//		if (client.getManagerId() != null && !userLoginRepository.existsById(client.getManagerId())) {
//			throw new RuntimeException("Invalid managerId: " + client.getManagerId());
//		}
//		if (client.getPlanId() != null && !planRepo.existsById(client.getPlanId())) {
//			throw new RuntimeException("Invalid planId: " + client.getPlanId());
//		}
//		if (client.getOutstanding() != null && client.getOutstanding() < 0) {
//			throw new ClientValidationException("Outstanding amount cannot be negative.");
//		}
//		if (client.getPan() != null) {
//			client.setPan(client.getPan().trim());
//		}
//		if (client.getGstNo() != null) {
//			client.setGstNo(client.getGstNo().trim());
//		}
//		if (client.getCode() != null) {
//			client.setCode(client.getCode().trim());
//		}
//		// Used for transaction history
//		boolean managerChanged = false;
//		
//		String oldManagerName = null;
//		String newManagerName = null;
//	
//		if (isNew) {
//			if (client.getCode() != null && clientRepository.existsByCode(client.getCode())) {
//				throw new ClientValidationException("Client code already exists: " + client.getCode());
//			}
//			
//			if (client.getPan() != null && !client.getPan().isEmpty()
//					&& clientRepository.existsByPan(client.getPan())) {
//				throw new ClientValidationException("PAN already exists: " + client.getPan());
//			}
//		
//			if (client.getGstNo() != null && !client.getGstNo().isEmpty()
//					&& clientRepository.existsByGstNo(client.getGstNo())) {
//				throw new ClientValidationException("GST number already exists: " + client.getGstNo());
//			}
//			
//			Timestamp now = new Timestamp(System.currentTimeMillis());
//			client.setStatus((short) 1);
//			
//			if (client.getGstFlag() == null) {
//				client.setGstFlag((short) 0);
//			}
//			
//			if (client.getTaxFlag() == null) {
//				client.setTaxFlag((short) 0);
//			}
//			
//			client.setRegdate(now);
//			client.setModdate(now);
//		} else {
//			ClientEntity existingClient = clientRepository.findById(client.getClientId())
//					.orElseThrow(() -> new RuntimeException("Client not found with id: " + client.getClientId()));
//			
//			Integer oldManagerId = existingClient.getManagerId();
//			Integer newManagerId = client.getManagerId();
//			
//			managerChanged = !Objects.equals(oldManagerId, newManagerId);
//		
//			if (oldManagerId != null) {
//				oldManagerName = userLoginRepository.findById(oldManagerId).map(UserLoginEntity::getFirstName)
//						.orElse("Unknown");
//			}
//		
//			if (newManagerId != null) {
//				newManagerName = userLoginRepository.findById(newManagerId).map(UserLoginEntity::getFirstName)
//						.orElse("Unknown");
//			}
//			
//			if (client.getCode() != null
//					&& clientRepository.existsByCodeAndClientIdNot(client.getCode(), client.getClientId())) {
//				throw new ClientValidationException("Client code already exists: " + client.getCode());
//			}
//			
//			if (client.getPan() != null && !client.getPan().isEmpty()
//					&& clientRepository.existsByPanAndClientIdNot(client.getPan(), client.getClientId())) {
//				throw new ClientValidationException("PAN already exists: " + client.getPan());
//			}
//			
//			if (client.getGstNo() != null && !client.getGstNo().isEmpty()
//					&& clientRepository.existsByGstNoAndClientIdNot(client.getGstNo(), client.getClientId())) {
//				throw new ClientValidationException("GST number already exists: " + client.getGstNo());
//			}
//			
//			client.setRegdate(existingClient.getRegdate());
//			client.setModdate(new Timestamp(System.currentTimeMillis()));
//			
//			if (client.getGstFlag() == null) {
//				client.setGstFlag(existingClient.getGstFlag());
//			}
//			
//			if (client.getTaxFlag() == null) {
//				client.setTaxFlag(existingClient.getTaxFlag());
//			}
//		}
//		
//		ClientEntity savedClient = clientRepository.save(client);
//		String action;
//		
//		if (isNew) {
//			action = "Client Added";
//		} else if (managerChanged) {
//			action = "Society Manager changed from \"" + oldManagerName + "\" to \"" + newManagerName + "\"";
//		} else {
//			action = "Client updated";
//		}
//		
//		commonFunction.createHistoryAccess(savedClient.getUserId(), commonFunction.resolveClientIp(httpRequest),
//				commonFunction.getLocalIp(), action, 8, savedClient.getClientId(), -1);
//		
//		return new ApiResponse<>(true, isNew ? "Client added successfully" : "Client updated successfully",
//				savedClient);
//	}

	public ApiResponse<ClientEntity> addOrUpdateClient(ClientEntity client, HttpServletRequest httpRequest) {

		boolean isNew = (client.getClientId() == null || client.getClientId() == 0);

		String location = client.getLocation() != null ? client.getLocation().trim() : "";

		if (location.isEmpty()) {
			throw new ClientValidationException("Location is required.");
		}

		client.setLocation(location);

		if (client.getStateId() != null && !stateRepository.existsById(client.getStateId())) {
			throw new RuntimeException("Invalid stateId: " + client.getStateId());
		}

		// Manager validation removed

		if (client.getPlanId() != null && !planRepo.existsById(client.getPlanId())) {
			throw new RuntimeException("Invalid planId: " + client.getPlanId());
		}

		if (client.getOutstanding() != null && client.getOutstanding() < 0) {
			throw new ClientValidationException("Outstanding amount cannot be negative.");
		}

		if (client.getPan() != null) {
			client.setPan(client.getPan().trim());
		}

		if (client.getTan() != null) {
			client.setTan(client.getTan().trim());
		}

		if (client.getGstNo() != null) {
			client.setGstNo(client.getGstNo().trim());
		}

		if (client.getCode() != null) {
			client.setCode(client.getCode().trim());
		}

		if (isNew) {

			if (client.getCode() != null && clientRepository.existsByCode(client.getCode())) {
				throw new ClientValidationException("Client code already exists: " + client.getCode());
			}

			if (client.getPan() != null && !client.getPan().isEmpty()
					&& clientRepository.existsByPan(client.getPan())) {
				throw new ClientValidationException("PAN already exists: " + client.getPan());
			}

			// TAN validation - same as PAN
			if (client.getTan() != null && !client.getTan().isEmpty()
					&& clientRepository.existsByTan(client.getTan())) {
				throw new ClientValidationException("TAN already exists: " + client.getTan());
			}

			if (client.getGstNo() != null && !client.getGstNo().isEmpty()
					&& clientRepository.existsByGstNo(client.getGstNo())) {
				throw new ClientValidationException("GST number already exists: " + client.getGstNo());
			}

			Timestamp now = new Timestamp(System.currentTimeMillis());

			client.setStatus((short) 1);

			if (client.getGstFlag() == null) {
				client.setGstFlag((short) 0);
			}

			if (client.getTaxFlag() == null) {
				client.setTaxFlag((short) 0);
			}

			client.setRegdate(now);
			client.setModdate(now);

		} else {

			ClientEntity existingClient = clientRepository.findById(client.getClientId())
					.orElseThrow(() -> new RuntimeException("Client not found with id: " + client.getClientId()));

			if (client.getCode() != null
					&& clientRepository.existsByCodeAndClientIdNot(client.getCode(), client.getClientId())) {
				throw new ClientValidationException("Client code already exists: " + client.getCode());
			}

			if (client.getPan() != null && !client.getPan().isEmpty()
					&& clientRepository.existsByPanAndClientIdNot(client.getPan(), client.getClientId())) {
				throw new ClientValidationException("PAN already exists: " + client.getPan());
			}

			// TAN validation - same as PAN
			if (client.getTan() != null && !client.getTan().isEmpty()
					&& clientRepository.existsByTanAndClientIdNot(client.getTan(), client.getClientId())) {
				throw new ClientValidationException("TAN already exists: " + client.getTan());
			}

			if (client.getGstNo() != null && !client.getGstNo().isEmpty()
					&& clientRepository.existsByGstNoAndClientIdNot(client.getGstNo(), client.getClientId())) {
				throw new ClientValidationException("GST number already exists: " + client.getGstNo());
			}

			client.setRegdate(existingClient.getRegdate());
			client.setModdate(new Timestamp(System.currentTimeMillis()));

			if (client.getGstFlag() == null) {
				client.setGstFlag(existingClient.getGstFlag());
			}

			if (client.getTaxFlag() == null) {
				client.setTaxFlag(existingClient.getTaxFlag());
			}
		}

		ClientEntity savedClient = clientRepository.save(client);

		String action = isNew ? "Client Added" : "Client updated";

		commonFunction.createHistoryAccess(savedClient.getUserId(), commonFunction.resolveClientIp(httpRequest),
				commonFunction.getLocalIp(), action, 8, savedClient.getClientId(), -1);

		return new ApiResponse<>(true, isNew ? "Client added successfully" : "Client updated successfully",
				savedClient);
	}

	public ClientDTO getClientDetailsById(int clientId) {
		ClientDTO client = clientRepository.getClientById(clientId);
		if (client != null) {
			List<TransactionEntity> history = getTransactionLogs(8, clientId);
			client.setTransactionHistory(history);
		}
		return client;
	}

//	public Page<ClientDTO> findClientDetails(Pageable pageable, Short status, Integer managerId, Integer stateId,
//			Short gstFlag, Short taxFlag, Integer planId, LocalDate fromDate, LocalDate toDate, String clientName,
//			String clientCode, String contactName, String contactEmail, String search) {
//		Short statusFilter = (status != null && status == 0) ? null : status;
//		Integer managerFilter = (managerId != null && managerId == 0) ? null : managerId;
//		Integer stateFilter = (stateId != null && stateId == 0) ? null : stateId;
//		Integer planFilter = (planId != null && planId == 0) ? null : planId;
//		return clientRepository.findClientDetails(pageable, statusFilter, managerFilter, stateFilter, planFilter,
//				gstFlag, taxFlag, fromDate, toDate, clientName, clientCode, contactName, contactEmail, search);
//	}

	public Page<ClientDTO> findClientDetails(Pageable pageable, Short status, Integer stateId, Short gstFlag,
			Short taxFlag, Integer planId, LocalDate fromDate, LocalDate toDate, String clientName, String clientCode,
			String contactName, String contactEmail, String search) {

		Short statusFilter = (status != null && status == 0) ? null : status;

		Integer stateFilter = (stateId != null && stateId == 0) ? null : stateId;

		Integer planFilter = (planId != null && planId == 0) ? null : planId;

		return clientRepository.findClientDetails(pageable, statusFilter, stateFilter, planFilter, gstFlag, taxFlag,
				fromDate, toDate, clientName, clientCode, contactName, contactEmail, search);
	}

	@Transactional
	public ResponseEntity<ResponseApi<String>> deleteClient(Integer clientId, Integer userId,
			HttpServletRequest httpRequest) {
		int updatedRows = clientRepository.deleteClient((short) 3, clientId);
		if (updatedRows > 0) {
			commonFunction.createHistoryAccess(userId, commonFunction.resolveClientIp(httpRequest),
					commonFunction.getLocalIp(), "Client Deleted", 8, clientId, -1);
			return ResponseEntity.ok(new ResponseApi<>(true, "Client deleted successfully", null));
		} else {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(new ResponseApi<>(false, "Failed to delete Client", null));
		}
	}

	public List<ClientEntity> readClientsFromExcel(MultipartFile file) throws IOException {

		List<ClientEntity> clients = new ArrayList<>();

		try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {

			Sheet sheet = workbook.getSheetAt(0);

			if (sheet == null || sheet.getLastRowNum() < 1) {
				throw new IllegalArgumentException("Excel file is empty");
			}

			validateClientExcelHeaders(sheet.getRow(1));

			for (int i = 2; i <= sheet.getLastRowNum(); i++) {

				Row row = sheet.getRow(i);

				if (row == null || isEmptyRow(row)) {
					continue;
				}

				ClientEntity client = new ClientEntity();

				// Plan
				String planName = getCellValue(row, 1);
				planName = planName != null ? planName.trim() : "";

				client.setPlanNameForExcel(planName);

				if (!planName.isEmpty()) {
					client.setPlanId(planRepo.findIdByName(planName));
				}

				// Start Date
				client.setStartDate(getDateCellValue(row, 2));

				// Team email IDs
				client.setCrmTlEmailForExcel(getCellValue(row, 3));
				client.setCrmExecutiveEmailForExcel(getCellValue(row, 4));
				client.setAccTlEmailForExcel(getCellValue(row, 5));
				client.setAccExecutiveEmailForExcel(getCellValue(row, 6));

				// Client details
				client.setName(toCamelCase(getCellValue(row, 7)));
				client.setCode(getCellValue(row, 8));
				client.setTaxFlag(getFlagCellValue(row, 9));
				client.setPan(getCellValue(row, 10));
				client.setGstFlag(getFlagCellValue(row, 11));
				client.setGstNo(getCellValue(row, 12));
				client.setTan(getCellValue(row, 13));

				// Address details
				client.setAddressLine1(getCellValue(row, 14));
				client.setAddressLine2(getCellValue(row, 15));
				client.setCity(getCellValue(row, 16));

				// State
				String rawStateName = getCellValue(row, 17);

				String stateName = rawStateName == null ? ""
						: rawStateName.replace("\u00A0", " ").replace("\n", " ").replace("\t", " ")
								.replaceAll("\\s+", " ").trim();

				client.setStateNameForExcel(stateName);

				if (!stateName.isEmpty()) {

					Optional<StateEntity> stateOptional = stateRepository.findByNameIgnoreCaseAndStatus(stateName,
							(short) 1);

					client.setStateId(stateOptional.map(StateEntity::getStateId).orElse(null));
				}

				client.setLocation(getCellValue(row, 18));
				client.setPincode(getCellValue(row, 19));

				// Society contact person
				client.setContactName(toCamelCase(getCellValue(row, 20)));
				client.setContactEmail(getCellValue(row, 21));
				client.setContactMobile(getCellValue(row, 22));

				// CC Email
				client.setEmails(getCellValue(row, 23));

				// Committee contacts: 1 to 19
				// 1 = Chairman
				// 2 = Secretary
				// 3 = Treasurer
				// 4 to 19 = Committee Members 1 to 16

				BeanWrapper wrapper = new BeanWrapperImpl(client);

				for (int contactIndex = 1; contactIndex <= 19; contactIndex++) {
					int columnIndex = 24 + ((contactIndex - 1) * 4);

					wrapper.setPropertyValue("contactName" + contactIndex, toCamelCase(getCellValue(row, columnIndex)));
					wrapper.setPropertyValue("contactFlat" + contactIndex, getCellValue(row, columnIndex + 1));
					wrapper.setPropertyValue("contactMobile" + contactIndex, getCellValue(row, columnIndex + 2));
					wrapper.setPropertyValue("contactEmail" + contactIndex, getCellValue(row, columnIndex + 3));
				}

				// Society election details
				client.setLastElection(getDateCellValue(row, 100));
				client.setCoopDate(getDateCellValue(row, 101));
				client.setNextElectionDue(getDateCellValue(row, 102));

				// Other details
				client.setOutstanding(getDoubleCellValue(row, 103));

				client.setSocietyDate(getDateCellValue(row, 104));
				client.setRegistrationNo(getCellValue(row, 105));

				String noOfMembers = getCellValue(row, 106);

				if (noOfMembers != null && !noOfMembers.trim().isEmpty()) {
					try {
						client.setNoOfMembers((int) Double.parseDouble(noOfMembers.trim()));
					} catch (NumberFormatException e) {
						client.setNoOfMembers(null);
					}
				}

				client.setStatus(getStatusCellValue(row, 107));

				client.setExcelRowNumber(i + 1);

				clients.add(client);
			}
		}

		return clients;
	}

	@Transactional
	public ApiResponse<List<ClientEntity>> saveClientsFromExcel(List<ClientEntity> clients, Integer userId,
			HttpServletRequest request) {

		List<ClientEntity> validClients = new ArrayList<>();
		List<ClientEntity> savedClients = new ArrayList<>();

		List<String> skipped = Collections.synchronizedList(new ArrayList<>());
		List<Map<String, String>> failedRecords = Collections.synchronizedList(new ArrayList<>());

		Set<String> existingGsts = clientRepository.findAllGstsNormalized();
		Set<String> excelGsts = new HashSet<>();
		Set<String> excelCodes = new HashSet<>();

		Map<String, ClientEntity> existingClientsByCode = new HashMap<>();

		for (ClientEntity client : clients) {
			String code = client.getCode();

			if (code != null && !code.trim().isEmpty()) {
				String normalizedCode = code.trim().toLowerCase();

				clientRepository.findByCodeIgnoreCase(code.trim())
						.ifPresent(existing -> existingClientsByCode.put(normalizedCode, existing));
			}
		}

		for (int rowIndex = 0; rowIndex < clients.size(); rowIndex++) {

			ClientEntity client = clients.get(rowIndex);

			int excelRow = client.getExcelRowNumber() != null ? client.getExcelRowNumber() : rowIndex + 2;

			String rowIdentifier = client.getName() != null && !client.getName().trim().isEmpty()
					? client.getName().trim()
					: "(Row " + excelRow + ")";

			List<String> reasons = new ArrayList<>();

			try {

				// Client Name
				String name = trimValue(client.getName());

				if (name.isEmpty()) {
					reasons.add("Client Name is required");
				} else if (name.length() < 2 || name.length() > 100) {
					reasons.add("Client Name must be between 2 and 100 characters");
				} else {
					client.setName(name);
				}

				// Client Code
				String code = trimValue(client.getCode());

				if (code.isEmpty()) {
					reasons.add("Client Code is required");
				} else {
					client.setCode(code);

					if (!excelCodes.add(code.toLowerCase())) {
						reasons.add("Duplicate Client Code in uploaded file");
					}
				}

				ClientEntity existingClient = code.isEmpty() ? null : existingClientsByCode.get(code.toLowerCase());

				// PAN
				String pan = trimValue(client.getPan()).toUpperCase();

				if (pan.isEmpty()) {
					reasons.add("PAN is required");
				} else if (!pan.matches("^[A-Z]{5}[0-9]{4}[A-Z]$")) {
					reasons.add("Invalid PAN format");
				} else {
					client.setPan(pan);

					boolean sameExistingPan = existingClient != null && existingClient.getPan() != null
							&& existingClient.getPan().trim().equalsIgnoreCase(pan);

					if (!sameExistingPan && clientRepository.existsByPan(pan)) {
						reasons.add("PAN already exists: " + pan);
					}
				}

				// GST Applicable
				Short gstFlag = client.getGstFlag();

				if (gstFlag == null) {
					reasons.add("GST Applicable is required");
				} else if (gstFlag != 0 && gstFlag != 1) {
					reasons.add("GST Applicable must be Yes/No or 1/0");
				}

				// GST Number
				String gst = trimValue(client.getGstNo()).toUpperCase();

				if (gstFlag != null && gstFlag == 1) {

					if (gst.isEmpty()) {
						reasons.add("GST Number is required when GST Applicable is Yes");
					} else if (!gst.matches("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$")) {
						reasons.add("Invalid GST format");
					} else {
						client.setGstNo(gst);

						boolean sameExistingGst = existingClient != null && existingClient.getGstNo() != null
								&& existingClient.getGstNo().trim().equalsIgnoreCase(gst);

						if (!sameExistingGst && existingGsts.contains(gst)) {
							reasons.add("GST Number already exists");
						}

						if (!excelGsts.add(gst)) {
							reasons.add("Duplicate GST Number in uploaded file");
						}
					}

				} else if (!gst.isEmpty()) {

					if (!gst.matches("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$")) {
						reasons.add("Invalid GST format");
					} else {
						client.setGstNo(gst);
					}

				} else {
					client.setGstNo(null);
				}

				// TDS Applicable
				Short taxFlag = client.getTaxFlag();

				if (taxFlag == null) {
					reasons.add("TDS Applicable is required");
				} else if (taxFlag != 0 && taxFlag != 1) {
					reasons.add("TDS Applicable must be Yes/No or 1/0");
				}

				// TAN
				String tan = trimValue(client.getTan()).toUpperCase();

				if (tan.isEmpty()) {
					reasons.add("TAN is required");
				} else if (!tan.matches("^[A-Z]{5}[0-9]{4}[A-Z]$")) {
					reasons.add("Invalid TAN format");
				} else {
					client.setTan(tan);
				}

				// State
				if (client.getStateId() == null || client.getStateId() == 0) {
					String stateName = client.getStateNameForExcel();

					if (stateName == null || stateName.trim().isEmpty()) {
						reasons.add("State is required");
					} else {
						reasons.add("Invalid State name: " + stateName);
					}
				}

				// Address Line 1
				String addressLine1 = trimValue(client.getAddressLine1());

				if (addressLine1.isEmpty()) {
					reasons.add("Address Line 1 is required");
				} else {
					client.setAddressLine1(addressLine1);
				}

				// Address Line 2
				String addressLine2 = trimValue(client.getAddressLine2());
				client.setAddressLine2(addressLine2.isEmpty() ? null : addressLine2);

				// City
				String city = trimValue(client.getCity());

				if (city.isEmpty()) {
					reasons.add("City is required");
				} else {
					client.setCity(city);
				}

				// Pincode
				String pincode = trimValue(client.getPincode());

				if (pincode.isEmpty()) {
					reasons.add("Pincode is required");
				} else if (!pincode.matches("^[0-9]{6}$")) {
					reasons.add("Pincode must be exactly 6 digits");
				} else {
					client.setPincode(pincode);
				}

				// Society Contact Person
				String contactName = trimValue(client.getContactName());

				if (contactName.isEmpty()) {
					reasons.add("Society Contact Person Name is required");
				} else {
					client.setContactName(contactName);
				}

				String contactEmail = trimValue(client.getContactEmail());

				if (contactEmail.isEmpty()) {
					reasons.add("Society Contact Person Email is required");
				} else if (!isValidEmail(contactEmail)) {
					reasons.add("Invalid Society Contact Person Email");
				} else {
					client.setContactEmail(contactEmail);
				}

				// CC Emails
				String emails = trimValue(client.getEmails());

				if (!emails.isEmpty() && !isValidEmailList(emails)) {
					reasons.add("Invalid CC Email format");
				} else {
					client.setEmails(emails.isEmpty() ? null : emails);
				}

				// Resolve team emails to user IDs
				resolveTeamUser(client.getCrmTlEmailForExcel(), 6, "CRM - TL", client::setCrmTl, reasons);

				resolveTeamUser(client.getCrmExecutiveEmailForExcel(), 7, "CRM - Executive", client::setCrmExecutive,
						reasons);

				resolveTeamUser(client.getAccTlEmailForExcel(), 8, "Accounts - TL", client::setAccTl, reasons);

				resolveTeamUser(client.getAccExecutiveEmailForExcel(), 9, "Accounts - Executive",
						client::setAccExecutive, reasons);

				// Last Election Date
				if (client.getLastElection() == null) {
					reasons.add("Last Election Date is required");
				}

				// Society Registration Date
				if (client.getSocietyDate() == null) {
					reasons.add("Society Registration Date is required");
				}

				// Co-op Date
				if (client.getCoopDate() == null) {
					reasons.add("Co-op Date is required");
				} else if (client.getSocietyDate() != null && !client.getCoopDate().isAfter(client.getSocietyDate())) {
					reasons.add("Co-op Date must be after Society Registration Date");
				}

				// Next Election Due Date
				if (client.getNextElectionDue() == null) {
					reasons.add("Next Election Due Date is required");
				} else if (client.getLastElection() != null
						&& !client.getNextElectionDue().isAfter(client.getLastElection())) {
					reasons.add("Next Election Due Date must be after Last Election Date");
				}

				// Society Registration Number
				String registrationNo = trimValue(client.getRegistrationNo());

				if (registrationNo.isEmpty()) {
					reasons.add("Society Registration No. is required");
				} else {
					client.setRegistrationNo(registrationNo);
				}

				// Number of Members
				if (client.getNoOfMembers() == null || client.getNoOfMembers() <= 0) {
					reasons.add("No. of Members must be greater than 0");
				}

				// Start Date
				if (client.getStartDate() == null) {
					reasons.add("Start Date is required");
				}

				// Location
				String location = trimValue(client.getLocation());

				if (location.isEmpty()) {
					reasons.add("Location is required");
				} else {
					client.setLocation(location);
				}

				// Plan
				String planName = trimValue(client.getPlanNameForExcel());

				if (planName.isEmpty()) {
					reasons.add("Plan is required");
				} else if (client.getPlanId() == null || client.getPlanId() == 0) {
					reasons.add("Invalid Plan name: " + planName);
				}

				// Status
				Short status = client.getStatus();

				if (status == null) {
					reasons.add("Status is required. Allowed values: 1=Active, 2=Inactive");
				} else if (status != 1 && status != 2) {
					reasons.add("Invalid Status. Allowed values: 1=Active, 2=Inactive");
				}

				// Committee Contacts (1 to 19)
				validateCommitteeContacts(client, reasons);

				// Failed validation
				if (!reasons.isEmpty()) {
					String reason = String.join("; ", reasons);

					skipped.add(rowIdentifier + " (" + reason + ")");
					addFailedRecord(failedRecords, client, reason);

					continue;
				}

				// Update existing client or add new client
				if (existingClient != null) {

					copyExcelFieldsToExistingClient(client, existingClient);
					validClients.add(existingClient);

				} else {

					validClients.add(client);
				}

			} catch (Exception e) {

				String reason = e.getMessage() != null ? e.getMessage() : "Unknown error";

				skipped.add(rowIdentifier + " (Error: " + reason + ")");
				addFailedRecord(failedRecords, client, "Exception: " + reason);
			}
		}

		// Save valid records
		if (!validClients.isEmpty()) {
			savedClients = clientRepository.saveAll(validClients);
		}

		// History
		for (ClientEntity saved : savedClients) {
			commonFunction.createHistoryAccess(userId, commonFunction.resolveClientIp(request),
					commonFunction.getLocalIp(), "Client Added/Updated from Excel", 8, saved.getClientId(), -1);
		}

		String msg = String.format("Clients processed. Saved/Updated: %d, Failed: %d", savedClients.size(),
				failedRecords.size());

		String downloadPath = null;

		if (!failedRecords.isEmpty()) {
			try {
				String fileName = "failed_clients_" + System.currentTimeMillis() + ".xlsx";

				File dir = new File(uploadBasePath);

				if (!dir.exists()) {
					dir.mkdirs();
				}

				String fullPath = uploadBasePath + File.separator + fileName;

				exportFailedRecordsToExcel(failedRecords, fullPath);

				downloadPath = ServletUriComponentsBuilder.fromCurrentContextPath().path("/uploads/").path(fileName)
						.toUriString();

				msg += ". Failed records exported.";

			} catch (Exception e) {
				msg += ". Failed to export: " + e.getMessage();
			}
		}

		return new ApiResponse<>(true, msg, savedClients, downloadPath);
	}

	private void addFailedRecord(List<Map<String, String>> failedRecords, ClientEntity client, String reason) {

		Map<String, String> map = new LinkedHashMap<>();

		map.put("Sr. No", client.getExcelRowNumber() != null ? client.getExcelRowNumber().toString() : "");

		map.put("Plan", trimValue(client.getPlanNameForExcel()));
		map.put("Start Date (DD-MM-YYYY)", formatExcelDate(client.getStartDate()));

		map.put("CRM - TL", trimValue(client.getCrmTlEmailForExcel()));
		map.put("CRM - Executive", trimValue(client.getCrmExecutiveEmailForExcel()));
		map.put("Accounts - TL", trimValue(client.getAccTlEmailForExcel()));
		map.put("Accounts - Executive", trimValue(client.getAccExecutiveEmailForExcel()));

		map.put("Client Name", trimValue(client.getName()));
		map.put("Client Code (Tally)", trimValue(client.getCode()));
		map.put("TDS Applicable (Yes/No)", client.getTaxFlag() != null ? client.getTaxFlag().toString() : "");

		map.put("PAN", trimValue(client.getPan()));

		map.put("GST Applicable (Yes/No)", client.getGstFlag() != null ? client.getGstFlag().toString() : "");

		map.put("GST Number", trimValue(client.getGstNo()));
		map.put("TAN", trimValue(client.getTan()));

		map.put("Address Line 1", trimValue(client.getAddressLine1()));
		map.put("Address Line 2", trimValue(client.getAddressLine2()));
		map.put("City", trimValue(client.getCity()));
		map.put("State", trimValue(client.getStateNameForExcel()));
		map.put("Location", trimValue(client.getLocation()));
		map.put("Pincode", trimValue(client.getPincode()));

		map.put("Society Contact Person Name", trimValue(client.getContactName()));
		map.put("Society Contact Person Email", trimValue(client.getContactEmail()));
		map.put("Society Contact Person Mobile", trimValue(client.getContactMobile()));

		BeanWrapper wrapper = new BeanWrapperImpl(client);

		for (int i = 1; i <= 19; i++) {

			String prefix;

			if (i == 1) {
				prefix = "Chairman";
			} else if (i == 2) {
				prefix = "Secretary";
			} else if (i == 3) {
				prefix = "Treasurer";
			} else {
				prefix = "Committee Member " + (i - 3);
			}

			map.put(prefix + " Name", stringValue(wrapper.getPropertyValue("contactName" + i)));

			map.put(prefix + " Flat No", stringValue(wrapper.getPropertyValue("contactFlat" + i)));

			map.put(prefix + " Mobile", stringValue(wrapper.getPropertyValue("contactMobile" + i)));

			map.put(prefix + " Email", stringValue(wrapper.getPropertyValue("contactEmail" + i)));
		}

		// CC Email
		map.put("CC Email", trimValue(client.getEmails()));

		// Election and registration details
		map.put("Last Election Date (DD-MM-YYYY)", formatExcelDate(client.getLastElection()));
		map.put("Co-op Date (DD-MM-YYYY)", formatExcelDate(client.getCoopDate()));
		map.put("Next Election Due Date (DD-MM-YYYY)", formatExcelDate(client.getNextElectionDue()));

		map.put("Outstanding", client.getOutstanding() != null ? client.getOutstanding().toString() : "");

		map.put("Society Registration Date (DD-MM-YYYY)", formatExcelDate(client.getSocietyDate()));
		map.put("Society Registration No.", trimValue(client.getRegistrationNo()));

		map.put("No. of Members", client.getNoOfMembers() != null ? client.getNoOfMembers().toString() : "");

		map.put("Status", client.getStatus() != null ? (client.getStatus() == 1 ? "Active" : "Inactive") : "");

		map.put("Import Status", "Unsuccessful");
		map.put("Reason", reason);

		failedRecords.add(map);
	}

	private String stringValue(Object value) {
		return value == null ? "" : value.toString();
	}

	private String formatExcelDate(LocalDate date) {
		return date != null ? date.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")) : "";
	}

	private void exportFailedRecordsToExcel(List<Map<String, String>> failedRecords, String fullPath)
			throws IOException {

		if (failedRecords == null || failedRecords.isEmpty()) {
			return;
		}

		try (Workbook workbook = new XSSFWorkbook()) {
			Sheet sheet = workbook.createSheet("Failed Records");

			Map<String, String> first = failedRecords.get(0);

			List<String> headers = new ArrayList<>(first.keySet());

			Row headerRow = sheet.createRow(0);

			for (int c = 0; c < headers.size(); c++) {
				Cell cell = headerRow.createCell(c);
				cell.setCellValue(headers.get(c));
			}

			for (int r = 0; r < failedRecords.size(); r++) {
				Row row = sheet.createRow(r + 1);
				Map<String, String> record = failedRecords.get(r);

				for (int c = 0; c < headers.size(); c++) {
					String key = headers.get(c);
					String value = record.getOrDefault(key, "");
					row.createCell(c).setCellValue(value);
				}
			}

			for (int c = 0; c < headers.size(); c++) {
				sheet.autoSizeColumn(c);
			}

			File outFile = new File(fullPath);

			outFile.getParentFile().mkdirs();

			try (FileOutputStream fos = new FileOutputStream(outFile)) {
				workbook.write(fos);
			}
		}
	}

	private String trimValue(String value) {
		return value == null ? "" : value.trim();
	}

	private void resolveTeamUser(String email, Integer designationId, String fieldName, Consumer<Integer> setter,
			List<String> reasons) {

		String value = trimValue(email).toLowerCase();

		if (value.isEmpty()) {
			reasons.add(fieldName + " is required");
			setter.accept(null);
			return;
		}

		if (!isValidEmail(value)) {
			reasons.add("Invalid " + fieldName + " email: " + value);
			setter.accept(null);
			return;
		}

		Optional<Integer> userIdOptional = userLoginRepository.findActiveUserIdByEmailAndDesignation(value,
				designationId);

		if (userIdOptional.isPresent()) {
			setter.accept(userIdOptional.get());
		} else {
			reasons.add("Email does not belong to an active " + fieldName + " user: " + value);
			setter.accept(null);
		}
	}

	private void copyExcelFieldsToExistingClient(ClientEntity source, ClientEntity target) {

		// Basic client details
		target.setName(source.getName());
		target.setCode(source.getCode());
		target.setPan(source.getPan());
		target.setTan(source.getTan());

		target.setGstFlag(source.getGstFlag());
		target.setGstNo(source.getGstNo());
		target.setTaxFlag(source.getTaxFlag());

		// Address details
		target.setAddressLine1(source.getAddressLine1());
		target.setAddressLine2(source.getAddressLine2());
		target.setCity(source.getCity());
		target.setStateId(source.getStateId());
		target.setLocation(source.getLocation());
		target.setPincode(source.getPincode());

		// Society contact person
		target.setContactName(source.getContactName());
		target.setContactEmail(source.getContactEmail());
		target.setContactMobile(source.getContactMobile());
		target.setEmails(source.getEmails());

		// Start date and financial details
		target.setStartDate(source.getStartDate());
		target.setOutstanding(source.getOutstanding());

		// Plan
		target.setPlanId(source.getPlanId());

		// Team user IDs
		target.setCrmTl(source.getCrmTl());
		target.setCrmExecutive(source.getCrmExecutive());
		target.setAccTl(source.getAccTl());
		target.setAccExecutive(source.getAccExecutive());

		// Election and registration details
		target.setLastElection(source.getLastElection());
		target.setCoopDate(source.getCoopDate());
		target.setNextElectionDue(source.getNextElectionDue());
		target.setSocietyDate(source.getSocietyDate());
		target.setRegistrationNo(source.getRegistrationNo());
		target.setNoOfMembers(source.getNoOfMembers());

		// All 19 contacts
		BeanWrapper sourceWrapper = new BeanWrapperImpl(source);
		BeanWrapper targetWrapper = new BeanWrapperImpl(target);

		for (int i = 1; i <= 19; i++) {

			targetWrapper.setPropertyValue("contactName" + i, sourceWrapper.getPropertyValue("contactName" + i));

			targetWrapper.setPropertyValue("contactFlat" + i, sourceWrapper.getPropertyValue("contactFlat" + i));

			targetWrapper.setPropertyValue("contactMobile" + i, sourceWrapper.getPropertyValue("contactMobile" + i));

			targetWrapper.setPropertyValue("contactEmail" + i, sourceWrapper.getPropertyValue("contactEmail" + i));
		}

		target.setStatus(source.getStatus());
	}

	private void validateCommitteeContacts(ClientEntity client, List<String> reasons) {
		BeanWrapper wrapper = new BeanWrapperImpl(client);

		for (int i = 1; i <= 19; i++) {
			String email = trimValue((String) wrapper.getPropertyValue("contactEmail" + i));

			if (!email.isEmpty() && !isValidEmail(email)) {
				reasons.add("Invalid Committee Contact " + i + " Email");
			}
		}
	}

	private boolean isValidEmail(String email) {
		if (email == null || email.trim().isEmpty()) {
			return false;
		}

		return email.matches("^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+$");
	}

	private Short getFlagCellValue(Row row, int columnIndex) {
		if (row == null) {
			throw new IllegalArgumentException("Excel row is missing");
		}

		String header = "";

		Row headerRow = row.getSheet().getRow(1);

		if (headerRow != null) {
			header = getCellValue(headerRow, columnIndex);
		}

		String rawValue = getCellValue(row, columnIndex);

		if (rawValue == null) {
			rawValue = "";
		}

		rawValue = rawValue.replace("\u00A0", " ").trim();

		if (header != null && !header.trim().isEmpty() && rawValue.equalsIgnoreCase(header.trim())) {
			throw new IllegalArgumentException("Header row was processed as data at column " + (columnIndex + 1) + ": "
					+ header + ". Please check the Excel row structure.");
		}

		if (rawValue.isEmpty()) {
			return (short) 0;
		}

		String value = rawValue.toLowerCase();

		switch (value) {
		case "yes":
		case "y":
		case "true":
		case "1":
		case "1.0":
			return (short) 1;
		case "no":
		case "n":
		case "false":
		case "0":
		case "0.0":
			return (short) 0;
		default:
			throw new IllegalArgumentException("Invalid flag value at column " + (columnIndex + 1) + ": " + header
					+ ". Excel value = [" + rawValue + "]. Allowed values: Yes/No, 1/0, True/False");
		}
	}

	private Short getStatusCellValue(Row row, int columnIndex) {
		Cell cell = row.getCell(columnIndex);

		String header = getCellValue(row.getSheet().getRow(1), columnIndex);

		if (cell == null || cell.getCellType() == CellType.BLANK) {
			throw new RuntimeException("Status is required at column " + (columnIndex + 1) + ": " + header);
		}

		if (cell.getCellType() == CellType.NUMERIC) {
			double value = cell.getNumericCellValue();

			if (value == 1) {
				return 1;
			}

			if (value == 2) {
				return 2;
			}

			throw new RuntimeException("Invalid Status at column " + (columnIndex + 1) + ": " + header
					+ ". Allowed values: 1=Active, 2=Inactive");
		}

		if (cell.getCellType() == CellType.BOOLEAN) {
			throw new RuntimeException("Invalid Status at column " + (columnIndex + 1) + ": " + header
					+ ". Allowed values: Active/Inactive or 1/2");
		}

		String value = cell.getStringCellValue();

		if (value == null || value.trim().isEmpty()) {
			throw new RuntimeException("Status is required at column " + (columnIndex + 1) + ": " + header);
		}

		value = value.trim().toLowerCase();

		switch (value) {
		case "1":
		case "active":
			return 1;
		case "2":
		case "inactive":
			return 2;
		default:
			throw new RuntimeException("Invalid Status at column " + (columnIndex + 1) + ": " + header
					+ ". Allowed values: Active/Inactive or 1/2");
		}
	}

	private boolean isValidEmailList(String emails) {
		if (emails == null || emails.trim().isEmpty()) {
			return true;
		}

		String[] emailArray = emails.split(",");

		for (String email : emailArray) {
			if (!isValidEmail(email.trim())) {
				return false;
			}
		}

		return true;
	}

	private String getCellValue(Row row, int cellIndex) {
		Cell cell = row.getCell(cellIndex);

		if (cell == null) {
			return "";
		}

		DataFormatter formatter = new DataFormatter();

		return formatter.formatCellValue(cell).trim();
	}

	private void validateClientExcelHeaders(Row headerRow) {

		if (headerRow == null) {
			throw new IllegalArgumentException("Excel header row is missing");
		}

		List<String> expectedHeaders = new ArrayList<>(Arrays.asList("Sr. No.", "Plan", "Start Date (DD-MM-YYYY)",
				"CRM - TL", "CRM - Executive", "Accounts - TL", "Accounts Executive", "Client Name",
				"Client Code (Tally)", "TDS Applicable (Yes/No)", "PAN", "GST Applicable (Yes/No)", "GST Number", "TAN",
				"Address Line 1", "Address Line 2", "City", "State", "Location", "Pincode",
				"Society Contact Person Name", "Society Contact Person Email", "Society Contact Person Mobile",
				"CC Email"));

		// Chairman, Secretary, Treasurer and Committee Members
		for (int i = 1; i <= 19; i++) {

			String prefix;

			if (i == 1) {
				prefix = "Chairman";
			} else if (i == 2) {
				prefix = "Secretary";
			} else if (i == 3) {
				prefix = "Treasurer";
			} else {
				prefix = "Committee Member " + (i - 3);
			}

			expectedHeaders.add("Name");
			expectedHeaders.add("Flat No.");
			expectedHeaders.add("Mobile");
			expectedHeaders.add("Email ID");
		}

		// Society election details
		expectedHeaders.addAll(Arrays.asList("Last Election Date (DD-MM-YYYY)", "Co-op Date (DD-MM-YYYY)",
				"Next Election Due Date (DD-MM-YYYY)"));

		// Other details
		expectedHeaders.addAll(Arrays.asList("Outstanding", "Society Registration Date (DD-MM-YYYY)",
				"Society Registration No.", "No. of Members"));

		expectedHeaders.add("Status");

		if (headerRow.getLastCellNum() != expectedHeaders.size()) {
			throw new IllegalArgumentException("Invalid Excel column count. Expected: " + expectedHeaders.size()
					+ ", Found: " + headerRow.getLastCellNum());
		}

		for (int i = 0; i < expectedHeaders.size(); i++) {

			String actual = getCellValue(headerRow, i);
			String expected = expectedHeaders.get(i);

			actual = actual == null ? "" : actual.trim();

			if (!expected.equalsIgnoreCase(actual)) {

				throw new IllegalArgumentException(
						"Invalid Excel header at column " + (i + 1) + ". Expected: " + expected + ", Found: " + actual);
			}
		}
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

	private Double getDoubleCellValue(Row row, int cellIndex) {
		String value = getCellValue(row, cellIndex);

		if (value == null || value.trim().isEmpty()) {
			return null;
		}

		try {
			return Double.valueOf(value.trim());
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("Invalid amount at column " + (cellIndex + 1) + ": " + value);
		}
	}

	private LocalDate getDateCellValue(Row row, int cellIndex) {
		Cell cell = row.getCell(cellIndex);

		if (cell == null) {
			return null;
		}

		if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
			Date date = cell.getDateCellValue();

			return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
		}

		String value = getCellValue(row, cellIndex);

		if (value == null || value.trim().isEmpty()) {
			return null;
		}

		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy").withResolverStyle(ResolverStyle.STRICT);

		try {
			return LocalDate.parse(value.trim(), formatter);
		} catch (DateTimeParseException e) {
			throw new IllegalArgumentException("Invalid Start Date: " + value + ". Expected format dd-MM-yyyy");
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

	public List<TransactionEntity> getTransactionLogs(int moduleId, Integer recordId) {
		List<Object[]> results = userLoginRepository.getTransactionLogs(moduleId, recordId);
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

	// For Recurring
	public List<ClientDTO> getClientsForRecurring(Integer userId, String isAdmin, String loginType, String isHod) {
		Short activeStatus = 1;
		List<ClientEntity> clients;

		if ("manager".equalsIgnoreCase(loginType)) {
			clients = clientRepository.findByManagerIdAndStatus(userId, activeStatus);
		} else if ("Y".equalsIgnoreCase(isAdmin) || "Y".equalsIgnoreCase(isHod)) {
			clients = clientRepository.findByStatus(activeStatus);
		} else {
			clients = clientRepository.findByStatus(activeStatus);
		}

		return clients.stream().map(client -> new ClientDTO(client.getClientId(), client.getName()))
				.collect(Collectors.toList());
	}

	// For Index
	public List<ClientDTO> getClientsForRecurringForIndex(Integer userId, String isAdmin, String loginType) {
		List<ClientEntity> clients;

		if ("manager".equalsIgnoreCase(loginType)) {
			clients = clientRepository.findByManagerIdAndStatusForIndex(userId);
		} else if ("Y".equalsIgnoreCase(isAdmin)) {
			clients = clientRepository.findByStatusForIndex();
		} else {
			clients = clientRepository.findByUserIdAndStatusForIndex(userId);
		}

		return clients.stream().map(client -> new ClientDTO(client.getClientId(), client.getName()))
				.collect(Collectors.toList());
	}

	@Transactional
	public void changeClientManager(Integer clientId, Integer managerId, Integer userId,
			HttpServletRequest httpRequest) {

		if (managerId == null) {
			throw new RuntimeException("Society Manager is required");
		}

		ClientEntity client = clientRepository.findById(clientId)
				.orElseThrow(() -> new RuntimeException("Client not found with id: " + clientId));

		String oldManagerName = "-";

//		if (client.getManagerId() != null) {
//			oldManagerName = userLoginRepository.findById(client.getManagerId()).map(UserLoginEntity::getFirstName)
//					.orElse("-");
//		}

		UserLoginEntity manager = userLoginRepository.findById(managerId)
				.orElseThrow(() -> new RuntimeException("Society Manager not found with id: " + managerId));

		if (manager.getStatus() != 1) {
			throw new RuntimeException("Selected Society manager is not active");
		}

		String newManagerName = manager.getFirstName();

//		client.setManagerId(managerId);
		client.setModdate(new Timestamp(System.currentTimeMillis()));

		ClientEntity savedClient = clientRepository.save(client);

		String historyMessage = "Society Manager Changed from " + oldManagerName + " to " + newManagerName;

		commonFunction.createHistoryAccess(userId, commonFunction.resolveClientIp(httpRequest),
				commonFunction.getLocalIp(), historyMessage, 8, savedClient.getClientId(), -1);
	}

	// Change Outstanding
	@Transactional
	public ApiResponse<ClientEntity> updateClientOutstanding(ClientDTO dto, HttpServletRequest httpRequest) {

		if (dto.getClientId() == null || dto.getClientId() <= 0) {
			return new ApiResponse<>(false, "Invalid client.", null);
		}

		if (dto.getOutstanding() == null || dto.getOutstanding() < 0) {
			return new ApiResponse<>(false, "Invalid outstanding amount.", null);
		}

		if (dto.getUserId() == null || dto.getUserId() <= 0) {
			return new ApiResponse<>(false, "Invalid user.", null);
		}

		Optional<ClientEntity> clientOptional = clientRepository.findById(dto.getClientId());

		if (clientOptional.isEmpty()) {
			return new ApiResponse<>(false, "You are not authorized to update this client.", null);
		}

		ClientEntity client = clientOptional.get();

		client.setOutstanding(dto.getOutstanding());
		client.setModdate(Timestamp.from(Instant.now()));

		ClientEntity saved = clientRepository.save(client);

		commonFunction.createHistoryAccess(saved.getUserId(), commonFunction.resolveClientIp(httpRequest),
				commonFunction.getLocalIp(), "Outstanding Updated", 8, saved.getClientId(), -1);

		return new ApiResponse<>(true, "Outstanding updated successfully", saved);
	}

	public List<ClientEntity> findAllActiveClients() {
		return clientRepository.findAllActiveClients();
	}

	public List<UserActiveDTO> getCrmTlUsers() {
		return userLoginRepository.getUsersByDesignation(6);
	}

	public List<UserActiveDTO> getCrmExecutiveUsers() {
		return userLoginRepository.getUsersByDesignation(7);
	}

	public List<UserActiveDTO> getAccountsTlUsers() {
		return userLoginRepository.getUsersByDesignation(8);
	}

	public List<UserActiveDTO> getAccountsExecutiveUsers() {
		return userLoginRepository.getUsersByDesignation(9);
	}
}
