package com.webelement.taskapp.service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.servlet.http.HttpServletRequest;
import javax.transaction.Transactional;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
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
import java.util.regex.Pattern;
import org.apache.poi.ss.usermodel.DateUtil;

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

	private static final Pattern EMAIL_PATTERN = Pattern.compile(
			"^(?!\\.)(?!.*\\.\\.)[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*\\.[A-Za-z]{2,}$");

	public ApiResponse<ClientEntity> addOrUpdateClient(ClientEntity client, HttpServletRequest httpRequest) {

		boolean isNew = (client.getClientId() == null || client.getClientId() == 0);

		String location = client.getLocation() != null ? client.getLocation().trim() : "";

		if (location.isEmpty()) {
			throw new ClientValidationException("Location is required.");
		}

		client.setLocation(location);

		validateClientEmails(client);

		if (client.getStateId() != null && !stateRepository.existsById(client.getStateId())) {
			throw new RuntimeException("Invalid stateId: " + client.getStateId());
		}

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

			if (client.getCrmFlag() == null) {
				client.setCrmFlag((short) 0);
			}

			if (client.getAccountsFlag() == null) {
				client.setAccountsFlag((short) 0);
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

			if (client.getCrmFlag() == null) {
				client.setCrmFlag(existingClient.getCrmFlag());
			}

			if (client.getAccountsFlag() == null) {
				client.setAccountsFlag(existingClient.getAccountsFlag());
			}
		}

		if (client.getStartDate() != null && client.getSocietyDate() != null
				&& client.getStartDate().isBefore(client.getSocietyDate())) {

			throw new ClientValidationException("Start Date cannot be earlier than Society Registration Date.");
		}

		ClientEntity savedClient = clientRepository.save(client);

		String action = isNew ? "Client Added" : "Client updated";

		commonFunction.createHistoryAccess(savedClient.getUserId(), commonFunction.resolveClientIp(httpRequest),
				commonFunction.getLocalIp(), action, 8, savedClient.getClientId(), -1);

		return new ApiResponse<>(true, isNew ? "Client added successfully" : "Client updated successfully",
				savedClient);
	}

	private void validateClientEmails(ClientEntity client) {

		String contactEmail = trimValue(client.getContactEmail());

		if (contactEmail.isEmpty()) {
			throw new ClientValidationException("Society Contact Person Email is required.");
		}

		if (!isValidEmail(contactEmail)) {
			throw new ClientValidationException("Invalid Society Contact Person Email.");
		}

		client.setContactEmail(contactEmail);

		String emails = trimValue(client.getEmails());

		if (!emails.isEmpty() && !isValidEmailList(emails)) {
			throw new ClientValidationException(
					"Invalid CC Email. Please enter valid email addresses separated by commas.");
		}

		client.setEmails(emails.isEmpty() ? null : emails);

		BeanWrapper wrapper = new BeanWrapperImpl(client);

		for (int i = 1; i <= 19; i++) {

			String designation;

			if (i == 1) {
				designation = "Chairman";
			} else if (i == 2) {
				designation = "Secretary";
			} else if (i == 3) {
				designation = "Treasurer";
			} else {
				designation = "Committee Member " + (i - 3);
			}

			String email = trimValue((String) wrapper.getPropertyValue("contactEmail" + i));

			if (!email.isEmpty() && !isValidEmail(email)) {
				throw new ClientValidationException("Invalid " + designation + " Email.");
			}

			wrapper.setPropertyValue("contactEmail" + i, email.isEmpty() ? null : email);
		}
	}

	public ClientDTO getClientDetailsById(int clientId) {
		ClientDTO client = clientRepository.getClientById(clientId);
		if (client != null) {
			List<TransactionEntity> history = getTransactionLogs(8, clientId);
			client.setTransactionHistory(history);
		}
		return client;
	}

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

				try {
					ClientEntity client = new ClientEntity();

					client.setExcelRowNumber(i + 1);

					String planName = getCellValue(row, 1);
					planName = planName != null ? planName.trim() : "";

					client.setPlanNameForExcel(planName);

					if (!planName.isEmpty()) {
						client.setPlanId(planRepo.findIdByName(planName));
					}

					client.setStartDate(getDateCellValue(row, 2));

					client.setCrmFlag(getFlagCellValue(row, 3));
					client.setAccountsFlag(getFlagCellValue(row, 4));

					client.setCrmTlEmailForExcel(getCellValue(row, 5));
					client.setCrmExecutiveEmailForExcel(getCellValue(row, 6));
					client.setAccTlEmailForExcel(getCellValue(row, 7));
					client.setAccExecutiveEmailForExcel(getCellValue(row, 8));

					client.setName(toCamelCase(getCellValue(row, 9)));
					client.setCode(getCellValue(row, 10));
					client.setTaxFlag(getFlagCellValue(row, 11));
					client.setPan(getCellValue(row, 12));
					client.setGstFlag(getFlagCellValue(row, 13));
					client.setGstNo(getCellValue(row, 14));
					client.setTan(getCellValue(row, 15));

					client.setAddressLine1(getCellValue(row, 16));
					client.setAddressLine2(getCellValue(row, 17));
					client.setCity(getCellValue(row, 18));

					String rawStateName = getCellValue(row, 19);

					String stateName = rawStateName == null ? ""
							: rawStateName.replace("\u00A0", " ").replace("\n", " ").replace("\t", " ")
									.replaceAll("\\s+", " ").trim();

					client.setStateNameForExcel(stateName);

					if (!stateName.isEmpty()) {

						Optional<StateEntity> stateOptional = stateRepository.findByNameIgnoreCaseAndStatus(stateName,
								(short) 1);

						client.setStateId(stateOptional.map(StateEntity::getStateId).orElse(null));
					}

					client.setLocation(getCellValue(row, 20));
					client.setPincode(getCellValue(row, 21));

					client.setContactName(toCamelCase(getCellValue(row, 22)));
					client.setContactEmail(getCellValue(row, 23));
					client.setContactMobile(getCellValue(row, 24));

					client.setEmails(getCellValue(row, 25));

					BeanWrapper wrapper = new BeanWrapperImpl(client);

					for (int contactIndex = 1; contactIndex <= 19; contactIndex++) {
						int columnIndex = 26 + ((contactIndex - 1) * 4);

						wrapper.setPropertyValue("contactName" + contactIndex,
								toCamelCase(getCellValue(row, columnIndex)));
						wrapper.setPropertyValue("contactFlat" + contactIndex, getCellValue(row, columnIndex + 1));
						wrapper.setPropertyValue("contactMobile" + contactIndex, getCellValue(row, columnIndex + 2));
						wrapper.setPropertyValue("contactEmail" + contactIndex, getCellValue(row, columnIndex + 3));
					}

					client.setLastElection(getDateCellValue(row, 102));
					client.setCoopDate(getDateCellValue(row, 103));
					client.setNextElectionDue(getDateCellValue(row, 104));

					client.setOutstanding(getDoubleCellValue(row, 105));

					client.setSocietyDate(getDateCellValue(row, 106));
					client.setRegistrationNo(getCellValue(row, 107));

					String noOfMembers = getCellValue(row, 108);

					if (noOfMembers != null && !noOfMembers.trim().isEmpty()) {
						try {
							client.setNoOfMembers((int) Double.parseDouble(noOfMembers.trim()));
						} catch (NumberFormatException e) {
							client.setNoOfMembers(null);
						}
					}

					client.setStatus(getStatusCellValue(row, 109));

					clients.add(client);
				} catch (Exception e) {

					String errorMessage = e.getMessage() != null ? e.getMessage() : "Unknown error";

					throw new IllegalArgumentException("Error at Excel Row " + (i + 1) + ": " + errorMessage, e);
				}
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

