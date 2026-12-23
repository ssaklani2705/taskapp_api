package com.webelement.taskapp.controller;

import com.webelement.taskapp.entity.TaskEntity;

public interface TaskMailService {
	public void sendTaskStatusMail(TaskEntity task, String oldStatus, String newStatus,int userId) throws Exception;

	public void sendTaskReassignMail(TaskEntity task, Integer oldAssigneeId) throws Exception;

	public void sendTaskAssignedMail(TaskEntity task) throws Exception;

	public void sendTaskBuddyAssignedMail(TaskEntity savedTask, String remark);
}
