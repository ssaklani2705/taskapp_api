package com.webelement.taskapp.dto;

import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class UserInfo {

	private static final String[] WEEK_DAYS = { "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday",
			"Saturday" };

	private int userId;
	private String firstName;
	private String email;
	private String mobile;
	private int status;
	private String permission;
	private String departmentName;
	private String designationName;
	private String taskCategoryNames;
	private String taskcategoryIds;
	private String isHod;
	private String weeklyOffNames;
	private String companyName;
	private Integer companyId;
	private String shiftName;
	@JsonFormat(pattern = "HH:mm")
	private LocalTime fromTime;
	@JsonFormat(pattern = "HH:mm")
	private LocalTime toTime;

	private String roleName;
	private String serviceName;
	private Integer serviceId;

	// NEW: used by login
	private Integer roleId;
	
	private Integer designationId;
	
	private String reportingPersonName;
	

	// Login constructor (permission comes from t_role.s_admin)
	public UserInfo(int userId, String firstName, String email, String mobile, int status, String permission,
			String designationName,int designationId,Integer serviceId,String reportingPersonName) {
		super();
		this.userId = userId;
		this.firstName = firstName;
		this.email = email;
		this.mobile = mobile;
		this.status = status;
		this.permission = permission;
		this.designationName = designationName;
		this.designationId = designationId;
		this.serviceId = serviceId;
		this.reportingPersonName = reportingPersonName;
	}

	// Older 8-arg constructor (kept in case other code still uses it)
	public UserInfo(int userId, String firstName, String email, String mobile, int status, String permission,
			String designationName, String isHod) {
		super();
		this.userId = userId;
		this.firstName = firstName;
		this.email = email;
		this.mobile = mobile;
		this.status = status;
		this.permission = permission;
		this.designationName = designationName;
		this.isHod = isHod;
	}

	// Used by findBasicUserInfo query (last argument is u.weeklyOff, a Short)
//	public UserInfo(int userId, String firstName, String email, String mobile, int status, String permission,
//			String departmentName, String designationName, String isHod, Short weeklyOff, String companyName,
//			Integer companyId, String shiftName, LocalTime fromTime, LocalTime toTime, String roleName,
//			String serviceName,String reportingPersonName,int serviceId) {
//		super();
//		this.userId = userId;
//		this.firstName = firstName;
//		this.email = email;
//		this.mobile = mobile;
//		this.status = status;
//		this.permission = permission;
//		this.departmentName = departmentName;
//		this.designationName = designationName;
//		this.isHod = isHod;
//		this.weeklyOffNames = (weeklyOff != null && weeklyOff >= 1 && weeklyOff <= 7) ? WEEK_DAYS[weeklyOff - 1] : "";
//		this.companyName = companyName;
//		this.companyId = companyId;
//		this.shiftName = shiftName;
//		this.fromTime = fromTime;
//		this.toTime = toTime;
//		this.roleName = roleName;
//		this.serviceName = serviceName;
//		this.reportingPersonName = reportingPersonName;
//		this.serviceId = serviceId;
//	}
	public UserInfo(int userId, String firstName, String email, String mobile, int status, String permission,
	        String departmentName, String designationName, String isHod, Short weeklyOff, String companyName,
	        Integer companyId, String shiftName, LocalTime fromTime, LocalTime toTime, String roleName,
	        String serviceName, String reportingPersonName, Integer serviceId) {

	    super();
	    this.userId = userId;
	    this.firstName = firstName;
	    this.email = email;
	    this.mobile = mobile;
	    this.status = status;
	    this.permission = permission;
	    this.departmentName = departmentName;
	    this.designationName = designationName;
	    this.isHod = isHod;
	    this.weeklyOffNames = (weeklyOff != null && weeklyOff >= 1 && weeklyOff <= 7)
	            ? WEEK_DAYS[weeklyOff - 1] : "";
	    this.companyName = companyName;
	    this.companyId = companyId;
	    this.shiftName = shiftName;
	    this.fromTime = fromTime;
	    this.toTime = toTime;
	    this.roleName = roleName;
	    this.serviceName = serviceName;
	    this.reportingPersonName = reportingPersonName;
	    this.serviceId = serviceId;
	}
}