//				String name = trimValue(client.getName());
//
//				if (name.isEmpty()) {
//					reasons.add("Client Name is required");
//				} else if (name.length() < 2 || name.length() > 100) {
//					reasons.add("Client Name must be between 2 and 100 characters");
//				} else {
//					client.setName(name);
//				}
//
//				String code = trimValue(client.getCode());
//
//				if (code.isEmpty()) {
//					reasons.add("Client Code is required");
//				} else {
//					client.setCode(code);
//
//					if (!excelCodes.add(code.toLowerCase())) {
//						reasons.add("Duplicate Client Code in uploaded file");
//					}
//				}
//
//				ClientEntity existingClient = code.isEmpty() ? null : existingClientsByCode.get(code.toLowerCase());
//
//				String pan = trimValue(client.getPan()).toUpperCase();
//
//				if (pan.isEmpty()) {
//					reasons.add("PAN is required");
//				} else if (!pan.matches("^[A-Z]{5}[0-9]{4}[A-Z]$")) {
//					reasons.add("Invalid PAN format");
//				} else {
//					client.setPan(pan);
//
//					boolean sameExistingPan = existingClient != null && existingClient.getPan() != null
//							&& existingClient.getPan().trim().equalsIgnoreCase(pan);
//
//					if (!sameExistingPan && clientRepository.existsByPan(pan)) {
//						reasons.add("PAN already exists: " + pan);
//					}
//				}
//
//				Short gstFlag = client.getGstFlag();
//
//				if (gstFlag == null) {
//					reasons.add("GST Applicable is required");
//				} else if (gstFlag != 0 && gstFlag != 1) {
//					reasons.add("GST Applicable must be Yes/No or 1/0");
//				}
//
//				String gst = trimValue(client.getGstNo()).toUpperCase();
//
//				if (gstFlag != null && gstFlag == 1) {
//
//					if (gst.isEmpty()) {
//						reasons.add("GST Number is required when GST Applicable is Yes");
//					} else if (!gst.matches("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$")) {
//						reasons.add("Invalid GST format");
//					} else {
//						client.setGstNo(gst);
//
//						boolean sameExistingGst = existingClient != null && existingClient.getGstNo() != null
//								&& existingClient.getGstNo().trim().equalsIgnoreCase(gst);
//
//						if (!sameExistingGst && existingGsts.contains(gst)) {
//							reasons.add("GST Number already exists");
//						}
//
//						if (!excelGsts.add(gst)) {
//							reasons.add("Duplicate GST Number in uploaded file");
//						}
//					}
//
//				} else if (!gst.isEmpty()) {
//
//					if (!gst.matches("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$")) {
//						reasons.add("Invalid GST format");
//					} else {
//						client.setGstNo(gst);
//					}
//
//				} else {
//					client.setGstNo(null);
//				}
//
//				Short taxFlag = client.getTaxFlag();
//
//				if (taxFlag == null) {
//					reasons.add("TDS Applicable is required");
//				} else if (taxFlag != 0 && taxFlag != 1) {
//					reasons.add("TDS Applicable must be Yes/No or 1/0");
//				}
//
//				String tan = trimValue(client.getTan()).toUpperCase();
//
//				if (tan.isEmpty()) {
//					reasons.add("TAN is required");
//				} else if (!tan.matches("^[A-Z]{4}[0-9]{5}[A-Z]$")) {
//					reasons.add("Invalid TAN format");
//				} else {
//					client.setTan(tan);
//				}
//
//				Short crmFlag = client.getCrmFlag();
//
//				if (crmFlag == null) {
//					reasons.add("CRM Applicable is required");
//				} else if (crmFlag != 0 && crmFlag != 1) {
//					reasons.add("CRM Applicable must be Yes/No or 1/0");
//				}
//
//				Short accountsFlag = client.getAccountsFlag();
//
//				if (accountsFlag == null) {
//					reasons.add("Accounts Applicable is required");
//				} else if (accountsFlag != 0 && accountsFlag != 1) {
//					reasons.add("Accounts Applicable must be Yes/No or 1/0");
//				}
//
//				if (client.getStateId() == null || client.getStateId() == 0) {
//					String stateName = client.getStateNameForExcel();
//
//					if (stateName == null || stateName.trim().isEmpty()) {
//						reasons.add("State is required");
//					} else {
//						reasons.add("Invalid State name: " + stateName);
//					}
//				}
//
//				String addressLine1 = trimValue(client.getAddressLine1());
//
//				if (addressLine1.isEmpty()) {
//					reasons.add("Address Line 1 is required");
//				} else {
//					client.setAddressLine1(addressLine1);
//				}
//
//				String addressLine2 = trimValue(client.getAddressLine2());
//				client.setAddressLine2(addressLine2.isEmpty() ? null : addressLine2);
//
//				String city = trimValue(client.getCity());
//
//				if (city.isEmpty()) {
//					reasons.add("City is required");
//				} else {
//					client.setCity(city);
//				}
//
//				String pincode = trimValue(client.getPincode());
//
//				if (pincode.isEmpty()) {
//					reasons.add("Pincode is required");
//				} else if (!pincode.matches("^[0-9]{6}$")) {
//					reasons.add("Pincode must be exactly 6 digits");
//				} else {
//					client.setPincode(pincode);
//				}
//
//				String contactName = trimValue(client.getContactName());
//
//				if (contactName.isEmpty()) {
//					reasons.add("Society Contact Person Name is required");
//				} else {
//					client.setContactName(contactName);
//				}
//
//				String contactEmail = trimValue(client.getContactEmail());
//
//				if (contactEmail.isEmpty()) {
//					reasons.add("Society Contact Person Email is required");
//				} else if (!isValidEmail(contactEmail)) {
//					reasons.add("Invalid Society Contact Person Email");
//				} else {
//					client.setContactEmail(contactEmail);
//				}
//
//				String contactMobile = trimValue(client.getContactMobile());
//
//				if (contactMobile.isEmpty()) {
//					reasons.add("Society Contact Person Mobile is required");
//				} else if (!contactMobile.matches("^[0-9]{10}$")) {
//					reasons.add("Society Contact Person Mobile must contain exactly 10 digits");
//				} else {
//					client.setContactMobile(contactMobile);
//				}
//
//				String emails = trimValue(client.getEmails());
//
//				if (!emails.isEmpty() && !isValidEmailList(emails)) {
//					reasons.add("Invalid CC Email format");
//				} else {
//					client.setEmails(emails.isEmpty() ? null : emails);
//				}
//
//				String crmTlEmail = trimValue(client.getCrmTlEmailForExcel());
//				String crmExecutiveEmail = trimValue(client.getCrmExecutiveEmailForExcel());
//
//				if (crmFlag != null && crmFlag == 1) {
//
//					resolveTeamUser(crmTlEmail, 6, "CRM - TL", client::setCrmTl, reasons);
//
//					resolveTeamUser(crmExecutiveEmail, 7, "CRM - Executive", client::setCrmExecutive, reasons);
//
//				} else if (crmFlag != null && crmFlag == 0) {
//
//					if (!crmTlEmail.isEmpty()) {
//						reasons.add("CRM TL cannot be assigned when CRM Applicable is NO");
//					}
//
//					if (!crmExecutiveEmail.isEmpty()) {
//						reasons.add("CRM Executive cannot be assigned when CRM Applicable is NO");
//					}
//
//					client.setCrmTl(null);
//					client.setCrmExecutive(null);
//				}
//
//				String accTlEmail = trimValue(client.getAccTlEmailForExcel());
//				String accExecutiveEmail = trimValue(client.getAccExecutiveEmailForExcel());
//
//				if (accountsFlag != null && accountsFlag == 1) {
//
//					resolveTeamUser(accTlEmail, 8, "Accounts - TL", client::setAccTl, reasons);
//
//					resolveTeamUser(accExecutiveEmail, 9, "Accounts - Executive", client::setAccExecutive, reasons);
//
//				} else if (accountsFlag != null && accountsFlag == 0) {
//
//					if (!accTlEmail.isEmpty()) {
//						reasons.add("Accounts TL cannot be assigned when Accounts Applicable is NO");
//					}
//
//					if (!accExecutiveEmail.isEmpty()) {
//						reasons.add("Accounts Executive cannot be assigned when Accounts Applicable is NO");
//					}
//
//					client.setAccTl(null);
//					client.setAccExecutive(null);
//				}
//
//				if (client.getSocietyDate() == null) {
//					reasons.add("Society Registration Date is required");
//				}
//
//				if (client.getLastElection() == null) {
//					reasons.add("Last Election Date is required");
//				} else if (client.getSocietyDate() != null
//						&& !client.getLastElection().isAfter(client.getSocietyDate())) {
//					reasons.add("Last Election Date must be after Society Registration Date");
//				}
//
//				if (client.getCoopDate() == null) {
//					reasons.add("Co-op Date is required");
//				} else if (client.getSocietyDate() != null && !client.getCoopDate().isAfter(client.getSocietyDate())) {
//					reasons.add("Co-op Date must be after Society Registration Date");
//				}
//
//				if (client.getNextElectionDue() == null) {
//					reasons.add("Next Election Due Date is required");
//				} else {
//					if (client.getSocietyDate() != null
//							&& !client.getNextElectionDue().isAfter(client.getSocietyDate())) {
//						reasons.add("Next Election Due Date must be after Society Registration Date");
//					}
//
//					if (client.getLastElection() != null
//							&& !client.getNextElectionDue().isAfter(client.getLastElection())) {
//						reasons.add("Next Election Due Date must be after Last Election Date");
//					}
//				}
//
//				String registrationNo = trimValue(client.getRegistrationNo());
//
//				if (registrationNo.isEmpty()) {
//					reasons.add("Society Registration No. is required");
//				} else {
//					client.setRegistrationNo(registrationNo);
//				}
//
//				if (client.getNoOfMembers() == null || client.getNoOfMembers() <= 0) {
//					reasons.add("No. of Members must be greater than 0");
//				}
//				
//				if (client.getOutstanding() == null || client.getOutstanding() <= 0) {
//					reasons.add("Outstanding must be greater than 0");
//				}
//
//				if (client.getStartDate() == null) {
//					reasons.add("Start Date is required");
//				} else if (client.getSocietyDate() != null && client.getStartDate().isBefore(client.getSocietyDate())) {
//					reasons.add("Start Date cannot be earlier than Society Registration Date");
//				}
//
//				String location = trimValue(client.getLocation());
//
//				if (location.isEmpty()) {
//					reasons.add("Location is required");
//				} else {
//					client.setLocation(location);
//				}
//
//				String planName = trimValue(client.getPlanNameForExcel());
//
//				if (planName.isEmpty()) {
//					reasons.add("Plan is required");
//				} else if (client.getPlanId() == null || client.getPlanId() == 0) {
//					reasons.add("Invalid Plan name: " + planName);
//				}
//
//				Short status = client.getStatus();
//
//				if (status == null) {
//					reasons.add("Status is required. Allowed values: 1=Active, 2=Inactive");
//				} else if (status != 1 && status != 2) {
//					reasons.add("Invalid Status. Allowed values: 1=Active, 2=Inactive");
//				}
//
//				validateCommitteeContacts(client, reasons);

				// ================= 1. PLAN =================
				String planName = trimValue(client.getPlanNameForExcel());

				if (planName.isEmpty()) {
					reasons.add("Plan is required");
				} else if (client.getPlanId() == null || client.getPlanId() == 0) {
					reasons.add("Invalid Plan name: " + planName);
				}

				// ================= 2. START DATE =================
				if (client.getStartDate() == null) {
					reasons.add("Start Date is required");
				} else if (client.getSocietyDate() != null && client.getStartDate().isBefore(client.getSocietyDate())) {
					reasons.add("Start Date cannot be earlier than Society Registration Date");
				}

				// ================= 3. CRM APPLICABLE =================
				Short crmFlag = client.getCrmFlag();

				if (crmFlag == null) {
					reasons.add("CRM Applicable is required");
				} else if (crmFlag != 0 && crmFlag != 1) {
					reasons.add("CRM Applicable must be Yes/No or 1/0");
				}

				// ================= 4. ACCOUNTS APPLICABLE =================
				Short accountsFlag = client.getAccountsFlag();

				if (accountsFlag == null) {
					reasons.add("Accounts Applicable is required");
				} else if (accountsFlag != 0 && accountsFlag != 1) {
					reasons.add("Accounts Applicable must be Yes/No or 1/0");
				}

				// ================= 5. CRM - TL =================
				String crmTlEmail = trimValue(client.getCrmTlEmailForExcel());

				if (crmFlag != null && crmFlag == 1) {
					resolveTeamUser(crmTlEmail, 6, "CRM - TL", client::setCrmTl, reasons);
				} else if (crmFlag != null && crmFlag == 0) {
					if (!crmTlEmail.isEmpty()) {
						reasons.add("CRM TL cannot be assigned when CRM Applicable is NO");
					}
					client.setCrmTl(null);
				}

				// ================= 6. CRM - EXECUTIVE =================
				String crmExecutiveEmail = trimValue(client.getCrmExecutiveEmailForExcel());

				if (crmFlag != null && crmFlag == 1) {
					resolveTeamUser(crmExecutiveEmail, 7, "CRM - Executive", client::setCrmExecutive, reasons);
				} else if (crmFlag != null && crmFlag == 0) {
					if (!crmExecutiveEmail.isEmpty()) {
						reasons.add("CRM Executive cannot be assigned when CRM Applicable is NO");
					}
					client.setCrmExecutive(null);
				}
				
				// Validate CRM Executive reporting TL
				if (crmFlag != null && crmFlag == 1
				        && client.getCrmTl() != null
				        && client.getCrmExecutive() != null) {

				    Integer reportingTlId = userLoginRepository.findReportingPersonId(
				            client.getCrmExecutive(), 7);

				    if (!Objects.equals(reportingTlId, client.getCrmTl())) {
				        reasons.add("CRM Executive '" + crmExecutiveEmail
				                + "' does not belong to CRM TL '" + crmTlEmail + "'");
				    }
				}

				// ================= 7. ACCOUNTS - TL =================
				String accTlEmail = trimValue(client.getAccTlEmailForExcel());

				if (accountsFlag != null && accountsFlag == 1) {
					resolveTeamUser(accTlEmail, 8, "Accounts - TL", client::setAccTl, reasons);
				} else if (accountsFlag != null && accountsFlag == 0) {
					if (!accTlEmail.isEmpty()) {
						reasons.add("Accounts TL cannot be assigned when Accounts Applicable is NO");
					}
					client.setAccTl(null);
				}

				// ================= 8. ACCOUNTS - EXECUTIVE =================
				String accExecutiveEmail = trimValue(client.getAccExecutiveEmailForExcel());

				if (accountsFlag != null && accountsFlag == 1) {
					resolveTeamUser(accExecutiveEmail, 9, "Accounts - Executive", client::setAccExecutive, reasons);
				} else if (accountsFlag != null && accountsFlag == 0) {
					if (!accExecutiveEmail.isEmpty()) {
						reasons.add("Accounts Executive cannot be assigned when Accounts Applicable is NO");
					}
					client.setAccExecutive(null);
				}
				
				// Validate Accounts Executive reporting TL
				if (accountsFlag != null && accountsFlag == 1
				        && client.getAccTl() != null
				        && client.getAccExecutive() != null) {

				    Integer reportingTlId = userLoginRepository.findReportingPersonId(
				            client.getAccExecutive(), 9);

				    if (!Objects.equals(reportingTlId, client.getAccTl())) {
				        reasons.add("Accounts Executive '" + accExecutiveEmail
				                + "' does not belong to Accounts TL '" + accTlEmail + "'");
				    }
				}

				// ================= 9. CLIENT NAME =================
				String name = trimValue(client.getName());

				if (name.isEmpty()) {
					reasons.add("Client Name is required");
				} else if (name.length() < 2 || name.length() > 100) {
					reasons.add("Client Name must be between 2 and 100 characters");
				} else {
					client.setName(name);
				}

				// ================= 10. CLIENT CODE =================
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

				// ================= 11. TDS APPLICABLE =================
				Short taxFlag = client.getTaxFlag();

				if (taxFlag == null) {
					reasons.add("TDS Applicable is required");
				} else if (taxFlag != 0 && taxFlag != 1) {
					reasons.add("TDS Applicable must be Yes/No or 1/0");
				}

				// ================= 12. PAN =================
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

				// ================= 13. GST APPLICABLE =================
				Short gstFlag = client.getGstFlag();

				if (gstFlag == null) {
					reasons.add("GST Applicable is required");
				} else if (gstFlag != 0 && gstFlag != 1) {
					reasons.add("GST Applicable must be Yes/No or 1/0");
				}

				// ================= 14. GST NUMBER =================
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

				// ================= 15. TAN =================
				String tan = trimValue(client.getTan()).toUpperCase();

				if (tan.isEmpty()) {
					reasons.add("TAN is required");
				} else if (!tan.matches("^[A-Z]{4}[0-9]{5}[A-Z]$")) {
					reasons.add("Invalid TAN format");
				} else {
					client.setTan(tan);
				}

				// ================= 16. ADDRESS LINE 1 =================
				String addressLine1 = trimValue(client.getAddressLine1());

				if (addressLine1.isEmpty()) {
					reasons.add("Address Line 1 is required");
				} else {
					client.setAddressLine1(addressLine1);
				}

				// ================= 17. ADDRESS LINE 2 =================
				String addressLine2 = trimValue(client.getAddressLine2());
				client.setAddressLine2(addressLine2.isEmpty() ? null : addressLine2);

				// ================= 18. CITY =================
				String city = trimValue(client.getCity());

				if (city.isEmpty()) {
					reasons.add("City is required");
				} else {
					client.setCity(city);
				}

				// ================= 19. STATE =================
				if (client.getStateId() == null || client.getStateId() == 0) {
					String stateName = client.getStateNameForExcel();

					if (stateName == null || stateName.trim().isEmpty()) {
						reasons.add("State is required");
					} else {
						reasons.add("Invalid State name: " + stateName);
					}
				}

				// ================= 20. LOCATION =================
				String location = trimValue(client.getLocation());

				if (location.isEmpty()) {
					reasons.add("Location is required");
				} else {
					client.setLocation(location);
				}

				// ================= 21. PINCODE =================
				String pincode = trimValue(client.getPincode());

				if (pincode.isEmpty()) {
					reasons.add("Pincode is required");
				} else if (!pincode.matches("^[0-9]{6}$")) {
					reasons.add("Pincode must be exactly 6 digits");
				} else {
					client.setPincode(pincode);
				}

				// ================= 22. SOCIETY CONTACT PERSON NAME =================
				String contactName = trimValue(client.getContactName());

				if (contactName.isEmpty()) {
					reasons.add("Society Contact Person Name is required");
				} else {
					client.setContactName(contactName);
				}

				// ================= 23. SOCIETY CONTACT PERSON EMAIL =================
				String contactEmail = trimValue(client.getContactEmail());

				if (contactEmail.isEmpty()) {
					reasons.add("Society Contact Person Email is required");
				} else if (!isValidEmail(contactEmail)) {
					reasons.add("Invalid Society Contact Person Email");
				} else {
					client.setContactEmail(contactEmail);
				}

				// ================= 24. SOCIETY CONTACT PERSON MOBILE =================
				String contactMobile = trimValue(client.getContactMobile());

				if (contactMobile.isEmpty()) {
					reasons.add("Society Contact Person Mobile is required");
				} else if (!contactMobile.matches("^[0-9]{10}$")) {
					reasons.add("Society Contact Person Mobile must contain exactly 10 digits");
				} else {
					client.setContactMobile(contactMobile);
				}

				// ================= 25. CC EMAIL =================
				String emails = trimValue(client.getEmails());

				if (!emails.isEmpty() && !isValidEmailList(emails)) {
					reasons.add("Invalid CC Email format");
				} else {
					client.setEmails(emails.isEmpty() ? null : emails);
				}

				// ================= 26. CHAIRMAN, SECRETARY, TREASURER AND COMMITTEE MEMBERS
				// =================
				validateCommitteeContacts(client, reasons);

				// ================= 27. LAST ELECTION DATE =================
				if (client.getLastElection() == null) {
					reasons.add("Last Election Date is required");
				} else if (client.getSocietyDate() != null
						&& !client.getLastElection().isAfter(client.getSocietyDate())) {
					reasons.add("Last Election Date must be after Society Registration Date");
				}

				// ================= 28. CO-OP DATE =================
				if (client.getCoopDate() == null) {
					reasons.add("Co-op Date is required");
				} else if (client.getSocietyDate() != null && !client.getCoopDate().isAfter(client.getSocietyDate())) {
					reasons.add("Co-op Date must be after Society Registration Date");
				}

				// ================= 29. NEXT ELECTION DUE DATE =================
				if (client.getNextElectionDue() == null) {
					reasons.add("Next Election Due Date is required");
				} else {
					if (client.getSocietyDate() != null
							&& !client.getNextElectionDue().isAfter(client.getSocietyDate())) {
						reasons.add("Next Election Due Date must be after Society Registration Date");
					}

					if (client.getLastElection() != null
							&& !client.getNextElectionDue().isAfter(client.getLastElection())) {
						reasons.add("Next Election Due Date must be after Last Election Date");
					}
				}

				// ================= 30. OUTSTANDING =================
				if (client.getOutstanding() == null || client.getOutstanding() <= 0) {
					reasons.add("Outstanding must be greater than 0");
				}

				// ================= 31. SOCIETY REGISTRATION DATE =================
				if (client.getSocietyDate() == null) {
					reasons.add("Society Registration Date is required");
				}

				// ================= 32. SOCIETY REGISTRATION NUMBER =================
				String registrationNo = trimValue(client.getRegistrationNo());

				if (registrationNo.isEmpty()) {
					reasons.add("Society Registration No. is required");
				} else {
					client.setRegistrationNo(registrationNo);
				}

				// ================= 33. NO. OF MEMBERS =================
				if (client.getNoOfMembers() == null || client.getNoOfMembers() <= 0) {
					reasons.add("No. of Members must be greater than 0");
				}

				// ================= 34. STATUS =================
				Short status = client.getStatus();

				if (status == null) {
					reasons.add("Status is required. Allowed values: 1=Active, 2=Inactive");
				} else if (status != 1 && status != 2) {
					reasons.add("Invalid Status. Allowed values: 1=Active, 2=Inactive");
				}

				if (!reasons.isEmpty()) {
					String reason = String.join("; ", reasons);

					skipped.add(rowIdentifier + " (" + reason + ")");
					addFailedRecord(failedRecords, client, reason);

					continue;
				}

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

		if (!validClients.isEmpty()) {
			savedClients = clientRepository.saveAll(validClients);
		}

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

