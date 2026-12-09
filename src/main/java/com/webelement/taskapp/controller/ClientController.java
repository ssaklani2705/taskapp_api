package com.webelement.taskapp.controller;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.dto.ApiResponse;
import com.webelement.taskapp.dto.ClientDTO;
import com.webelement.taskapp.dto.UserActiveDTO;
import com.webelement.taskapp.entity.ClientEntity;
import com.webelement.taskapp.repo.ClientRepository;

import com.webelement.taskapp.service.ClientService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/admin")
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@RequiredArgsConstructor
public class ClientController {

	private final ClientService clientService;
	private final ClientRepository clientRepository;

	@PostMapping("/addOrUpdateClient")
	public ResponseEntity<ApiResponse<ClientEntity>> addOrUpdateClient(@RequestBody ClientEntity client,
			HttpServletRequest httpRequest) {
		ApiResponse<ClientEntity> response = clientService.addOrUpdateClient(client, httpRequest);
		return ResponseEntity.ok(response);
	}

	@GetMapping("/clientDetails/{clientId}")
	public ResponseEntity<?> getClientDetailsById(@PathVariable int clientId) {
		ClientDTO client = clientService.getClientDetailsById(clientId);
		if (client != null) {
			return ResponseEntity.ok(client);
		} else {
			return ResponseEntity.notFound().build();
		}
	}

	@GetMapping("getClient/{clientId}")
	public ApiResponse<ClientEntity> getCClientById(@PathVariable Integer clientId) {
		Optional<ClientEntity> company = clientRepository.findById(clientId);
		if (company.isPresent()) {
			return new ApiResponse<>(true, "Client fetched successfully", company.get());
		} else {
			return new ApiResponse<>(false, "Client not found", null);
		}
	}

//	private static final Map<String, String> CLIENT_SORT_MAP = Map.of("name", "c.name", "code", "c.code", "status",
//			"c.status", "managerName", "u.firstName", "stateName", "s.name", "contactName", "c.contactName",
//			"contactEmail", "c.contactEmail", "city", "c.city", "regdate", "c.regdate");
//
//	@GetMapping("/getClientDetails")
//	public Map<String, Object> findClientDetails(@RequestParam int page, @RequestParam int size,
//			@RequestParam(defaultValue = "0") Short status, @RequestParam(defaultValue = "0") Integer managerId,
//			@RequestParam(defaultValue = "0") Integer stateId, @RequestParam(required = false) Short gstFlag,
//			@RequestParam(required = false) Short taxFlag, @RequestParam(defaultValue = "0") Integer planId,
//			@RequestParam(required = false) @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate fromDate,
//			@RequestParam(required = false) @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate toDate,
//			@RequestParam(required = false) String clientName, @RequestParam(required = false) String clientCode,
//			@RequestParam(required = false) String contactName, @RequestParam(required = false) String contactEmail,
//			@RequestParam(required = false) String search, @RequestParam(defaultValue = "name") String sortColumn,
//			@RequestParam(defaultValue = "asc") String sortDirection) {
//		String sortBy = CLIENT_SORT_MAP.getOrDefault(sortColumn, "c.name");
//		Sort.Direction direction = sortDirection.trim().equalsIgnoreCase("desc") ? Sort.Direction.DESC
//				: Sort.Direction.ASC;
//		sortBy = sortBy.replace("c.", "").replace("u.", "").replace("s.", "");
//		Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));
//		Page<ClientDTO> clientPage = clientService.findClientDetails(pageable, status, managerId, stateId, gstFlag,
//				taxFlag, planId, fromDate, toDate, clientName, clientCode, contactName, contactEmail, search);
//		Map<String, Object> response = new HashMap<>();
//		response.put("data", clientPage.getContent());
//		response.put("totalElements", clientPage.getTotalElements());
//		response.put("totalPages", clientPage.getTotalPages());
//		response.put("currentPage", clientPage.getNumber());
//		response.put("pageSize", clientPage.getSize());
//		return response;
//	}

	private static final Map<String, String> CLIENT_SORT_MAP = Map.ofEntries(Map.entry("name", "c.name"),
			Map.entry("code", "c.code"), Map.entry("status", "c.status"), Map.entry("stateName", "s.name"),
			Map.entry("contactName", "c.contactName"), Map.entry("contactEmail", "c.contactEmail"),
			Map.entry("contactMobile", "c.contactMobile"), Map.entry("city", "c.city"),
			Map.entry("regdate", "c.regdate"), Map.entry("tan", "c.tan"),
			Map.entry("registrationNo", "c.registrationNo"), Map.entry("lastElection", "c.lastElection"),
			Map.entry("coopDate", "c.coopDate"), Map.entry("nextElectionDue", "c.nextElectionDue"),
			Map.entry("societyDate", "c.societyDate"), Map.entry("crmTl", "c.crmTl"),
			Map.entry("crmExecutive", "c.crmExecutive"), Map.entry("accTl", "c.accTl"),
			Map.entry("accExecutive", "c.accExecutive"));

