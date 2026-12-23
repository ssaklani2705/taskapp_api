package com.webelement.taskapp.service.impl;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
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
import com.webelement.taskapp.entity.ClientEntity;
import com.webelement.taskapp.entity.SmtpEntity;
import com.webelement.taskapp.entity.TaskEntity;
import com.webelement.taskapp.entity.TaskNoteEntity;
import com.webelement.taskapp.entity.UserLoginEntity;
import com.webelement.taskapp.repo.ClientRepository;
import com.webelement.taskapp.repo.SmtpRepo;
import com.webelement.taskapp.repo.TaskRepository;
import com.webelement.taskapp.repo.UserLoginRepository;
import com.webelement.taskapp.service.MailService;
import com.webelement.taskapp.service.TaskNotesMailService;
import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class TaskNoteMailServiceImpl implements TaskNotesMailService {
	private final UserLoginRepository userLoginRepository;
	private final TaskRepository taskRepo;
	private final MailService mailService;
	private final CommonFunction commonFunction;
	private final SmtpRepo smtpRepo;
	private final ClientRepository clientRepository;
	static final Logger logger = LoggerFactory.getLogger(TaskNoteMailServiceImpl.class);

	private final HttpServletRequest httpReq;

	@Value("${file_maillog:}")
	private String file_maillog;
	
	public void sendTaskNotesMail(TaskNoteEntity request) throws Exception {

	    String filePath = commonFunction.createFolder(file_maillog);

	    TaskEntity task = taskRepo.findById(request.getTaskId())
	            .orElseThrow(() -> new RuntimeException("Task not found"));

	    Set<Integer> userIds = new HashSet<>();

	    Optional.ofNullable(task.getAssignedTo()).ifPresent(userIds::add);
	    Optional.ofNullable(task.getAddedBy()).ifPresent(userIds::add);
	    Optional.ofNullable(task.getBuddyId()).ifPresent(userIds::add);
	    Optional.ofNullable(request.getUserId()).ifPresent(userIds::add);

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
	    UserLoginEntity actionUser = userMap.get(request.getUserId());

	    // Fetch reporting persons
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

	    Set<String> toEmails = new LinkedHashSet<>();
	    Set<String> ccEmails = new LinkedHashSet<>();

	    boolean isAdminUser = "Y".equalsIgnoreCase(request.getIsAdmin());
	    boolean noteByAssignee = Objects.equals(request.getUserId(), task.getAssignedTo());

	    UserLoginEntity recipientUser;

	    if (isAdminUser) {

	        commonFunction.addEmail(toEmails, assignedUser);
	        commonFunction.addEmail(toEmails, addedByUser);
	        commonFunction.addEmail(ccEmails, actionUser);

	        // Reporting persons of both TO recipients
	        commonFunction.addEmail(ccEmails, assignedReportingUser);
	        commonFunction.addEmail(ccEmails, assignorReportingUser);

	        recipientUser = assignedUser;

	    } else if (noteByAssignee) {

	        commonFunction.addEmail(toEmails, addedByUser);
	        commonFunction.addEmail(ccEmails, assignedUser);

//	        // Assignor's reporting person
	        commonFunction.addEmail(ccEmails, assignorReportingUser);

	        recipientUser = addedByUser;

	    } else {

	        commonFunction.addEmail(toEmails, assignedUser);
	        commonFunction.addEmail(ccEmails, addedByUser);

	        // Assignee's reporting person
	        commonFunction.addEmail(ccEmails, assignedReportingUser);

	        recipientUser = assignedUser;
	    }

	    // Buddy in CC
	    commonFunction.addEmail(ccEmails, buddyUser);
	    
	    ClientEntity client = task.getClientId() != null
	            ? clientRepository.findById(task.getClientId()).orElse(null)
	            : null;
	    // Client contacts configured for this task category
	    addClientContactEmailsByCategory(task, client, ccEmails);

	    // Assignee or assignor missing (null, 0 or System): reporting person goes in TO
	    if (assignedUser == null || addedByUser == null) {
	        UserLoginEntity reportingUser = assignedReportingUser != null
	                ? assignedReportingUser : assignorReportingUser;

	        // neither has one: use the note writer's reporting person
	        if (reportingUser == null && actionUser != null && actionUser.getReportingPersonId() != null) {
	            reportingUser = userLoginRepository
	                    .findById(actionUser.getReportingPersonId())
	                    .orElse(null);
	        }

	        if (reportingUser != null) {
	            boolean wasEmpty = toEmails.isEmpty();
	            commonFunction.addEmail(toEmails, reportingUser);
	            if (wasEmpty) {
	                recipientUser = reportingUser;
	            }
	        }
	    }

	    // assignedTo is null or 0: still send the mail
	    for (UserLoginEntity user : Arrays.asList(addedByUser, buddyUser, actionUser)) {
	        if (!toEmails.isEmpty()) {
	            break;
	        }
	        commonFunction.addEmail(toEmails, user);
	        recipientUser = user;
	    }

	    // admin note with no assignee: greet the assignor
	    if (recipientUser == null) {
	        recipientUser = addedByUser;
	    }

	    // Remove duplicate email addresses
	    ccEmails.removeAll(toEmails);

	    if (toEmails.isEmpty()) {
	        logger.warn("No recipients found for task {}", task.getTaskId());
	        return;
	    }

	    String recipientName = commonFunction.getFirstName(recipientUser);
	    String actionUserName = commonFunction.getFirstName(actionUser);

	    String mailBody = commonFunction.getTaskNotesMailTemplate(
	            recipientName,
	            task.getTitle(),
	            request.getNote(),
	            actionUserName,
	            ""
	    );

	    String[] to = toEmails.toArray(new String[0]);
	    String[] cc = ccEmails.toArray(new String[0]);

	    String subject = "Task App :: Task Notes";
	    String emailSubject = "Task Id: " + request.getTaskId() + " - " + subject;

	    SmtpEntity smtp = smtpRepo.findLatestSmtpDetails();

	    Integer result = mailService.postMailAttach(
	            to, cc, new String[0], mailBody,
	            emailSubject, "", "", -1, "", smtp
	    );

	    logger.info(
	            "Task Notes Mail. TaskId={}, Result={}, AssignedReporting={}, AssignorReporting={}, To={}, Cc={}",
	            task.getTaskId(),
	            result,
	            assignedReportingUser != null ? assignedReportingUser.getEmail() : null,
	            assignorReportingUser != null ? assignorReportingUser.getEmail() : null,
	            toEmails,
	            ccEmails
	    );

	    String ip = commonFunction.resolveClientIp(httpReq);
	    String iplocal = commonFunction.getLocalIp();

	    String fname = commonFunction.writeHTMLFile(
	            mailBody,
	            file_maillog + "/" + filePath,
	            "np-" + System.currentTimeMillis()
	    );

	    commonFunction.createMailLog(
	            1,
	            recipientName,
	            String.join(",", toEmails),
	            String.join(",", ccEmails),
	            String.join(",", toEmails),
	            "",
	            emailSubject,
	            filePath + "/" + fname,
	            ip,
	            iplocal,
	            1
	    );
	}

//	public void sendTaskNotesMail(TaskNoteEntity request) throws Exception {
//
//	    String filePath = commonFunction.createFolder(file_maillog);
//
//	    TaskEntity task = taskRepo.findById(request.getTaskId())
//	            .orElseThrow(() -> new RuntimeException("Task not found"));
//
//	    Set<Integer> userIds = new HashSet<>();
//
//	    Optional.ofNullable(task.getAssignedTo()).ifPresent(userIds::add);
//	    Optional.ofNullable(task.getAddedBy()).ifPresent(userIds::add);
//	    Optional.ofNullable(task.getBuddyId()).ifPresent(userIds::add);
//	    Optional.ofNullable(request.getUserId()).ifPresent(userIds::add);
//
//	    Map<Integer, UserLoginEntity> userMap = userLoginRepository.findAllById(userIds)
//	            .stream()
//	            .collect(Collectors.toMap(
//	                    UserLoginEntity::getUserId,
//	                    Function.identity()
//	            ));
//
//	    UserLoginEntity assignedUser = userMap.get(task.getAssignedTo());
//	    UserLoginEntity addedByUser = userMap.get(task.getAddedBy());
//	    UserLoginEntity buddyUser = task.getBuddyId() != null
//	            ? userMap.get(task.getBuddyId()) : null;
//	    UserLoginEntity actionUser = userMap.get(request.getUserId());
//
//	    // Fetch reporting persons
//	    UserLoginEntity assignedReportingUser = null;
//	    UserLoginEntity assignorReportingUser = null;
//
//	    if (assignedUser != null && assignedUser.getReportingPersonId() != null) {
//	        assignedReportingUser = userLoginRepository
//	                .findById(assignedUser.getReportingPersonId())
//	                .orElse(null);
//	    }
//
//	    if (addedByUser != null && addedByUser.getReportingPersonId() != null) {
//	        assignorReportingUser = userLoginRepository
//	                .findById(addedByUser.getReportingPersonId())
//	                .orElse(null);
//	    }
//
//	    Set<String> toEmails = new LinkedHashSet<>();
//	    Set<String> ccEmails = new LinkedHashSet<>();
//
//	    boolean isAdminUser = "Y".equalsIgnoreCase(request.getIsAdmin());
//	    boolean noteByAssignee = Objects.equals(request.getUserId(), task.getAssignedTo());
//
//	    UserLoginEntity recipientUser;
//
//	    if (isAdminUser) {
//
//	        commonFunction.addEmail(toEmails, assignedUser);
//	        commonFunction.addEmail(toEmails, addedByUser);
//	        commonFunction.addEmail(ccEmails, actionUser);
//
//	        // Reporting persons of both TO recipients
//	        commonFunction.addEmail(ccEmails, assignedReportingUser);
//	        commonFunction.addEmail(ccEmails, assignorReportingUser);
//
//	        recipientUser = assignedUser;
//
//	    } else if (noteByAssignee) {
//
//	        commonFunction.addEmail(toEmails, addedByUser);
//	        commonFunction.addEmail(ccEmails, assignedUser);
//
////	        // Assignor's reporting person
//	        commonFunction.addEmail(ccEmails, assignorReportingUser);
//
//	        recipientUser = addedByUser;
//
//	    } else {
//
//	        commonFunction.addEmail(toEmails, assignedUser);
//	        commonFunction.addEmail(ccEmails, addedByUser);
//
//	        // Assignee's reporting person
//	        commonFunction.addEmail(ccEmails, assignedReportingUser);
//
//	        recipientUser = assignedUser;
//	    }
//
//	    // Buddy in CC
//	    commonFunction.addEmail(ccEmails, buddyUser);
//	    
//	    ClientEntity client = task.getClientId() != null
//	            ? clientRepository.findById(task.getClientId()).orElse(null)
//	            : null;
//	    // Client contacts configured for this task category
//	    addClientContactEmailsByCategory(task, client, ccEmails);
//
//	    // assignedTo is null or 0: still send the mail
//	    for (UserLoginEntity user : Arrays.asList(addedByUser, buddyUser, actionUser)) {
//	        if (!toEmails.isEmpty()) {
//	            break;
//	        }
//	        commonFunction.addEmail(toEmails, user);
//	        recipientUser = user;
//	    }
//
//	    // admin note with no assignee: greet the assignor
//	    if (recipientUser == null) {
//	        recipientUser = addedByUser;
//	    }
//
//	    // Remove duplicate email addresses
//	    ccEmails.removeAll(toEmails);
//
//	    if (toEmails.isEmpty()) {
//	        logger.warn("No recipients found for task {}", task.getTaskId());
//	        return;
//	    }
//
//	    String recipientName = commonFunction.getFirstName(recipientUser);
//	    String actionUserName = commonFunction.getFirstName(actionUser);
//
//	    String mailBody = commonFunction.getTaskNotesMailTemplate(
//	            recipientName,
//	            task.getTitle(),
//	            request.getNote(),
//	            actionUserName,
//	            ""
//	    );
//
//	    String[] to = toEmails.toArray(new String[0]);
//	    String[] cc = ccEmails.toArray(new String[0]);
//
//	    String subject = "Task App :: Task Notes";
//	    String emailSubject = "Task Id: " + request.getTaskId() + " - " + subject;
//
//	    SmtpEntity smtp = smtpRepo.findLatestSmtpDetails();
//
//	    Integer result = mailService.postMailAttach(
//	            to, cc, new String[0], mailBody,
//	            emailSubject, "", "", -1, "", smtp
//	    );
//
//	    logger.info(
//	            "Task Notes Mail. TaskId={}, Result={}, AssignedReporting={}, AssignorReporting={}, To={}, Cc={}",
//	            task.getTaskId(),
//	            result,
//	            assignedReportingUser != null ? assignedReportingUser.getEmail() : null,
//	            assignorReportingUser != null ? assignorReportingUser.getEmail() : null,
//	            toEmails,
//	            ccEmails
//	    );
//
//	    String ip = commonFunction.resolveClientIp(httpReq);
//	    String iplocal = commonFunction.getLocalIp();
//
//	    String fname = commonFunction.writeHTMLFile(
//	            mailBody,
//	            file_maillog + "/" + filePath,
//	            "np-" + System.currentTimeMillis()
//	    );
//
//	    commonFunction.createMailLog(
//	            1,
//	            recipientName,
//	            String.join(",", toEmails),
//	            String.join(",", ccEmails),
//	            String.join(",", toEmails),
//	            "",
//	            emailSubject,
//	            filePath + "/" + fname,
//	            ip,
//	            iplocal,
//	            1
//	    );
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

//public void sendTaskNotesMail(TaskNoteEntity request) throws Exception {
//
//    String filePath = commonFunction.createFolder(file_maillog);
//
//    TaskEntity task = taskRepo.findById(request.getTaskId())
//            .orElseThrow(() -> new RuntimeException("Task not found"));
//
//    Set<Integer> userIds = new HashSet<>();
//
//    Optional.ofNullable(task.getAssignedTo()).ifPresent(userIds::add);
//    Optional.ofNullable(task.getAddedBy()).ifPresent(userIds::add);
//    Optional.ofNullable(task.getBuddyId()).ifPresent(userIds::add);
//    Optional.ofNullable(request.getUserId()).ifPresent(userIds::add);
//
//    Map<Integer, UserLoginEntity> userMap = userLoginRepository.findAllById(userIds)
//            .stream()
//            .collect(Collectors.toMap(
//                    UserLoginEntity::getUserId,
//                    Function.identity()
//            ));
//
//    UserLoginEntity assignedUser = userMap.get(task.getAssignedTo());
//    UserLoginEntity addedByUser = userMap.get(task.getAddedBy());
//    UserLoginEntity buddyUser = task.getBuddyId() != null
//            ? userMap.get(task.getBuddyId()) : null;
//    UserLoginEntity actionUser = userMap.get(request.getUserId());
//
//    // Fetch reporting persons
//    UserLoginEntity assignedReportingUser = null;
//    UserLoginEntity assignorReportingUser = null;
//
//    if (assignedUser != null && assignedUser.getReportingPersonId() != null) {
//        assignedReportingUser = userLoginRepository
//                .findById(assignedUser.getReportingPersonId())
//                .orElse(null);
//    }
//
//    if (addedByUser != null && addedByUser.getReportingPersonId() != null) {
//        assignorReportingUser = userLoginRepository
//                .findById(addedByUser.getReportingPersonId())
//                .orElse(null);
//    }
//
//    Set<String> toEmails = new LinkedHashSet<>();
//    Set<String> ccEmails = new LinkedHashSet<>();
//
//    boolean isAdminUser = "Y".equalsIgnoreCase(request.getIsAdmin());
//    boolean noteByAssignee = Objects.equals(request.getUserId(), task.getAssignedTo());
//
//    UserLoginEntity recipientUser;
//
//    if (isAdminUser) {
//
//        commonFunction.addEmail(toEmails, assignedUser);
//        commonFunction.addEmail(toEmails, addedByUser);
//        commonFunction.addEmail(ccEmails, actionUser);
//
//        // Reporting persons of both TO recipients
//        commonFunction.addEmail(ccEmails, assignedReportingUser);
//        commonFunction.addEmail(ccEmails, assignorReportingUser);
//
//        recipientUser = assignedUser;
//
//    } else if (noteByAssignee) {
//
//        commonFunction.addEmail(toEmails, addedByUser);
//        commonFunction.addEmail(ccEmails, assignedUser);
//
////        // Assignor's reporting person
////        commonFunction.addEmail(ccEmails, assignorReportingUser);
//
//        recipientUser = addedByUser;
//
//    } else {
//
//        commonFunction.addEmail(toEmails, assignedUser);
//        commonFunction.addEmail(ccEmails, addedByUser);
//
//        // Assignee's reporting person
////        commonFunction.addEmail(ccEmails, assignedReportingUser);
//
//        recipientUser = assignedUser;
//    }
//
//    // Buddy in CC
//    commonFunction.addEmail(ccEmails, buddyUser);
//
//    // Remove duplicate email addresses
//    ccEmails.removeAll(toEmails);
//
//    if (toEmails.isEmpty()) {
//        logger.warn("No recipients found for task {}", task.getTaskId());
//        return;
//    }
//
//    String recipientName = commonFunction.getFirstName(recipientUser);
//    String actionUserName = commonFunction.getFirstName(actionUser);
//
//    String mailBody = commonFunction.getTaskNotesMailTemplate(
//            recipientName,
//            task.getTitle(),
//            request.getNote(),
//            actionUserName,
//            ""
//    );
//
//    String[] to = toEmails.toArray(new String[0]);
//    String[] cc = ccEmails.toArray(new String[0]);
//
//    String subject = "Task App :: Task Notes";
//    String emailSubject = "Task Id: " + request.getTaskId() + " - " + subject;
//
//    SmtpEntity smtp = smtpRepo.findLatestSmtpDetails();
//
//    Integer result = mailService.postMailAttach(
//            to, cc, new String[0], mailBody,
//            emailSubject, "", "", -1, "", smtp
//    );
//
//    logger.info(
//            "Task Notes Mail. TaskId={}, Result={}, AssignedReporting={}, AssignorReporting={}, To={}, Cc={}",
//            task.getTaskId(),
//            result,
//            assignedReportingUser != null ? assignedReportingUser.getEmail() : null,
//            assignorReportingUser != null ? assignorReportingUser.getEmail() : null,
//            toEmails,
//            ccEmails
//    );
//
//    String ip = commonFunction.resolveClientIp(httpReq);
//    String iplocal = commonFunction.getLocalIp();
//
//    String fname = commonFunction.writeHTMLFile(
//            mailBody,
//            file_maillog + "/" + filePath,
//            "np-" + System.currentTimeMillis()
//    );
//
//    commonFunction.createMailLog(
//            1,
//            recipientName,
//            String.join(",", toEmails),
//            String.join(",", ccEmails),
//            String.join(",", toEmails),
//            "",
//            emailSubject,
//            filePath + "/" + fname,
//            ip,
//            iplocal,
//            1
//    );
//}



}
