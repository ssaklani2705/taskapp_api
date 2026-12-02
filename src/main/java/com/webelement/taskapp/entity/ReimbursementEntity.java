package com.webelement.taskapp.entity;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.Date;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;
import javax.persistence.Transient;

import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Data
@Setter
@Getter
@ToString
@Entity
@Table(name = "t_reimbursement")
public class ReimbursementEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "i_reimbursementid")
	private Integer reimbursementId;

	@Column(name = "d_amount", precision = 6, scale = 2)
	private BigDecimal amount;

	@Temporal(TemporalType.DATE)
	@JsonFormat(pattern = "yyyy-MM-dd")
	@Column(name = "d_date")
	private Date date;

	@Column(name = "s_remarks", length = 500)
	private String remarks;

	@Column(name = "s_filename", length = 500)
	private String fileName;

	@Column(name = "i_addedby")
	private Integer addedBy;

	@Column(name = "i_approvalstatus")
	private Short approvalStatus;

	@Column(name = "i_status")
	private Short status;

	@Column(name = "ts_regdate")
	private Timestamp regdate;

	@Column(name = "ts_moddate")
	private Timestamp moddate;
	
	@Transient
	private String addedByName;

}