	@GetMapping("/getClientDetails")
	public Map<String, Object> findClientDetails(@RequestParam int page, @RequestParam int size,
			@RequestParam(defaultValue = "0") Short status, @RequestParam(defaultValue = "0") Integer stateId,
			@RequestParam(required = false) Short gstFlag, @RequestParam(required = false) Short taxFlag,
			@RequestParam(defaultValue = "0") Integer planId,
			@RequestParam(required = false) @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate fromDate,
			@RequestParam(required = false) @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate toDate,
			@RequestParam(required = false) String clientName, @RequestParam(required = false) String clientCode,
			@RequestParam(required = false) String contactName, @RequestParam(required = false) String contactEmail,
			@RequestParam(required = false) String search, @RequestParam(defaultValue = "name") String sortColumn,
			@RequestParam(defaultValue = "asc") String sortDirection) {

		String sortBy = CLIENT_SORT_MAP.getOrDefault(sortColumn, "c.name");

		Sort.Direction direction = sortDirection.trim().equalsIgnoreCase("desc") ? Sort.Direction.DESC
				: Sort.Direction.ASC;

		sortBy = sortBy.replace("c.", "").replace("s.", "");

		Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

		Page<ClientDTO> clientPage = clientService.findClientDetails(pageable, status, stateId, gstFlag, taxFlag,
				planId, fromDate, toDate, clientName, clientCode, contactName, contactEmail, search);

		Map<String, Object> response = new HashMap<>();
		response.put("data", clientPage.getContent());
		response.put("totalElements", clientPage.getTotalElements());
		response.put("totalPages", clientPage.getTotalPages());
		response.put("currentPage", clientPage.getNumber());
		response.put("pageSize", clientPage.getSize());

		return response;
	}

	@PostMapping("/deleteClient")
	public ResponseEntity<ResponseApi<String>> deleteClient(@RequestParam int clientId, @RequestParam int userId,
			HttpServletRequest httpRequest) throws Exception {
		return clientService.deleteClient(clientId, userId, httpRequest);
	}

	@PostMapping("/uploadClientsExcel")
	public ResponseEntity<ApiResponse<List<ClientEntity>>> uploadClientsExcel(@RequestParam("file") MultipartFile file,
			@RequestParam("userId") Integer userId, HttpServletRequest request) {
		try {
			if (file == null || file.isEmpty()) {
				return ResponseEntity.ok(new ApiResponse<>(false, "Please select an Excel file", null));
			}

			String fileName = file.getOriginalFilename();

			if (fileName == null
					|| !(fileName.toLowerCase().endsWith(".xlsx") || fileName.toLowerCase().endsWith(".xls"))) {
				return ResponseEntity.ok(new ApiResponse<>(false, "Only Excel files (.xlsx, .xls) are allowed", null));
			}

			List<ClientEntity> clients = clientService.readClientsFromExcel(file);

			ApiResponse<List<ClientEntity>> response = clientService.saveClientsFromExcel(clients, userId, request);

			return ResponseEntity.ok(response);
		} catch (Exception e) {
			return ResponseEntity.ok(new ApiResponse<>(false,
					e.getMessage() != null ? e.getMessage() : "Failed to upload Excel file", null));
		}
	}

	@PutMapping("/client/{clientId}/manager")
	public ResponseEntity<ApiResponse<String>> changeClientManager(@PathVariable Integer clientId,
			@RequestBody Map<String, Integer> request, HttpServletRequest httpRequest) {
		Integer managerId = request.get("managerId");
		Integer userId = request.get("userId");
		clientService.changeClientManager(clientId, managerId, userId, httpRequest);
		return ResponseEntity.ok(new ApiResponse<>(true, "Manager changed successfully", null));
	}

	@PostMapping("/updateClientOutstanding")
	public ResponseEntity<ApiResponse<ClientEntity>> updateClientOutstanding(@RequestBody ClientDTO dto,
			HttpServletRequest httpRequest) {
		ApiResponse<ClientEntity> response = clientService.updateClientOutstanding(dto, httpRequest);
		return ResponseEntity.ok(response);
	}

	@GetMapping("/active_clients")
	public ResponseEntity<List<ClientEntity>> findAllActiveClients() {
		return ResponseEntity.ok(clientService.findAllActiveClients());
	}

	@GetMapping("/getCrmTlUsers")
	public ResponseEntity<List<UserActiveDTO>> getCrmTlUsers() {
		return ResponseEntity.ok(clientService.getCrmTlUsers());
	}

//	@GetMapping("/getCrmExecutiveUsers")
//	public ResponseEntity<List<UserActiveDTO>> getCrmExecutiveUsers() {
//		return ResponseEntity.ok(clientService.getCrmExecutiveUsers());
//	}
	@GetMapping("/getCrmExecutiveUsers")
	public ResponseEntity<List<UserActiveDTO>> getCrmExecutiveUsers(@RequestParam Integer crmTlId) {
		return ResponseEntity.ok(clientService.getCrmExecutiveUsers(crmTlId));
	}

	@GetMapping("/getAccountsTlUsers")
	public ResponseEntity<List<UserActiveDTO>> getAccountsTlUsers() {
		return ResponseEntity.ok(clientService.getAccountsTlUsers());
	}

//	@GetMapping("/getAccountsExecutiveUsers")
//	public ResponseEntity<List<UserActiveDTO>> getAccountsExecutiveUsers() {
//		return ResponseEntity.ok(clientService.getAccountsExecutiveUsers());
//	}
	@GetMapping("/getAccountsExecutiveUsers")
	public ResponseEntity<List<UserActiveDTO>> getAccountsExecutiveUsers(@RequestParam Integer accountsTlId) {
		return ResponseEntity.ok(clientService.getAccountsExecutiveUsers(accountsTlId));
	}

	@PostMapping("/update-team-assignment")
	public ApiResponse<ClientEntity> updateClientTeamAssignment(@RequestBody ClientDTO dto,
			HttpServletRequest httpRequest) {

		return clientService.updateClientTeamAssignment(dto, httpRequest);
	}
}
