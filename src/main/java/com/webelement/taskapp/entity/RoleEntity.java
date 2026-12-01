package com.webelement.taskapp.entity;

import java.sql.Timestamp;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Data
@Setter
@Getter
@ToString
@Entity
@Table(name = "t_role")
public class RoleEntity {
	
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "i_roleid")
    private Integer roleId;
    	
    @Column(name = "s_name")
    private String name;
    	
    @Column(name = "s_admin")
    private String admin;
    	
    @Column(name = "i_status")
    private Integer status;
    	
    @Column(name = "ts_regdate")
    private Timestamp regdate;
    	
    @Column(name = "ts_moddate")
    private Timestamp moddate;
    					
}
