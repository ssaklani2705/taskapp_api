package com.webelement.taskapp.entity;

import java.sql.Timestamp;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Lob;
import javax.persistence.Table;

import lombok.Data;

@Data
@Entity
@Table(name = "t_setting")
public class SettingEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "i_settingid")
	private Integer settingId;

	@Column(name = "i_amount1")
	private Integer amount1;

	@Column(name = "i_amount2")
	private Integer amount2;

	@Column(name = "i_amount3")
	private Integer amount3;

	@Column(name = "i_amount4")
	private Integer amount4;
	
	@Column(name = "s_emailids", columnDefinition = "TEXT")
    private String emailIds;

	@Column(name = "i_status")
	private Short status;

	@Column(name = "ts_regdate")
	private Timestamp regdate;

	@Column(name = "ts_moddate")
	private Timestamp moddate;
	
	@Lob
	@Column(name = "s_category", columnDefinition = "LONGTEXT")
	private String category;
}
