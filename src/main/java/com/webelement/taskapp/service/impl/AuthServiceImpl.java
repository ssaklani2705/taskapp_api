package com.webelement.taskapp.service.impl;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.webelement.taskapp.Exceptions.ApiException;
import com.webelement.taskapp.Exceptions.ResourceNotFoundException;
import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.dto.LoginRequest;
import com.webelement.taskapp.dto.LoginResponse;
import com.webelement.taskapp.dto.ModulePermissionDTO;
import com.webelement.taskapp.dto.SubordinateIds;
import com.webelement.taskapp.dto.UserInfo;

import com.webelement.taskapp.entity.SmtpEntity;
import com.webelement.taskapp.entity.UserAccessLogEntity;
import com.webelement.taskapp.entity.UserLoginEntity;
import com.webelement.taskapp.jwttoken.JwtUtil;
import com.webelement.taskapp.repo.SmtpRepo;
import com.webelement.taskapp.repo.UserLoginRepository;
import com.webelement.taskapp.service.AuthService;
import com.webelement.taskapp.service.CaptchaService;
import com.webelement.taskapp.service.LoginAttemptService;
import com.webelement.taskapp.service.MailService;

import com.webelement.taskapp.service.UserAccessLogService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
	private final CommonFunction commonFunction;
	private final UserLoginRepository userLoginRepository;
	private final SmtpRepo smtpRepo;
	private final UserAccessLogService accessLogService;
	private final MailService mailService;
	private final CaptchaService captchaService;
	private final LoginAttemptService attemptService;
	private final JwtUtil jwtUtil;
	private final CommonFunction helper;

	@Value("${file_maillog:}")
	private String file_maillog;

	@Value("${paths:}")
	private String paths;

	private HttpServletRequest httpRequest;

	@Override
	public ResponseEntity<ResponseApi<LoginResponse>> login(LoginRequest request) throws Exception {
		if (!captchaService.verifyAndConsume(request.getCaptchaId(), request.getCaptcha())) {
			throw ApiException.badRequest("Invalid captcha code.");
		}
		String loginId = request.getUsername() != null ? request.getUsername().trim().toLowerCase() : "";
		String password = request.getPassword() != null ? request.getPassword() : "";

//		if (attemptService.isBlocked(loginId)) {
//			throw ApiException.tooManyRequests("Too many failed attempts. Please try again in 15 minutes.");
//		}

		String iplocal = commonFunction.getLocalIp();
		String logintype = request.getLogintype();
		UserInfo info = helper.getUserAccess(loginId, password, iplocal, logintype);

		if (info == null) {
			attemptService.failed(loginId);
			throw ApiException.unauthorized("Invalid email or password.");
		}

		if (info.getStatus() < 1) {
			throw ApiException
					.accountExpiredException("Your account has been expired, please contact the administrator.");
		}

		int userId = info.getUserId();
		if (userId <= 0) {
			attemptService.failed(loginId);
			throw ApiException.unauthorized("Invalid email or password.");
		}

		String permission = info.getPermission() != null ? info.getPermission() : "";
		String loginTypeNorm = "manager".equals(logintype) ? "manager" : "other";
		String token = jwtUtil.generateAccessToken(loginId, userId, loginTypeNorm);

		List<ModulePermissionDTO> modules = getModuleListByName(info.getRoleId(), "Y".equals(permission));
		System.err.print(modules);
		

		UserAccessLogEntity accessLogEntity = accessLogService.saveLogin(userId, info.getFirstName(), httpRequest);
		List<Integer> categoryIds = new ArrayList<>();
		if (info.getTaskcategoryIds() != null && !info.getTaskcategoryIds().trim().isEmpty()) {
			categoryIds = Arrays.stream(info.getTaskcategoryIds().split(",")).map(String::trim)
					.filter(s -> !s.isEmpty()).map(Integer::parseInt).collect(Collectors.toList());
		}
		LoginResponse loginResponse = new LoginResponse(token, userId, info.getFirstName(), accessLogEntity.getLogId(),
				permission, info.getDesignationName(), modules, info.getEmail(), info.getRoleId(),info.getDesignationId(),info.getServiceId(),info.getDepartmentName());
		loginResponse.setSubordinates(getSubordinateIds(userId, info.getDesignationId()));
		
		
//		System.err.print("loginResponse => "+"  " +loginResponse);
		attemptService.succeeded(loginId);
		return ResponseEntity.ok(new ResponseApi<>(true, "Login successful", loginResponse));
	}
	
	public SubordinateIds getSubordinates(int userId) {
	    UserLoginEntity user = userLoginRepository.findById(userId)
	            .orElseThrow(() -> new IllegalArgumentException("User not found"));

	    return getSubordinateIds(userId, user.getDesignationId());
	}
	
	private static final Set<Integer> ADMIN_LEVEL_DESIGNATIONS = Set.of(1, 2);
	private static final Set<Integer> DIRECTOR_DESIGNATIONS = Set.of(3);
	private static final Set<Integer> TL_DESIGNATIONS = Set.of(4, 6, 8, 10);

	
	private static final int SUPER_ADMIN_USER_ID = 1;
	private static final int DIRECTOR_DESIGNATION_ID = 3; // 1 = System Admin, 2 = CGM, 3 = Director
	private SubordinateIds getSubordinateIds(int userId, Integer designationId) {
		SubordinateIds s = new SubordinateIds();
		if (designationId == null) {
			return s;
		}

		if (ADMIN_LEVEL_DESIGNATIONS.contains(designationId)) {
			 // CGM / Admin: directors -> team leaders -> employees
	        s.setLoginType(1);

	        // direct reports plus every director (System Admin and CGM both see all directors)
//	        Set<Integer> directors = new LinkedHashSet<>(userLoginRepository.findUserIdsByReportingId(userId));
//	        directors.addAll(userLoginRepository.findUserIdsByDesignationId(DIRECTOR_DESIGNATION_ID));
//	        directors.remove(userId); // never list the logged-in user as their own director

	     // only users with the Director designation (no direct reports of other designations)
	        Set<Integer> directors = new LinkedHashSet<>(
	                userLoginRepository.findUserIdsByDesignationId(DIRECTOR_DESIGNATION_ID));
	        directors.remove(userId);
	        
	        s.setDids(new ArrayList<>(directors));
	        s.setTlids(childrenOf(s.getDids()));
	        s.setEids(childrenOf(s.getTlids()));

			// CGM / Admin: directors -> team leaders -> employees
//			s.setLoginType(1);
//			s.setDids(userLoginRepository.findUserIdsByReportingId(userId));
//			s.setTlids(childrenOf(s.getDids()));
//			s.setEids(childrenOf(s.getTlids()));
		} else if (DIRECTOR_DESIGNATIONS.contains(designationId)) {
			// Director: team leaders -> employees
			s.setLoginType(2);
			s.setTlids(userLoginRepository.findUserIdsByReportingId(userId));
			s.setEids(childrenOf(s.getTlids()));
		} else if (TL_DESIGNATIONS.contains(designationId)) {
			// TL: employees
	        s.setLoginType(3);
			s.setEids(userLoginRepository.findUserIdsByReportingId(userId));
		} else {

	        // Other designations
	        s.setLoginType(4);
	    }
		return s;
	}

	private List<Integer> childrenOf(Collection<Integer> parentIds) {
		if (parentIds == null || parentIds.isEmpty()) {
			return new ArrayList<>(); // an empty IN () list would fail
		}
		return userLoginRepository.findUserIdsByReportingIds(parentIds);
	}

	@Override
	public ResponseEntity<ResponseApi<String>> forgotpasswordMail(String emailId, Boolean isManager, String loginType)
			throws Exception {
		Optional<UserLoginEntity> userOpt;
		if (loginType.equals("manager")) {
			userOpt = userLoginRepository.findByEmailExcludeStatuses1(emailId);
			System.err.println(userOpt + " userOpt 1");
		} else {
			userOpt = userLoginRepository.findByEmailExcludeStatuses(emailId);
			System.err.println(userOpt + " userOpt 2");
		}
		System.err.println(userOpt + " userOpt 3 ");
		if (!userOpt.isPresent()) {
			throw ApiException.notFound("Email not found");
		}
		UserLoginEntity user = userOpt.get();
		Integer userId = user.getUserId();
		String ip = commonFunction.resolveClientIp(httpRequest);
		int ccv = sendUserCreationEmail(user, "", userId, ip, loginType);
		if (ccv == 1) {
			return ResponseEntity.ok(new ResponseApi<>(true, "Password reset link sent successfully.", null));
		} else {
			throw ApiException.internal("Failed to send password reset link.", null);
		}
	}

	@Override
	public ResponseEntity<ResponseApi<String>> forgotpassword(String emailId, String userId, String password,
			String isManager) throws Exception {
		String decodedEmail = commonFunction.decipher(emailId).trim();
		String decodedUserId = commonFunction.decipher(userId).trim();
		String encodedPassword = commonFunction.cipher(password);
		String isManger = null;
		if (isManager != null && !isManager.trim().isEmpty()) {
			isManger = commonFunction.decipher(isManager);
		}
		int result = 0;
		try {
			int parsedUserId = Integer.parseInt(decodedUserId);
			result = checkURLValidity(decodedEmail, parsedUserId);
		} catch (NumberFormatException e) {
			throw ApiException.badRequest("Invalid User ID in URL");
		}
		if (result > 0) {
			Optional<Integer> findUserIdByEmailAndStatus = userLoginRepository.findUserIdByEmailAndStatus(decodedEmail,
					1);
			Integer uId = findUserIdByEmailAndStatus.get();
			if (uId > 0) {
				int count = userLoginRepository.updateForgotPassword(Integer.parseInt(decodedUserId), encodedPassword,
						null);
				if (count == 1) {
					return ResponseEntity
							.ok(new ResponseApi<>(true, "Password has been created successfully.", isManger));
				} else {
					throw ApiException.internal("Something went wrong while updating the password.", null);
				}
			} else {
				throw new ResourceNotFoundException("Invalid user details.");
			}
		} else {
			String message = "URL is no longer valid or has expired. "
					+ "Please go to the Login Page, enter your email ID, and use the Forgot Password link again.";
			throw ApiException.badRequest(message);
		}

	}

	@Override
	public List<ModulePermissionDTO> getModuleListByName(int userId, boolean isFullList) {
		List<Map<String, Object>> rows = userLoginRepository.getModuleListByName(userId);
		List<ModulePermissionDTO> list = new ArrayList<>();

		for (Map<String, Object> row : rows) {
			ModulePermissionDTO.ModulePermissionDTOBuilder builder = ModulePermissionDTO.builder().userId(userId)
					.moduleId(helper.getInt(row.get("i_moduleid"))).name(helper.getString(row.get("s_name")))
					.type(helper.getInt(row.get("i_type"))).sequence(helper.getInt(row.get("i_sequence")));

			if (isFullList) {
				ModulePermissionDTO dto = builder.addPer("Y").editPer("Y").deletePer("Y").approvePer("Y")
						.adminApprovePer("Y").viewPer("Y").exportExcel("Y").build();
				list.add(dto); // always include in full list
			} else {
				ModulePermissionDTO dto = builder.addPer(helper.getString(row.get("s_add")))
						.editPer(helper.getString(row.get("s_edit"))).deletePer(helper.getString(row.get("s_delete")))
						.approvePer(helper.getString(row.get("s_approve")))
						.adminApprovePer(helper.getString(row.get("s_adminapprove")))
						.viewPer(helper.getString(row.get("s_view")))
						.exportExcel(helper.getString(row.get("s_exportexcel"))).build();
				if (helper.anyPermissionGranted(dto)) {
					list.add(dto);
				}
			}
		}
		return list;

	}

	@Override
	public int updateForgotpasswordlink(String username, String password, String linksentdate) throws Exception {
		Timestamp linkDateTs = linksentdate != null && !linksentdate.isEmpty() ? Timestamp.valueOf(linksentdate) : null;
		return userLoginRepository.updateForgotPasswordLink(username, commonFunction.cipher(password), linkDateTs);

	}

	@Override
	public int checkURLValidity(String email, int userId) {
		return userLoginRepository.checkURLValidity(email, userId).orElse(0);

	}

	@Override
	public int getLoginIdMatch(String userName, String password) throws Exception {
		int cc = 0;
		List<Map<String, Object>> result = userLoginRepository.findLoginByEmail(userName);
		if (result.isEmpty()) {
			cc = 4;
		} else {
			for (Map<String, Object> row : result) {
				String e = row.get("s_email") != null ? row.get("s_email").toString() : "";
				String p = row.get("s_password") != null ? row.get("s_password").toString() : "";
				if (!p.isEmpty()) {
					p = commonFunction.decipher(p); // You must implement this method
				}
				if (!e.equals(userName) && !p.equals(password)) {
					cc = 1;
				} else if (!e.equals(userName)) {
					cc = 2;
				} else if (!p.equals(password)) {
					cc = 3;
				}
			}
		}
		return cc;

	}

	public int sendUserCreationEmail(UserLoginEntity userRequest, String password, int uid, String ip, String isManager)
			throws Exception {
		String usernameN = userRequest.getEmail();
		int ccv = 0;
		if (usernameN != null && !usernameN.isEmpty()) {
			String websitePath = paths;
			String link = websitePath + "forgot-password?emailId=" + commonFunction.cipher(usernameN) + "&userId="
					+ commonFunction.cipher(Integer.toString(uid)) + "&isManagerLogin="
					+ commonFunction.cipher(isManager);
			String mailBody = commonFunction.getForgotMessageCreate(userRequest.getFirstName(), link, websitePath);
			String filePath = commonFunction.createFolder(file_maillog);
			String fname = commonFunction.writeHTMLFile(mailBody, file_maillog + "/" + filePath,
					"np-" + System.currentTimeMillis());
			String[] to = { usernameN };
			String cc[] = new String[0];
			String bcc[] = new String[0];
			String subject = "";
			subject = "Society Task App :: Forgot Password";
			SmtpEntity findLatestSmtpDetail = smtpRepo.findLatestSmtpDetails();
			ccv = mailService.postMailAttach(to, cc, bcc, mailBody, subject, "", "", -1, "", findLatestSmtpDetail);
			String iplocal = commonFunction.getLocalIp();
			if (ccv > 0) {
				@SuppressWarnings("static-access")
				String linksentdate = commonFunction.getDateAfter(commonFunction.currDate1(), 4, 24,
						"yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm:ss");
				updateForgotpasswordlink(userRequest.getEmail(), "", linksentdate);
				helper.createMailLog(2, userRequest.getFirstName(), usernameN, "", "", "", subject,
						filePath + "/" + fname, ip, iplocal, 1);
			} else {
				helper.createMailLog(2, userRequest.getFirstName(), usernameN, "", "", "", subject,
						filePath + "/" + fname, ip, iplocal, 2);
			}
		}
		return ccv;
	}

}
