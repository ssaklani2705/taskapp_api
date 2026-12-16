package com.webelement.taskapp.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.webelement.taskapp.dto.ModulePermissionDTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.sql.Timestamp;
import java.util.Date;
import java.util.List;

import javax.persistence.*;

import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;

@Entity
@Table(name = "t_userlogin")

@Data
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@ToString
public class UserLoginEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "i_userid")
	private Integer userId;

	@Column(name = "s_firstname")
	private String firstName;

	@Column(name = "s_mobileno")
	private String mobileNo;

	@Column(name = "s_email")
	private String email;

	@Column(name = "s_password")
	private String password;

	@Column(name = "s_telephone")
	private String telephone;

	@Column(name = "d_expirydate")
	@Temporal(TemporalType.DATE)
	private Date expiryDate;

	@Column(name = "s_permission")
	private String permission;

	@Column(name = "i_status")
	private int status;

	@Column(name = "ts_regdate")
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	private Timestamp regDate;

	@Column(name = "ts_moddate")
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	private Timestamp modDate;

	@Column(name = "ts_sentlinkdate")
	private Timestamp sentLinkDate;

	@Column(name = "i_qcflag")
	private Short qcFlag;

	@Column(name = "s_pcb")
	private String pcb;

	@Column(name = "s_taskcategoryIds")
	private String taskcategoryIds;

	@Column(name = "i_companyId")
	private Integer companyId;

	@Transient
	private List<Integer> categoryIds;

	@Transient
	private List<String> TaskCategories;

	@Transient
	private String pcbName;

	@Transient
	private int createdBy;

	@Transient
	private List<ModulePermissionDTO> module;

	@Transient
	private List<TransactionEntity> transactionhistory;

	// ---------- Department (single, stored in the same CSV column) ----------

	/** Stored in DB as comma separated ids, e.g. "3" (single value now) */
	@Column(name = "s_departmentids")
	private String departmentIdsCsv;

	/** Used in request/response JSON, not stored directly */
	@Transient
	private List<Integer> departmentIds;

	/** NEW: single department id used by the form (request and response) */
	@Transient
	private Integer departmentId;

	@Transient
	private String departmentName;

	@Column(name = "i_designationid")
	private Integer designationId;

	@Transient
	private String designationName;

	@Column(name = "s_ishod")
	private String isHod; // "Y" / "N" (no longer set from the form)

	@Column(name = "i_weekly_off")
	private Short weeklyOff;

	@Transient
	private List<Integer> weeklyOffIds; // for the edit form

	

	@Column(name = "i_shiftid")
	private Integer shiftId;

	// ---------- NEW ----------
	@Column(name = "i_roleid")
	private Integer roleId;

	@Column(name = "i_serviceid")
	private Integer serviceId;
	
	@Column(name = "i_reportingpersonid")
	private Integer reportingPersonId;
	
//	@Column(name = "s_greathr_emp_id", unique = true, length = 50)
	@Column(name = "s_greathr_emp_id")
	private String greatHrEmpId;
	

	@Transient
	private String reportingPersonName;

	public UserLoginEntity(Integer userId, String firstName, String mobileNo, String email, String password,
			String telephone, Date expiryDate, String permission, int status, Timestamp regDate, Timestamp modDate,
			Timestamp sentLinkDate, Short qcFlag, String pcb, String pcbName, int createdBy) {
		super();
		this.userId = userId;
		this.firstName = firstName;
		this.mobileNo = mobileNo;
		this.email = email;
		this.password = password;
		this.telephone = telephone;
		this.expiryDate = expiryDate;
		this.permission = permission;
		this.status = status;
		this.regDate = regDate;
		this.modDate = modDate;
		this.sentLinkDate = sentLinkDate;
		this.qcFlag = qcFlag;
		this.pcb = pcb;
		this.pcbName = pcbName;
		this.createdBy = createdBy;
	}

	@Transient private String companyName;
	@Transient private String shiftName;
	@Transient private String shiftTime;
	@Transient private String roleName;
	@Transient private String serviceName;
	
	@Transient
	private Integer excelRowNumber;


	@Transient
	private String departmentNameForExcel;


	@Transient
	private String roleNameForExcel;


	@Transient
	private String designationNameForExcel;


	@Transient
	private String serviceNameForExcel;


	@Transient
	private String reportingPersonEmailForExcel;


	@Transient
	private String companyNameForExcel;


	@Transient
	private String shiftNameForExcel;


	@Transient
	private String weeklyOffNameForExcel;
	
	@ManyToOne(fetch = FetchType.LAZY)
	@JsonIgnore
	@NotFound(action = NotFoundAction.IGNORE)
	@JoinColumn(name = "i_companyid", insertable = false, updatable = false)
	private CompanyEntity company;

	@ManyToOne(fetch = FetchType.LAZY)
	@JsonIgnore
	@NotFound(action = NotFoundAction.IGNORE)
	@JoinColumn(name = "i_shiftid", insertable = false, updatable = false)
	private CompanyShiftEntity companyShift;
	
	@ManyToOne(fetch = FetchType.LAZY)
	@JsonIgnore
	@NotFound(action = NotFoundAction.IGNORE)
	@JoinColumn(name = "i_roleid", insertable = false, updatable = false)
	private RoleEntity roles;
	
	@ManyToOne(fetch = FetchType.LAZY)
	@JsonIgnore
	@NotFound(action = NotFoundAction.IGNORE)
	@JoinColumn(name = "i_serviceid", insertable = false, updatable = false)
	private ServiceEntity services;
}