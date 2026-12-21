package com.webelement.taskapp.service.impl;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.controller.TaskMailService;
import com.webelement.taskapp.dto.TaskMailDTO;
import com.webelement.taskapp.entity.ClientEntity;
import com.webelement.taskapp.entity.SmtpEntity;
import com.webelement.taskapp.entity.TaskEntity;
import com.webelement.taskapp.entity.UserLoginEntity;
import com.webelement.taskapp.repo.ClientRepository;
import com.webelement.taskapp.repo.SmtpRepo;
import com.webelement.taskapp.repo.UserLoginRepository;
import com.webelement.taskapp.service.MailService;
import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class TaskMailServiceImpl implements TaskMailService {

	private final UserLoginRepository userLoginRepository;
	private final ClientRepository clientRepository;
	private final MailService mailService;
	private final CommonFunction commonFunction;
	private final SmtpRepo smtpRepo;
	static final Logger logger = LoggerFactory.getLogger(TaskMailServiceImpl.class);
	private final HttpServletRequest request;

	@Value("${file_maillog:}")
	private String file_maillog;
	

@Override
public void sendTaskStatusMail(TaskEntity task, String oldStatus, String newStatus) throws Exception {

    String filePath = commonFunction.createFolder(file_maillog);

    ClientEntity client = task.getClientId() != null
            ? clientRepository.findById(task.getClientId()).orElse(null)
            : null;

    Set<Integer> userIds = new HashSet<>();

    Optional.ofNullable(task.getAssignedTo()).ifPresent(userIds::add);
    Optional.ofNullable(task.getAddedBy()).ifPresent(userIds::add);

    if (client != null) {
        Optional.ofNullable(client.getManagerId()).ifPresent(userIds::add);
    }

    Map<Integer, UserLoginEntity> userMap = userLoginRepository.findAllById(userIds)
            .stream()
            .collect(Collectors.toMap(
                    UserLoginEntity::getUserId,
                    Function.identity()
            ));

    UserLoginEntity assignedUser = userMap.get(task.getAssignedTo());
    UserLoginEntity addedByUser = userMap.get(task.getAddedBy());
    UserLoginEntity societyManager = client != null
            ? userMap.get(client.getManagerId()) : null;

    // Fetch reporting persons of both users
    UserLoginEntity assignedReportingUser = null;
    UserLoginEntity assignorReportingUser = null;

    if (assignedUser != null && assignedUser.getReportingPersonId() != null) {
        assignedReportingUser = userLoginRepository
                .findById(assignedUser.getReportingPersonId())
                .orElse(null);
    }

    if (addedByUser != null && addedByUser.getReportingPersonId() != null) {
        assignorReportingUser = userLoginRepository
                .findById(addedByUser.getReportingPersonId())
                .orElse(null);
    }

    Set<String> toSet = new LinkedHashSet<>();
    Set<String> ccSet = new LinkedHashSet<>();

    boolean isClose = "Assignor Closure".equalsIgnoreCase(newStatus)
            || "Re-Open".equalsIgnoreCase(newStatus);

    String assignedBy = "";
    String submittedOn = "";
    String reopenedOn = "";
    String reopenedBy = "";
    String recipientName = "";
    String reClosedBy = "";
    String closedBy = "";

    if (isClose) {

        commonFunction.addEmail(toSet, assignedUser);
        commonFunction.addEmail(ccSet, addedByUser);
        commonFunction.addEmail(ccSet, societyManager);

        // Reporting person of assigned user
        commonFunction.addEmail(ccSet, assignedReportingUser);
        
        // ADD: Client contacts configured for this task category
        addClientContactEmailsByCategory(task, client, ccSet);

        recipientName = commonFunction.getFirstName(assignedUser);
        assignedBy = commonFunction.getFirstName(addedByUser);
        submittedOn = commonFunction.formatNow();

        if ("Re-Open".equalsIgnoreCase(newStatus)) {
            reopenedBy = commonFunction.getFirstName(addedByUser);
            reopenedOn = commonFunction.formatNow();
        }

    } else {

        commonFunction.addEmail(toSet, addedByUser);
        commonFunction.addEmail(ccSet, assignedUser);
        commonFunction.addEmail(ccSet, societyManager);

        // Reporting person of assignor
        commonFunction.addEmail(ccSet, assignorReportingUser);
        
     // ADD: Client contacts configured for this task category
        addClientContactEmailsByCategory(task, client, ccSet);

        assignedBy = recipientName = commonFunction.getFirstName(addedByUser);
        reClosedBy = closedBy = commonFunction.getFirstName(assignedUser);
        submittedOn = commonFunction.formatNow();
    }

    ccSet.removeAll(toSet);

    if (toSet.isEmpty()) {
        logger.warn("No recipient found for task {}", task.getTaskId());
        return;
    }

    String clientName = (client != null && client.getName() != null)
            ? client.getName() : "-";

    TaskMailDTO taskMailDTO = TaskMailDTO.builder()
            .name(recipientName)
            .taskName(task.getTitle())
            .clientName(clientName)
            .assignedBy(assignedBy)
            .previousStatus(oldStatus)
            .currentStatus(newStatus)
            .reopenedOn(reopenedOn)
            .reopendBy(reopenedBy)
            .submittedOn(submittedOn)
            .priority(commonFunction.getPriorityName(task.getPriority()))
            .reClosedBy(reClosedBy)
            .dueDate(task.getEndDate())
            .closedBy(closedBy)
            .remark(task.getCloseRemarks())
            .url("")
            .build();

    String mailBody = commonFunction.getTaskStatusMailTemplate(taskMailDTO);

    String[] to = toSet.toArray(new String[0]);
    String[] cc = ccSet.toArray(new String[0]);

    SmtpEntity smtp = smtpRepo.findLatestSmtpDetails();

    String emailSubject = "Task Id: " + task.getTaskId()
            + " - Task Status Updated";

    logger.info(
            "Status mail. taskId={}, status={}, assignedReporting={}, assignorReporting={}, to={}, cc={}",
            task.getTaskId(),
            newStatus,
            assignedReportingUser != null ? assignedReportingUser.getEmail() : null,
            assignorReportingUser != null ? assignorReportingUser.getEmail() : null,
            toSet,
            ccSet
    );

    Integer result = mailService.postMailAttach(
            to, cc, new String[0], mailBody,
            emailSubject, "", "", -1, "", smtp
    );

    logger.info("Mail service response = {}", result);

    String ip = commonFunction.resolveClientIp(request);

    String fname = commonFunction.writeHTMLFile(
            mailBody,
            file_maillog + "/" + filePath,
            "np-" + System.currentTimeMillis()
    );

    commonFunction.createMailLog(
            1,
            recipientName,
            String.join(",", toSet),
            String.join(",", ccSet),
            "",
            "",
            emailSubject,
            filePath + "/" + fname,
            ip,
            commonFunction.getLocalIp(),
            1
    );
}


//	@Override
//	public void sendTaskStatusMail(TaskEntity task, String oldStatus, String newStatus) throws Exception {
//		String filePath = commonFunction.createFolder(file_maillog);
////		ClientEntity client = clientRepository.findById(task.getClientId()).orElse(null);
//		ClientEntity client = task.getClientId() != null
//				? clientRepository.findById(task.getClientId()).orElse(null)
//				: null;
//		Set<Integer> userIds = new HashSet<>();
//		Optional.ofNullable(task.getAssignedTo()).ifPresent(userIds::add);
//		Optional.ofNullable(task.getAddedBy()).ifPresent(userIds::add);
//		if (client != null) {
//			Optional.ofNullable(client.getManagerId()).ifPresent(userIds::add);
//		}
//		Map<Integer, UserLoginEntity> userMap = userLoginRepository.findAllById(userIds).stream()
//				.collect(Collectors.toMap(UserLoginEntity::getUserId, Function.identity()));
//		UserLoginEntity assignedUser = userMap.get(task.getAssignedTo());
//		UserLoginEntity addedByUser = userMap.get(task.getAddedBy());
//		UserLoginEntity societyManager = client != null ? userMap.get(client.getManagerId()) : null;
//		Set<String> toSet = new LinkedHashSet<>();
//		Set<String> ccSet = new LinkedHashSet<>();
//		boolean isClose = "Assignor Closure".equalsIgnoreCase(newStatus) || "Re-Open".equalsIgnoreCase(newStatus);
//		String assignedBy = "";
//		String submittedOn = "";
//		String reopenedOn = "";
//		String reopenedBy = "";
//		String recipientName = "";
//		String reClosedBy = "";
//		String closedBy = "";
//		if (isClose) {
//			commonFunction.addEmail(toSet, assignedUser);
//			commonFunction.addEmail(ccSet, addedByUser);
//			commonFunction.addEmail(ccSet, societyManager);
//			recipientName = commonFunction.getFirstName(assignedUser);
//			assignedBy = commonFunction.getFirstName(addedByUser);
//			submittedOn = commonFunction.formatNow();
//			if ("Re-Open".equalsIgnoreCase(newStatus)) {
//				reopenedBy = commonFunction.getFirstName(addedByUser);
//				reopenedOn = commonFunction.formatNow();
//			}
//		} else {
//			commonFunction.addEmail(toSet, addedByUser); // addBy user
//			commonFunction.addEmail(ccSet, assignedUser); // assignee user
//			commonFunction.addEmail(ccSet, societyManager);
//			assignedBy = recipientName = commonFunction.getFirstName(addedByUser);
//			reClosedBy = closedBy = commonFunction.getFirstName(assignedUser);
//			submittedOn = commonFunction.formatNow();
//		}
//		ccSet.removeAll(toSet);
//		if (toSet.isEmpty()) {
//			logger.warn("No recipient found for task {}", task.getTaskId());
//			return;
//		}
//		String clientName = (client != null && client.getName() != null) ? client.getName() : "-";
//
//		TaskMailDTO taskMailDTO = TaskMailDTO.builder().name(recipientName).taskName(task.getTitle())
//				.clientName(clientName).assignedBy(assignedBy).previousStatus(oldStatus).currentStatus(newStatus)
//				.reopenedOn(reopenedOn).reopendBy(reopenedBy).submittedOn(submittedOn)
//				.priority(commonFunction.getPriorityName(task.getPriority())).reClosedBy(reClosedBy)
//				.dueDate(task.getEndDate()).closedBy(closedBy).remark(task.getCloseRemarks()).url("").build();
//		String mailBody = commonFunction.getTaskStatusMailTemplate(taskMailDTO);
//		String[] to = toSet.toArray(new String[0]);
//		String[] cc = ccSet.toArray(new String[0]);
//		SmtpEntity smtp = smtpRepo.findLatestSmtpDetails();
//		String emailSubject = "Task Id: " + task.getTaskId() + " - " + "Task Status Updated";
//		Integer result = mailService.postMailAttach(to, cc, new String[0], mailBody, emailSubject,
//				"", "", -1, "", smtp);
//		logger.info("Mail service response = {}", result);
//		String ip = commonFunction.resolveClientIp(request);
//		String fname = commonFunction.writeHTMLFile(mailBody, file_maillog + "/" + filePath,
//				"np-" + System.currentTimeMillis());
//		commonFunction.createMailLog(1, recipientName, String.join(",", toSet), String.join(",", ccSet), "", "",
//				emailSubject, filePath + "/" + fname, ip, commonFunction.getLocalIp(), 1);
//	}
	

@Override
public void sendTaskReassignMail(TaskEntity task, Integer oldAssigneeId) throws Exception {

    String filePath = commonFunction.createFolder(file_maillog);

    ClientEntity client = task.getClientId() != null
            ? clientRepository.findById(task.getClientId()).orElse(null)
            : null;

    Set<Integer> userIds = new HashSet<>();

    Optional.ofNullable(task.getAssignedTo()).ifPresent(userIds::add);
    Optional.ofNullable(task.getAddedBy()).ifPresent(userIds::add);
    Optional.ofNullable(task.getBuddyId()).ifPresent(userIds::add);
    Optional.ofNullable(oldAssigneeId).ifPresent(userIds::add);

    if (client != null) {
        Optional.ofNullable(client.getManagerId()).ifPresent(userIds::add);
    }

    Map<Integer, UserLoginEntity> userMap = userLoginRepository.findAllById(userIds)
            .stream()
            .collect(Collectors.toMap(
                    UserLoginEntity::getUserId,
                    Function.identity()
            ));

    UserLoginEntity newAssignee = userMap.get(task.getAssignedTo());
    UserLoginEntity assignor = userMap.get(task.getAddedBy());
    UserLoginEntity buddyUser = task.getBuddyId() != null
            ? userMap.get(task.getBuddyId()) : null;
    UserLoginEntity oldAssignee = userMap.get(oldAssigneeId);
    UserLoginEntity societyManager = client != null
            ? userMap.get(client.getManagerId()) : null;

    // ADD: Fetch new assignee's reporting person
    UserLoginEntity reportingUser = null;

    if (newAssignee != null && newAssignee.getReportingPersonId() != null) {

        Integer reportingPersonId = newAssignee.getReportingPersonId();

        reportingUser = userMap.get(reportingPersonId);

        if (reportingUser == null) {
            reportingUser = userLoginRepository.findById(reportingPersonId)
                    .orElse(null);
        }
    }

    Set<String> toSet = new LinkedHashSet<>();
    Set<String> ccSet = new LinkedHashSet<>();

    commonFunction.addEmail(toSet, newAssignee);
    commonFunction.addEmail(ccSet, assignor);
    commonFunction.addEmail(ccSet, buddyUser);
    commonFunction.addEmail(ccSet, societyManager);
    commonFunction.addEmail(ccSet, oldAssignee);

    // ADD: Reporting person in CC
    commonFunction.addEmail(ccSet, reportingUser);
    
 // ADD: Client contacts configured for this task category
    addClientContactEmailsByCategory(task, client, ccSet);

    ccSet.removeAll(toSet);

    if (toSet.isEmpty()) {
        logger.warn("No recipient found for task {}", task.getTaskId());
        return;
    }

    String recipientName = commonFunction.getFirstName(newAssignee);

    String mailBody = commonFunction.getTaskReAssignedMailTemplate(
            recipientName,
            task.getTitle(),
            commonFunction.getFirstName(assignor),
            client != null ? client.getName() : "",
            commonFunction.getPriorityName(task.getPriority()),
            commonFunction.formatDate(task.getDate()),
            commonFunction.formatDate(task.getEndDate()),
            task.getCloseRemarks()
    );

    String[] to = toSet.toArray(new String[0]);
    String[] cc = ccSet.toArray(new String[0]);

    SmtpEntity smtp = smtpRepo.findLatestSmtpDetails();

    String emailSubject = "Task Id: " + task.getTaskId() + " - Task Reassigned";

    logger.info(
            "Reassign mail. taskId={}, newAssignee={}, reportingUser={}, to={}, cc={}",
            task.getTaskId(),
            newAssignee != null ? newAssignee.getEmail() : null,
            reportingUser != null ? reportingUser.getEmail() : null,
            toSet,
            ccSet
    );

    Integer result = mailService.postMailAttach(
            to, cc, new String[0], mailBody,
            emailSubject, "", "", -1, "", smtp
    );

    logger.info("Reassign mail response = {}", result);

    String ip = commonFunction.resolveClientIp(request);

    String fname = commonFunction.writeHTMLFile(
            mailBody,
            file_maillog + "/" + filePath,
            "np-" + System.currentTimeMillis()
    );

    commonFunction.createMailLog(
            1,
            recipientName,
            String.join(",", toSet),
            String.join(",", ccSet),
            "",
            "",
            emailSubject,
            filePath + "/" + fname,
            ip,
            commonFunction.getLocalIp(),
            1
    );
}


//	@Override
//	public void sendTaskReassignMail(TaskEntity task, Integer oldAssigneeId) throws Exception {
//		String filePath = commonFunction.createFolder(file_maillog);
////		ClientEntity client = clientRepository.findById(task.getClientId()).orElse(null);
//		ClientEntity client = task.getClientId() != null
//		        ? clientRepository.findById(task.getClientId()).orElse(null)
//		        : null;
//		Set<Integer> userIds = new HashSet<>();
//		Optional.ofNullable(task.getAssignedTo()).ifPresent(userIds::add);
//		Optional.ofNullable(task.getAddedBy()).ifPresent(userIds::add);
//		Optional.ofNullable(task.getBuddyId()).ifPresent(userIds::add);      // ADD
//		Optional.ofNullable(oldAssigneeId).ifPresent(userIds::add);
//		if (client != null) {
//			Optional.ofNullable(client.getManagerId()).ifPresent(userIds::add);
//		}
//		Map<Integer, UserLoginEntity> userMap = userLoginRepository.findAllById(userIds).stream()
//				.collect(Collectors.toMap(UserLoginEntity::getUserId, Function.identity()));
//		UserLoginEntity newAssignee = userMap.get(task.getAssignedTo());
//		UserLoginEntity assignor = userMap.get(task.getAddedBy());
//		UserLoginEntity buddyUser = task.getBuddyId() != null ? userMap.get(task.getBuddyId()) : null;   // ADD
//		UserLoginEntity oldAssignee = userMap.get(oldAssigneeId);
//		UserLoginEntity societyManager = client != null ? userMap.get(client.getManagerId()) : null;
//		Set<String> toSet = new LinkedHashSet<>();
//		Set<String> ccSet = new LinkedHashSet<>();
//		commonFunction.addEmail(toSet, newAssignee);
//		commonFunction.addEmail(ccSet, assignor);
//		if (buddyUser != null) {                                  // ADD
//		    commonFunction.addEmail(ccSet, buddyUser);
//		}
//		commonFunction.addEmail(ccSet, societyManager);
//		commonFunction.addEmail(ccSet, oldAssignee);
//		ccSet.removeAll(toSet);
//		if (toSet.isEmpty()) {
//			logger.warn("No recipient found for task {}", task.getTaskId());
//			return;
//		}
//		String recipientName = commonFunction.getFirstName(newAssignee);
//		String mailBody = commonFunction.getTaskReAssignedMailTemplate(recipientName, task.getTitle(),
//				commonFunction.getFirstName(assignor), client != null ? client.getName() : "",
//				commonFunction.getPriorityName(task.getPriority()), commonFunction.formatDate(task.getDate()),
//				commonFunction.formatDate(task.getEndDate()), task.getCloseRemarks());
//		String[] to = toSet.toArray(new String[0]);
//		String[] cc = ccSet.toArray(new String[0]);
//		SmtpEntity smtp = smtpRepo.findLatestSmtpDetails();
//		String emailSubject = "Task Id: " + task.getTaskId() + " - " + "Task Reassigned";
//		Integer result = mailService.postMailAttach(to, cc, new String[0], mailBody,emailSubject, "",
//				"", -1, "", smtp);
//		logger.info("Reassign mail response = {}", result);
//		String ip = commonFunction.resolveClientIp(request);
//		String fname = commonFunction.writeHTMLFile(mailBody, file_maillog + "/" + filePath,
//				"np-" + System.currentTimeMillis());
//		commonFunction.createMailLog(1, recipientName, String.join(",", toSet), String.join(",", ccSet), "", "",
//				emailSubject, filePath + "/" + fname, ip, commonFunction.getLocalIp(), 1);
//	}


@Override
public void sendTaskBuddyAssignedMail(TaskEntity task, String remarks) {

    String filePath = commonFunction.createFolder(file_maillog);

    ClientEntity client = task.getClientId() != null
            ? clientRepository.findById(task.getClientId()).orElse(null)
            : null;

    Set<Integer> userIds = new HashSet<>();

    Optional.ofNullable(task.getAssignedTo()).ifPresent(userIds::add);
    Optional.ofNullable(task.getAddedBy()).ifPresent(userIds::add);
    Optional.ofNullable(task.getBuddyId()).ifPresent(userIds::add);

    if (client != null) {
        Optional.ofNullable(client.getManagerId()).ifPresent(userIds::add);
    }

    Map<Integer, UserLoginEntity> userMap = userLoginRepository.findAllById(userIds)
            .stream()
            .collect(Collectors.toMap(
                    UserLoginEntity::getUserId,
                    Function.identity()
            ));

    UserLoginEntity assignee = userMap.get(task.getAssignedTo());
    UserLoginEntity assignor = userMap.get(task.getAddedBy());
    UserLoginEntity buddyUser = task.getBuddyId() != null
            ? userMap.get(task.getBuddyId()) : null;
    UserLoginEntity societyManager = client != null
            ? userMap.get(client.getManagerId()) : null;

    // ADD: Fetch assignee's reporting person
    UserLoginEntity reportingUser = null;

    if (assignee != null && assignee.getReportingPersonId() != null) {

        Integer reportingPersonId = assignee.getReportingPersonId();

        reportingUser = userMap.get(reportingPersonId);

        if (reportingUser == null) {
            reportingUser = userLoginRepository.findById(reportingPersonId)
                    .orElse(null);
        }
    }

    Set<String> toSet = new LinkedHashSet<>();
    Set<String> ccSet = new LinkedHashSet<>();

    commonFunction.addEmail(toSet, assignee);
    commonFunction.addEmail(ccSet, assignor);
    commonFunction.addEmail(ccSet, buddyUser);
    commonFunction.addEmail(ccSet, societyManager);

    // ADD: Reporting person in CC
    commonFunction.addEmail(ccSet, reportingUser);
    
    // ADD: Client contacts configured for this task category
    addClientContactEmailsByCategory(task, client, ccSet);

    ccSet.removeAll(toSet);

    if (toSet.isEmpty()) {
        logger.warn("No recipient found for task {}", task.getTaskId());
        return;
    }

    String recipientName = commonFunction.getFirstName(assignee);

    String mailBody = commonFunction.getTaskBuddyAssignedMailTemplate(
            recipientName,
            task.getTitle(),
            commonFunction.getFirstName(assignor),
            commonFunction.getFirstName(buddyUser),
            client != null ? client.getName() : "",
            commonFunction.getPriorityName(task.getPriority()),
            commonFunction.formatDate(task.getDate()),
            commonFunction.formatDate(task.getEndDate()),
            remarks
    );

    String[] to = toSet.toArray(new String[0]);
    String[] cc = ccSet.toArray(new String[0]);

    SmtpEntity smtp = smtpRepo.findLatestSmtpDetails();

    String emailSubject = "Task Id: " + task.getTaskId()
            + " - Buddy has been assigned";

    logger.info(
            "Buddy mail. taskId={}, buddyId={}, reportingUser={}, to={}, cc={}",
            task.getTaskId(),
            task.getBuddyId(),
            reportingUser != null ? reportingUser.getEmail() : null,
            toSet,
            ccSet
    );

    Integer result = mailService.postMailAttach(
            to, cc, new String[0], mailBody,
            emailSubject, "", "", -1, "", smtp
    );

    logger.info("Buddy mail response = {}", result);

    String ip = commonFunction.resolveClientIp(request);

    String fname = commonFunction.writeHTMLFile(
            mailBody,
            file_maillog + "/" + filePath,
            "np-" + System.currentTimeMillis()
    );

    commonFunction.createMailLog(
            1,
            recipientName,
            String.join(",", toSet),
            String.join(",", ccSet),
            "",
            "",
            emailSubject,
            filePath + "/" + fname,
            ip,
            commonFunction.getLocalIp(),
            1
    );
}

	
//	@Override
//	public void sendTaskBuddyAssignedMail(TaskEntity task, String remarks) {
//	    String filePath = commonFunction.createFolder(file_maillog);
//	    ClientEntity client = task.getClientId() != null
//	            ? clientRepository.findById(task.getClientId()).orElse(null)
//	            : null;
//
//	    Set<Integer> userIds = new HashSet<>();
//	    Optional.ofNullable(task.getAssignedTo()).ifPresent(userIds::add);
//	    Optional.ofNullable(task.getAddedBy()).ifPresent(userIds::add);
//	    Optional.ofNullable(task.getBuddyId()).ifPresent(userIds::add);
//	    if (client != null) {
//	        Optional.ofNullable(client.getManagerId()).ifPresent(userIds::add);
//	    }
//
//	    Map<Integer, UserLoginEntity> userMap = userLoginRepository.findAllById(userIds).stream()
//	            .collect(Collectors.toMap(UserLoginEntity::getUserId, Function.identity()));
//
//	    UserLoginEntity assignee = userMap.get(task.getAssignedTo());
//	    UserLoginEntity assignor = userMap.get(task.getAddedBy());
//	    UserLoginEntity buddyUser = task.getBuddyId() != null ? userMap.get(task.getBuddyId()) : null;
//	    UserLoginEntity societyManager = client != null ? userMap.get(client.getManagerId()) : null;
//
//	    // Same To / CC as reassign (there is no old assignee in this flow)
//	    Set<String> toSet = new LinkedHashSet<>();
//	    Set<String> ccSet = new LinkedHashSet<>();
//	    commonFunction.addEmail(toSet, assignee);
//	    commonFunction.addEmail(ccSet, assignor);
//	    if (buddyUser != null) {
//	        commonFunction.addEmail(ccSet, buddyUser);
//	    }
//	    commonFunction.addEmail(ccSet, societyManager);
//	    ccSet.removeAll(toSet);
//
//	    if (toSet.isEmpty()) {
//	        logger.warn("No recipient found for task {}", task.getTaskId());
//	        return;
//	    }
//
//	    String recipientName = commonFunction.getFirstName(assignee);
//	    String mailBody = commonFunction.getTaskBuddyAssignedMailTemplate(recipientName, task.getTitle(),
//	            commonFunction.getFirstName(assignor), commonFunction.getFirstName(buddyUser),
//	            client != null ? client.getName() : "", commonFunction.getPriorityName(task.getPriority()),
//	            commonFunction.formatDate(task.getDate()), commonFunction.formatDate(task.getEndDate()), remarks);
//
//	    String[] to = toSet.toArray(new String[0]);
//	    String[] cc = ccSet.toArray(new String[0]);
//	    SmtpEntity smtp = smtpRepo.findLatestSmtpDetails();
//
////	    Integer result = mailService.postMailAttach(to, cc, new String[0], mailBody,
////	            "Buddy has been assigned", "", "", -1, "", smtp);
//	    String emailSubject = "Task Id: " + task.getTaskId() + " - " + "Buddy has been assigned";
//	    Integer result = mailService.postMailAttach(to, cc, new String[0], mailBody,emailSubject,"", "", -1, "", smtp);
//	    logger.info("Buddy mail response = {}", result);
//
//	    String ip = commonFunction.resolveClientIp(request);
//	    String fname = commonFunction.writeHTMLFile(mailBody, file_maillog + "/" + filePath,
//	            "np-" + System.currentTimeMillis());
//	    commonFunction.createMailLog(1, recipientName, String.join(",", toSet), String.join(",", ccSet), "", "",
//	    		emailSubject, filePath + "/" + fname, ip, commonFunction.getLocalIp(), 1);
//	}
	

@Override
public void sendTaskAssignedMail(TaskEntity task) throws Exception {

    String filePath = commonFunction.createFolder(file_maillog);

    ClientEntity client = task.getClientId() != null
            ? clientRepository.findById(task.getClientId()).orElse(null)
            : null;

    Set<Integer> userIds = new HashSet<>();

    Optional.ofNullable(task.getAssignedTo()).ifPresent(userIds::add);
    Optional.ofNullable(task.getAddedBy()).ifPresent(userIds::add);
    Optional.ofNullable(task.getBuddyId()).ifPresent(userIds::add);

    if (client != null) {
        Optional.ofNullable(client.getManagerId()).ifPresent(userIds::add);
    }

    // Fetch initial users
    Map<Integer, UserLoginEntity> userMap = userLoginRepository.findAllById(userIds)
            .stream()
            .collect(Collectors.toMap(
                    UserLoginEntity::getUserId,
                    Function.identity()
            ));

    UserLoginEntity assignedUser = userMap.get(task.getAssignedTo());
    UserLoginEntity addedByUser = userMap.get(task.getAddedBy());
    UserLoginEntity buddyUser = task.getBuddyId() != null
            ? userMap.get(task.getBuddyId()) : null;
    UserLoginEntity societyManager = client != null
            ? userMap.get(client.getManagerId()) : null;

    // ADD: Fetch assigned user's reporting person
    UserLoginEntity reportingUser = null;

    if (assignedUser != null && assignedUser.getReportingPersonId() != null) {

        Integer reportingPersonId = assignedUser.getReportingPersonId();

        reportingUser = userMap.get(reportingPersonId);

        if (reportingUser == null) {
            reportingUser = userLoginRepository.findById(reportingPersonId)
                    .orElse(null);
        }
    }

    if (assignedUser == null || assignedUser.getEmail() == null
            || assignedUser.getEmail().trim().isEmpty()) {

        logger.warn("Assigned user email not found for task {}", task.getTaskId());
        return;
    }

    Set<String> toSet = new LinkedHashSet<>();
    Set<String> ccSet = new LinkedHashSet<>();

    commonFunction.addEmail(toSet, assignedUser);
    commonFunction.addEmail(ccSet, addedByUser);
    commonFunction.addEmail(ccSet, buddyUser);
    commonFunction.addEmail(ccSet, societyManager);

    // ADD: Reporting person in CC
    commonFunction.addEmail(ccSet, reportingUser);
    
 // ADD: Client contacts configured for this task category
    addClientContactEmailsByCategory(task, client, ccSet);

    // Remove duplicate email addresses
    ccSet.removeAll(toSet);

    String recipientName = commonFunction.getFirstName(assignedUser);

    String mailBody = commonFunction.getTaskAssignedMailTemplate(
            recipientName,
            task.getTitle(),
            commonFunction.getFirstName(addedByUser),
            client != null ? client.getName() : "",
            commonFunction.getPriorityName(task.getPriority()),
            commonFunction.formatDate(task.getDate()),
            commonFunction.formatDate(task.getEndDate()),
            task.getDescription()
    );

    String[] to = toSet.toArray(new String[0]);
    String[] cc = ccSet.toArray(new String[0]);

    String subject = "New Task Assigned";
    String emailSubject = "Task Id: " + task.getTaskId() + " - " + subject;

    SmtpEntity smtp = smtpRepo.findLatestSmtpDetails();

    logger.info(
            "Assigned mail. taskId={}, buddyId={}, buddyUser={}, reportingUser={}, to={}, cc={}",
            task.getTaskId(),
            task.getBuddyId(),
            buddyUser != null ? buddyUser.getEmail() : null,
            reportingUser != null ? reportingUser.getEmail() : null,
            toSet,
            ccSet
    );

    Integer result = mailService.postMailAttach(
            to, cc, new String[0], mailBody,
            emailSubject, "", "", -1, "", smtp
    );

    logger.info("Task assignment mail response = {}", result);

    String ip = commonFunction.resolveClientIp(request);

    String fname = commonFunction.writeHTMLFile(
            mailBody,
            file_maillog + "/" + filePath,
            "np-" + System.currentTimeMillis()
    );

    commonFunction.createMailLog(
            1,
            recipientName,
            String.join(",", toSet),
            String.join(",", ccSet),
            "",
            "",
            emailSubject,
            filePath + "/" + fname,
            ip,
            commonFunction.getLocalIp(),
            1
    );
}


//	@Override
//	public void sendTaskAssignedMail(TaskEntity task) throws Exception {
//		String filePath = commonFunction.createFolder(file_maillog);
////		ClientEntity client = clientRepository.findById(task.getClientId()).orElse(null);
//		ClientEntity client = task.getClientId() != null
//				? clientRepository.findById(task.getClientId()).orElse(null)
//				: null;
//		Set<Integer> userIds = new HashSet<>();
//		Optional.ofNullable(task.getAssignedTo()).ifPresent(userIds::add);
//		Optional.ofNullable(task.getAddedBy()).ifPresent(userIds::add);
//		Optional.ofNullable(task.getBuddyId()).ifPresent(userIds::add);     // ADD
//		if (client != null) {
//			Optional.ofNullable(client.getManagerId()).ifPresent(userIds::add);
//		}
//		Map<Integer, UserLoginEntity> userMap = userLoginRepository.findAllById(userIds).stream()
//				.collect(Collectors.toMap(UserLoginEntity::getUserId, Function.identity()));
//		UserLoginEntity assignedUser = userMap.get(task.getAssignedTo());
//		UserLoginEntity addedByUser = userMap.get(task.getAddedBy());
//		UserLoginEntity buddyUser = task.getBuddyId() != null ? userMap.get(task.getBuddyId()) : null;   // ADD
//		UserLoginEntity societyManager = client != null ? userMap.get(client.getManagerId()) : null;
//		if (assignedUser == null || assignedUser.getEmail() == null || assignedUser.getEmail().trim().isEmpty()) {
//			logger.warn("Assigned user email not found for task {}", task.getTaskId());
//			return;
//		}
//		Set<String> toSet = new LinkedHashSet<>();
//		Set<String> ccSet = new LinkedHashSet<>();
//		commonFunction.addEmail(toSet, assignedUser);
//		commonFunction.addEmail(ccSet, addedByUser);
////		commonFunction.addEmail(ccSet, buddyUser);          // ADD
//		if (buddyUser != null) {                                  // uncommented, with the null guard
//		    commonFunction.addEmail(ccSet, buddyUser);
//		}
//		commonFunction.addEmail(ccSet, societyManager);
//		ccSet.removeAll(toSet);
//		String recipientName = commonFunction.getFirstName(assignedUser);
//		String mailBody = commonFunction.getTaskAssignedMailTemplate(recipientName, task.getTitle(),
//				commonFunction.getFirstName(addedByUser), client != null ? client.getName() : "",
//				commonFunction.getPriorityName(task.getPriority()), commonFunction.formatDate(task.getDate()),
//				commonFunction.formatDate(task.getEndDate()), task.getDescription());
//		String[] to = toSet.toArray(new String[0]);
//		String[] cc = ccSet.toArray(new String[0]);
////		String subject = "Task App :: New Task Assigned";
//		String subject = "New Task Assigned";
//		String emailSubject = "Task Id: " + task.getTaskId() + " - " + subject;
//		SmtpEntity smtp = smtpRepo.findLatestSmtpDetails();
//		logger.info("Assigned mail. taskId={}, buddyId={}, buddyUser={}, to={}, cc={}",
//		        task.getTaskId(), task.getBuddyId(), buddyUser != null ? buddyUser.getEmail() : null, toSet, ccSet);
//		Integer result = mailService.postMailAttach(to, cc, new String[0], mailBody, emailSubject, "", "", -1, "", smtp);
//		logger.info("Task assignment mail response = {}", result);
//		String ip = commonFunction.resolveClientIp(request);
//		String fname = commonFunction.writeHTMLFile(mailBody, file_maillog + "/" + filePath,
//				"np-" + System.currentTimeMillis());
//		commonFunction.createMailLog(1, recipientName, String.join(",", toSet), String.join(",", ccSet), "", "",
//				emailSubject, filePath + "/" + fname, ip, commonFunction.getLocalIp(), 1);
//	}

private void addClientContactEmailsByCategory(TaskEntity task, ClientEntity client, Set<String> ccSet) {

    if (task == null || client == null || task.getTaskCategoryId() == null) {
        return;
    }

    String configuredCategories = client.getServiceWithTaskCategoryId();
    String emailSentTo = client.getEmailSentTo();

    if (configuredCategories == null || configuredCategories.trim().isEmpty()
            || emailSentTo == null || emailSentTo.trim().isEmpty()) {
        return;
    }

    String selectedCategoryId = String.valueOf(task.getTaskCategoryId());

    boolean categoryMatched = Arrays.stream(configuredCategories.split(","))
            .map(String::trim)
            .anyMatch(selectedCategoryId::equals);

    if (!categoryMatched) {
        return;
    }

    Set<String> selectedContacts = Arrays.stream(emailSentTo.split(","))
            .map(String::trim)
            .collect(Collectors.toSet());

    if (selectedContacts.contains("1")) commonFunction.addEmail(ccSet, client.getContactEmail1());
    if (selectedContacts.contains("2")) commonFunction.addEmail(ccSet, client.getContactEmail2());
    if (selectedContacts.contains("3")) commonFunction.addEmail(ccSet, client.getContactEmail3());
}

}
