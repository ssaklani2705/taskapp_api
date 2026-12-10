package com.webelement.taskapp.entity;

import java.sql.Timestamp;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Entity

@Data
@ToString
@Table(name = "t_taskcategory")
public class TaskCategoryEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "i_taskcategoryid")
	private Integer taskcategoryId;

	@Column(name = "i_departmentid")
	private Integer departmentId;

	@Column(name = "s_name")
	private String name;

	@Column(name = "i_status")
	private Integer status;

	@Column(name = "i_userid")
	private Integer userId;

	@Column(name = "ts_regdate")
	private Timestamp regdate;

	@Column(name = "ts_moddate")
	private Timestamp moddate;

	@Column(name = "ts_duetime")
	private String duedatetime;

	@Column(name = "i_serviceid")
	private Integer serviceId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "i_departmentid", insertable = false, updatable = false)
	@NotFound(action = NotFoundAction.IGNORE)
	@JsonIgnore
	private DepartmentEntity department;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "i_serviceid", insertable = false, updatable = false)
	@NotFound(action = NotFoundAction.IGNORE)
	@JsonIgnore
	@ToString.Exclude
	@EqualsAndHashCode.Exclude
	private ServiceEntity service;

	@Column(name = "i_type")
	private Integer categoryType; // 1 = Employee only, 2 = Employee and Manager

	@JsonProperty("departmentName")
	public String getDepartmentName() {
		return department != null ? department.getName() : null;
	}

}
