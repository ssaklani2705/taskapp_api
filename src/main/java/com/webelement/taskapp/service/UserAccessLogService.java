package com.webelement.taskapp.service;

import java.time.LocalDateTime;
import java.util.Optional;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.dto.UserAccessLogDTO;
import com.webelement.taskapp.entity.UserAccessLogEntity;
import com.webelement.taskapp.repo.ReimbursementRepository;
import com.webelement.taskapp.repo.SettingRepository;
import com.webelement.taskapp.repo.SmtpRepo;
import com.webelement.taskapp.repo.UserAccessLogRepo;

import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserAccessLogService {

	private final UserAccessLogRepo accessLogRepo;

	private final CommonFunction commonFunction;

	public UserAccessLogEntity saveLogin(Integer userId, String username, HttpServletRequest request) {
		UserAccessLogEntity log = new UserAccessLogEntity();
		log.setUserId(userId);
		log.setIpAddress(commonFunction.resolveClientIp(request));
		log.setLoginTime(LocalDateTime.now());
		log.setStatus(0); // active session
		log.setIbankUserId(-1);
		log.setUserName(username);

		return accessLogRepo.save(log);
	}

	public void updateLogout(int sessionId, int userId) {
	    Optional<UserAccessLogEntity> optionalLog = accessLogRepo.findByLogId(sessionId);

	    if (optionalLog.isPresent()) {
	        UserAccessLogEntity log = optionalLog.get();

	        // Ignore sessions that belong to another user
	        if (log.getUserId() == null || log.getUserId() != userId) {
	            return;
	        }

	        log.setLogoutTime(LocalDateTime.now());
	        log.setStatus(1); // mark session as logged out
	        accessLogRepo.save(log);
	    }
	}

	public Page<UserAccessLogDTO> getUserAccessDetails(int page, int size, String search) {
		Pageable pageable = PageRequest.of(page, size);
		return accessLogRepo.findUserAccessDetails(pageable, search);
	}

}