//				msg += ". Failed records exported.";

			} catch (Exception e) {
				msg += ". Failed to export: " + e.getMessage();
			}
		}

		return new ApiResponse<>(true, msg, savedClients, downloadPath);
	}

	private void addFailedRecord(List<Map<String, String>> failedRecords, ClientEntity client, String reason) {

		Map<String, String> map = new LinkedHashMap<>();

//		map.put("Sr. No", client.getExcelRowNumber() != null ? client.getExcelRowNumber().toString() : "");
		map.put("Excel Row Number", client.getExcelRowNumber() != null ? client.getExcelRowNumber().toString() : "");

		map.put("Plan", trimValue(client.getPlanNameForExcel()));
		map.put("Start Date (DD-MM-YYYY)", formatExcelDate(client.getStartDate()));
		map.put("CRM Applicable (Yes/No)",
				client.getCrmFlag() != null ? (client.getCrmFlag() == 1 ? "Yes" : "No") : "");

		map.put("Accounts Applicable (Yes/No)",
				client.getAccountsFlag() != null ? (client.getAccountsFlag() == 1 ? "Yes" : "No") : "");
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
		map.put("CC Email", trimValue(client.getEmails()));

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

		target.setName(source.getName());
		target.setCode(source.getCode());
		target.setPan(source.getPan());
		target.setTan(source.getTan());

		target.setGstFlag(source.getGstFlag());
		target.setGstNo(source.getGstNo());
		target.setTaxFlag(source.getTaxFlag());
		target.setCrmFlag(source.getCrmFlag());
		target.setAccountsFlag(source.getAccountsFlag());

		target.setAddressLine1(source.getAddressLine1());
		target.setAddressLine2(source.getAddressLine2());
		target.setCity(source.getCity());
		target.setStateId(source.getStateId());
		target.setLocation(source.getLocation());
		target.setPincode(source.getPincode());

		target.setContactName(source.getContactName());
		target.setContactEmail(source.getContactEmail());
		target.setContactMobile(source.getContactMobile());
		target.setEmails(source.getEmails());

		target.setStartDate(source.getStartDate());
		target.setOutstanding(source.getOutstanding());

		target.setPlanId(source.getPlanId());

		target.setCrmTl(source.getCrmTl());
		target.setCrmExecutive(source.getCrmExecutive());
		target.setAccTl(source.getAccTl());
		target.setAccExecutive(source.getAccExecutive());

		target.setLastElection(source.getLastElection());
		target.setCoopDate(source.getCoopDate());
		target.setNextElectionDue(source.getNextElectionDue());
		target.setSocietyDate(source.getSocietyDate());
		target.setRegistrationNo(source.getRegistrationNo());
		target.setNoOfMembers(source.getNoOfMembers());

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

			String designation;

			if (i == 1) {
				designation = "Chairman";
			} else if (i == 2) {
				designation = "Secretary";
			} else if (i == 3) {
				designation = "Treasurer";
			} else {
				designation = "Committee Member " + (i - 3);
			}

			String mobile = trimValue((String) wrapper.getPropertyValue("contactMobile" + i));
			String email = trimValue((String) wrapper.getPropertyValue("contactEmail" + i));

			if (!mobile.isEmpty() && !mobile.matches("^[0-9]{10}$")) {
				reasons.add(designation + " Mobile must contain exactly 10 digits");
			}

			if (!email.isEmpty() && !isValidEmail(email)) {
				reasons.add("Invalid " + designation + " Email");
			}
		}
	}

	private boolean isValidEmail(String email) {
		if (email == null || email.trim().isEmpty()) {
			return false;
		}

		return EMAIL_PATTERN.matcher(email.trim()).matches();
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
			return null;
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

		String[] emailArray = emails.split(",", -1);

		for (String email : emailArray) {

			String trimmedEmail = email.trim();

			if (trimmedEmail.isEmpty() || !isValidEmail(trimmedEmail)) {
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
				"CRM Applicable (Yes/No)", "Accounts Applicable (Yes/No)", "CRM - TL (email ID)",
				"CRM - Executive (email ID)", "Accounts - TL (email ID)", "Accounts Executive (email ID)",
				"Client Name", "Client Code (Tally)", "TDS Applicable (Yes/No)", "PAN", "GST Applicable (Yes/No)",
				"GST Number", "TAN", "Address Line 1", "Address Line 2", "City", "State", "Location", "Pincode",
				"Society Contact Person Name", "Society Contact Person Email", "Society Contact Person Mobile",
				"CC Email"));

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

		expectedHeaders.addAll(Arrays.asList("Last Election Date (DD-MM-YYYY)", "Co-op Date (DD-MM-YYYY)",
				"Next Election Due Date (DD-MM-YYYY)", "Outstanding", "Society Registration Date (DD-MM-YYYY)",
				"Society Registration No.", "No. of Members", "Status"));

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

		UserLoginEntity manager = userLoginRepository.findById(managerId)
				.orElseThrow(() -> new RuntimeException("Society Manager not found with id: " + managerId));

		if (manager.getStatus() != 1) {
			throw new RuntimeException("Selected Society manager is not active");
		}

		String newManagerName = manager.getFirstName();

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

//	public List<UserActiveDTO> getCrmExecutiveUsers() {
//		return userLoginRepository.getUsersByDesignation(7);
//	}

	public List<UserActiveDTO> getCrmExecutiveUsers(Integer crmTlId) {
		return userLoginRepository.getExecutivesByTL(7, crmTlId);
	}

	public List<UserActiveDTO> getAccountsTlUsers() {
		return userLoginRepository.getUsersByDesignation(8);
	}

//	public List<UserActiveDTO> getAccountsExecutiveUsers() {
//		return userLoginRepository.getUsersByDesignation(9);
//	}

	public List<UserActiveDTO> getAccountsExecutiveUsers(Integer accountsTlId) {
		return userLoginRepository.getExecutivesByTL(9, accountsTlId);
	}

//	@Transactional
//	public ApiResponse<ClientEntity> updateClientTeamAssignment(ClientDTO dto, HttpServletRequest httpRequest) {
//
//		if (dto.getClientId() == null || dto.getClientId() <= 0) {
//			return new ApiResponse<>(false, "Invalid client.", null);
//		}
//
//		if (dto.getAssignedUserId() == null || dto.getAssignedUserId() <= 0) {
//			return new ApiResponse<>(false, "Please select a valid team user.", null);
//		}
//
//		if (dto.getUserId() == null || dto.getUserId() <= 0) {
//			return new ApiResponse<>(false, "Invalid user.", null);
//		}
//
//		if (dto.getTeamType() == null || dto.getTeamType().trim().isEmpty()) {
//			return new ApiResponse<>(false, "Invalid team type.", null);
//		}
//
//		Optional<ClientEntity> clientOptional = clientRepository.findById(dto.getClientId());
//
//		if (clientOptional.isEmpty()) {
//			return new ApiResponse<>(false, "Client not found.", null);
//		}
//
//		Optional<UserLoginEntity> teamUserOptional = userLoginRepository.findById(dto.getAssignedUserId());
//
//		if (teamUserOptional.isEmpty()) {
//			return new ApiResponse<>(false, "Selected team user not found.", null);
//		}
//
//		UserLoginEntity teamUser = teamUserOptional.get();
//
//		ClientEntity client = clientOptional.get();
//
//		if (teamUser.getStatus() != 1) {
//			return new ApiResponse<>(false, "Selected team user is inactive.", null);
//		}
//
//		String action;
//		Integer designationId = teamUser.getDesignationId();
//
//		switch (dto.getTeamType()) {
//
//		case "crmTl":
//
//			if (!Short.valueOf((short) 1).equals(client.getCrmFlag())) {
//				return new ApiResponse<>(false, "CRM is not applicable for this client.", null);
//			}
//
//			if (!Integer.valueOf(6).equals(designationId)) {
//				return new ApiResponse<>(false, "Please select a valid CRM TL.", null);
//			}
//
//			client.setCrmTl(dto.getAssignedUserId());
//			action = "CRM - TL Updated";
//			break;
//
//		case "crmExecutive":
//
//			if (!Short.valueOf((short) 1).equals(client.getCrmFlag())) {
//				return new ApiResponse<>(false, "CRM is not applicable for this client.", null);
//			}
//
//			if (!Integer.valueOf(7).equals(designationId)) {
//				return new ApiResponse<>(false, "Please select a valid CRM Executive.", null);
//			}
//
//			client.setCrmExecutive(dto.getAssignedUserId());
//			action = "CRM - Executive Updated";
//			break;
//
//		case "accTl":
//
//			if (!Short.valueOf((short) 1).equals(client.getAccountsFlag())) {
//				return new ApiResponse<>(false, "Accounts is not applicable for this client.", null);
//			}
//
//			if (!Integer.valueOf(8).equals(designationId)) {
//				return new ApiResponse<>(false, "Please select a valid Accounts TL.", null);
//			}
//
//			client.setAccTl(dto.getAssignedUserId());
//			action = "Accounts - TL Updated";
//			break;
//
//		case "accExecutive":
//
//			if (!Short.valueOf((short) 1).equals(client.getAccountsFlag())) {
//				return new ApiResponse<>(false, "Accounts is not applicable for this client.", null);
//			}
//
//			if (!Integer.valueOf(9).equals(designationId)) {
//				return new ApiResponse<>(false, "Please select a valid Accounts Executive.", null);
//			}
//
//			client.setAccExecutive(dto.getAssignedUserId());
//			action = "Accounts - Executive Updated";
//			break;
//
//		default:
//			return new ApiResponse<>(false, "Invalid team type.", null);
//		}
//
//		client.setModdate(Timestamp.from(Instant.now()));
//
//		ClientEntity saved = clientRepository.save(client);
//
//		commonFunction.createHistoryAccess(saved.getUserId(), commonFunction.resolveClientIp(httpRequest),
//				commonFunction.getLocalIp(), action, 8, saved.getClientId(), -1);
//
//		return new ApiResponse<>(true, action + " successfully.", saved);
//	}

	@Transactional
	public ApiResponse<ClientEntity> updateClientTeamAssignment(ClientDTO dto, HttpServletRequest httpRequest) {

		if (dto.getClientId() == null || dto.getClientId() <= 0) {
			return new ApiResponse<>(false, "Invalid client.", null);
		}

		if (dto.getAssignedUserId() == null || dto.getAssignedUserId() <= 0) {
			return new ApiResponse<>(false, "Please select a valid team user.", null);
		}

		if (dto.getUserId() == null || dto.getUserId() <= 0) {
			return new ApiResponse<>(false, "Invalid user.", null);
		}

		if (dto.getTeamType() == null || dto.getTeamType().trim().isEmpty()) {
			return new ApiResponse<>(false, "Invalid team type.", null);
		}

		Optional<ClientEntity> clientOptional = clientRepository.findById(dto.getClientId());

		if (clientOptional.isEmpty()) {
			return new ApiResponse<>(false, "Client not found.", null);
		}

		Optional<UserLoginEntity> teamUserOptional = userLoginRepository.findById(dto.getAssignedUserId());

		if (teamUserOptional.isEmpty()) {
			return new ApiResponse<>(false, "Selected team user not found.", null);
		}

		UserLoginEntity teamUser = teamUserOptional.get();
		ClientEntity client = clientOptional.get();

		if (teamUser.getStatus() != 1) {
			return new ApiResponse<>(false, "Selected team user is inactive.", null);
		}

		String action;
		Integer designationId = teamUser.getDesignationId();
		Integer oldAssignedUserId = null;

		// Get the currently assigned user ID before updating
		switch (dto.getTeamType()) {

		case "crmTl":
			oldAssignedUserId = client.getCrmTl();
			break;

		case "crmExecutive":
			oldAssignedUserId = client.getCrmExecutive();
			break;

		case "accTl":
			oldAssignedUserId = client.getAccTl();
			break;

		case "accExecutive":
			oldAssignedUserId = client.getAccExecutive();
			break;

		default:
			return new ApiResponse<>(false, "Invalid team type.", null);
		}

		// Fetch old user's name
		String oldManagerName = null;

		if (oldAssignedUserId != null && oldAssignedUserId > 0) {
			oldManagerName = userLoginRepository.findById(oldAssignedUserId).map(UserLoginEntity::getFirstName)
					.orElse(null);
		}

		switch (dto.getTeamType()) {

		case "crmTl":

			if (!Short.valueOf((short) 1).equals(client.getCrmFlag())) {
				return new ApiResponse<>(false, "CRM is not applicable for this client.", null);
			}

			if (!Integer.valueOf(6).equals(designationId)) {
				return new ApiResponse<>(false, "Please select a valid CRM TL.", null);
			}

			client.setCrmTl(dto.getAssignedUserId());
			action = "CRM - TL Updated";
			break;

		case "crmExecutive":

			if (!Short.valueOf((short) 1).equals(client.getCrmFlag())) {
				return new ApiResponse<>(false, "CRM is not applicable for this client.", null);
			}

			if (!Integer.valueOf(7).equals(designationId)) {
				return new ApiResponse<>(false, "Please select a valid CRM Executive.", null);
			}

			client.setCrmExecutive(dto.getAssignedUserId());
			action = "CRM - Executive Updated";
			break;

		case "accTl":

			if (!Short.valueOf((short) 1).equals(client.getAccountsFlag())) {
				return new ApiResponse<>(false, "Accounts is not applicable for this client.", null);
			}

			if (!Integer.valueOf(8).equals(designationId)) {
				return new ApiResponse<>(false, "Please select a valid Accounts TL.", null);
			}

			client.setAccTl(dto.getAssignedUserId());
			action = "Accounts - TL Updated";
			break;

		case "accExecutive":

			if (!Short.valueOf((short) 1).equals(client.getAccountsFlag())) {
				return new ApiResponse<>(false, "Accounts is not applicable for this client.", null);
			}

			if (!Integer.valueOf(9).equals(designationId)) {
				return new ApiResponse<>(false, "Please select a valid Accounts Executive.", null);
			}

			client.setAccExecutive(dto.getAssignedUserId());
			action = "Accounts - Executive Updated";
			break;

		default:
			return new ApiResponse<>(false, "Invalid team type.", null);
		}

		client.setModdate(Timestamp.from(Instant.now()));

		ClientEntity saved = clientRepository.save(client);

		String newManagerName = teamUser.getFirstName();

		String historyMessage;

		if (oldManagerName == null || oldManagerName.trim().isEmpty()) {
			historyMessage = action + " Assigned to " + newManagerName;
		} else {
			historyMessage = action + " Changed from " + oldManagerName + " to " + newManagerName;
		}

		commonFunction.createHistoryAccess(saved.getUserId(), commonFunction.resolveClientIp(httpRequest),
				commonFunction.getLocalIp(), historyMessage, 8, saved.getClientId(), -1);

		return new ApiResponse<>(true, action + " successfully.", saved);
	}
}
