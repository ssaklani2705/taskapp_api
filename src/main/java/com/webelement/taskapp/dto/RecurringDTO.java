package com.webelement.taskapp.dto;

import java.time.LocalTime;
import java.util.List;

import com.webelement.taskapp.entity.TransactionEntity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecurringDTO {

	private Integer recurringId;
	private Integer clientId;
	private String clientName;
	private String title;
	private String description;
	private Short type;
	private Integer date;
	private Short day;
	private Integer month;
	private Integer taskCatId;
	private String taskCatName;
	private Short status;
	private Short priority;
	private LocalTime time;

	private Short userId;
	private Short recurringGst;

	private List<TransactionEntity> transactionHistory;

	// For edit
	public RecurringDTO(Integer recurringId, Integer clientId, String title, String description, Short type,
			Integer date, Short day, Integer month, Integer taskCatId, Short status, Short priority, LocalTime time,
			Short recurringGst) {
		super();
		this.recurringId = recurringId;
		this.clientId = clientId;
		this.title = title;
		this.description = description;
		this.type = type;
		this.date = date;
		this.day = day;
		this.month = month;
		this.taskCatId = taskCatId;
		this.status = status;
		this.priority = priority;
		this.time = time;
		this.recurringGst = recurringGst;
	}

	// For view
	public RecurringDTO(Integer recurringId, Integer clientId, String clientName, String title, String description,
			Short type, Integer date, Short day, Integer month, Integer taskCatId, String taskCatName, Short status,
			Short priority, LocalTime time, Short recurringGst) {
		super();
		this.recurringId = recurringId;
		this.clientId = clientId;
		this.clientName = clientName;
		this.title = title;
		this.description = description;
		this.type = type;
		this.date = date;
		this.day = day;
		this.month = month;
		this.taskCatId = taskCatId;
		this.taskCatName = taskCatName;
		this.status = status;
		this.priority = priority;
		this.time = time;
		this.recurringGst = recurringGst;
	}

}