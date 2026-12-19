package com.webelement.taskapp.entity;

import java.time.LocalDateTime;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import javax.persistence.Transient;
import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import javax.persistence.ConstraintMode;
import javax.persistence.ForeignKey;

@Entity
@Table(name = "t_task")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class TaskEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "i_taskid", nullable = false)
	private Integer taskId;

	@Column(name = "i_clientid")
	private Integer clientId;

	@Column(name = "d_date")
	private LocalDateTime date;

	@Column(name = "i_taskcategoryid")
	private Integer taskCategoryId;

	@Column(name = "s_description", columnDefinition = "LONGTEXT")
	private String description;

	@Column(name = "s_filename1", length = 100)
	private String fileName1;

	@Column(name = "s_filename2", length = 100)
	private String fileName2;

	@Column(name = "i_addedby")
	private Integer addedBy;

	@Column(name = "i_assignedto")
	private Integer assignedTo;

	@Column(name = "i_priority")
	private Short priority;

	@Column(name = "s_closeremarks", columnDefinition = "LONGTEXT")
	private String closeRemarks;

	@Column(name = "s_filename3", length = 100)
	private String fileName3;

	@Column(name = "s_filename4", length = 100)
	private String fileName4;
	
	@Column(name = "i_status")
	private Short status;
	@Column(name = "ts_regdate")
	private LocalDateTime registrationDate;
	@Column(name = "ts_moddate")
	private LocalDateTime modificationDate;
	@Column(name = "s_title", length = 100)
	private String title;

	@Column(name = "i_taskstatus")
	private Short taskStatus;
	@Column(name = "i_reopencounts")
	private Integer reopenCount = 0;

	@ManyToOne(fetch = FetchType.LAZY)
	@JsonIgnore
	@NotFound(action = NotFoundAction.IGNORE)
	@JoinColumn(name = "i_clientid", referencedColumnName = "i_clientid", insertable = false, updatable = false)
	private ClientEntity client;

	@ManyToOne(fetch = FetchType.LAZY)
	@JsonIgnore
	@NotFound(action = NotFoundAction.IGNORE)
	@JoinColumn(name = "i_taskcategoryid", referencedColumnName = "i_taskcategoryid", insertable = false, updatable = false)
	private TaskCategoryEntity taskCategory;

	@ManyToOne(fetch = FetchType.LAZY)
	@JsonIgnore
	@NotFound(action = NotFoundAction.IGNORE)
	@JoinColumn(name = "i_assignedto", referencedColumnName = "i_userid", insertable = false, updatable = false)
	private UserLoginEntity assignedUser;

	@ManyToOne(fetch = FetchType.LAZY)
	@JsonIgnore
	@NotFound(action = NotFoundAction.IGNORE)
	@JoinColumn(name = "i_addedby", referencedColumnName = "i_userid", insertable = false, updatable = false)
	private UserLoginEntity assignedByUser;
	
	
	
	@ManyToOne(fetch = FetchType.LAZY)
	@JsonIgnore
	@NotFound(action = NotFoundAction.IGNORE)
	@JoinColumn(name = "i_buddyid", insertable = false, updatable = false, foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))   // use your real column name
	private UserLoginEntity buddyUser;

	@Transient
	private Integer ManagerId;

	@Column(name = "d_enddate")
	private LocalDateTime endDate;

	@Column(name = "i_systemflag")
	private Integer systemFlag;
	
	@Column(name = "i_usertype")
	private Integer userType;   // 1 = Employee, 2 = Manager
	
	@Column(name = "d_rating")
	private Double rating;
	
	@Column(name = "i_buddyid")
	private Integer buddyId;
	
	@Column(name = "d_closedatetime")
	private LocalDateTime closeDateTime;

}
