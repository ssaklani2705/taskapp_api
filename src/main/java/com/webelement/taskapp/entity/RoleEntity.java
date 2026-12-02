package com.webelement.taskapp.entity;

import java.sql.Timestamp;
import java.util.List;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.NamedAttributeNode;
import javax.persistence.NamedEntityGraph;
import javax.persistence.OneToMany;
import javax.persistence.Table;
import javax.persistence.Transient;

import com.webelement.taskapp.dto.ModulePermissionDTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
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
    
    
    @OneToMany(fetch = FetchType.LAZY)
    @JoinColumn(name = "i_roleid", referencedColumnName = "i_roleid",
                insertable = false, updatable = false)
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<PermissionEntity> permissions = new ArrayList<>();
    
    @Transient
	private List<ModulePermissionDTO> module;
    
    @Transient
	private List<TransactionEntity> transactionhistory;
    
    @Column(name = "i_sequence")
    private Integer sequence;
    					
}
