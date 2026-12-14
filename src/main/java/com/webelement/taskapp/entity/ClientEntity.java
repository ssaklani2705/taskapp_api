package com.webelement.taskapp.entity;

import java.sql.Timestamp;
import java.time.LocalDate;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Lob;
import javax.persistence.Table;
import javax.persistence.Transient;

import lombok.*;

@Entity
@Table(name = "t_client")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClientEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "i_clientid")
	private Integer clientId;

	@Column(name = "s_name")
	private String name;

	@Column(name = "s_code")
	private String code;

	@Column(name = "s_pan")
	private String pan;

	@Column(name = "i_status")
	private Short status;

	@Column(name = "i_gstflag")
	private Short gstFlag;

	@Column(name = "s_gstno")
	private String gstNo;

	@Column(name = "i_stateid")
	private Integer stateId;

	@Column(name = "s_addressline1")
	private String addressLine1;

	@Column(name = "s_addressline2")
	private String addressLine2;

	@Column(name = "s_city")
	private String city;

	@Column(name = "s_pincode")
	private String pincode;

	@Column(name = "s_contactname")
	private String contactName;

	@Column(name = "s_contactemail")
	private String contactEmail;

	@Column(name = "s_contactmobile")
	private String contactMobile;

	@Column(name = "s_emails", columnDefinition = "LONGTEXT")
	private String emails;

	@Column(name = "d_startdate")
	private LocalDate startDate;

	@Column(name = "d_monthlycharge")
	private Double monthlyCharge;

	@Column(name = "d_outstanding")
	private Double outstanding;

	@Column(name = "i_managerid")
	private Integer managerId;

	@Column(name = "i_userid")
	private Integer userId;

	@Column(name = "ts_regdate")
	private Timestamp regdate;

	@Column(name = "ts_moddate")
	private Timestamp moddate;

	@Column(name = "i_taxflag")
	private Short taxFlag;

	@Column(name = "s_location")
	private String location;

	@Column(name = "i_planid")
	private Integer planId;

	@Column(name = "s_tan")
	private String tan;

	@Column(name = "d_last_election")
	private LocalDate lastElection;

	@Column(name = "d_coop")
	private LocalDate coopDate;

	@Column(name = "next_election_due")
	private LocalDate nextElectionDue;

	@Column(name = "d_society")
	private LocalDate societyDate;

	@Column(name = "registration_no")
	private String registrationNo;

	@Column(name = "i_noofmembers")
	private Integer noOfMembers;

	@Column(name = "i_crm_tl")
	private Integer crmTl;

	@Column(name = "i_crm_executive")
	private Integer crmExecutive;

	@Column(name = "i_acc_tl")
	private Integer accTl;

	@Column(name = "i_acc_executive")
	private Integer accExecutive;

	// Additional contact details - 1
	@Column(name = "s_cname1")
	private String contactName1;

	@Column(name = "s_cflat1")
	private String contactFlat1;

	@Column(name = "c_mobile1")
	private String contactMobile1;

	@Column(name = "s_email1")
	private String contactEmail1;

	// Additional contact details - 2
	@Column(name = "s_cname2")
	private String contactName2;

	@Column(name = "s_cflat2")
	private String contactFlat2;

	@Column(name = "c_mobile2")
	private String contactMobile2;

	@Column(name = "s_email2")
	private String contactEmail2;

	// Additional contact details - 3
	@Column(name = "s_cname3")
	private String contactName3;

	@Column(name = "s_cflat3")
	private String contactFlat3;

	@Column(name = "c_mobile3")
	private String contactMobile3;

	@Column(name = "s_email3")
	private String contactEmail3;

	// Additional contact details - 4
	@Column(name = "s_cname4")
	private String contactName4;

	@Column(name = "s_cflat4")
	private String contactFlat4;

	@Column(name = "c_mobile4")
	private String contactMobile4;

	@Column(name = "s_email4")
	private String contactEmail4;

	// Additional contact details - 5
	@Column(name = "s_cname5")
	private String contactName5;

	@Column(name = "s_cflat5")
	private String contactFlat5;

	@Column(name = "c_mobile5")
	private String contactMobile5;

	@Column(name = "s_email5")
	private String contactEmail5;

	// Additional contact details - 6
	@Column(name = "s_cname6")
	private String contactName6;

	@Column(name = "s_cflat6")
	private String contactFlat6;

	@Column(name = "c_mobile6")
	private String contactMobile6;

	@Column(name = "s_email6")
	private String contactEmail6;

	// Additional contact details - 7
	@Column(name = "s_cname7")
	private String contactName7;

	@Column(name = "s_cflat7")
	private String contactFlat7;

	@Column(name = "c_mobile7")
	private String contactMobile7;

	@Column(name = "s_email7")
	private String contactEmail7;

	// Additional contact details - 8
	@Column(name = "s_cname8")
	private String contactName8;

	@Column(name = "s_cflat8")
	private String contactFlat8;

	@Column(name = "c_mobile8")
	private String contactMobile8;

	@Column(name = "s_email8")
	private String contactEmail8;

	// Additional contact details - 9
	@Column(name = "s_cname9")
	private String contactName9;

	@Column(name = "s_cflat9")
	private String contactFlat9;

	@Column(name = "c_mobile9")
	private String contactMobile9;

	@Column(name = "s_email9")
	private String contactEmail9;

	// Additional contact details - 10
	@Column(name = "s_cname10")
	private String contactName10;

	@Column(name = "s_cflat10")
	private String contactFlat10;

	@Column(name = "c_mobile10")
	private String contactMobile10;

	@Column(name = "s_email10")
	private String contactEmail10;

	// Additional contact details - 11
	@Column(name = "s_cname11")
	private String contactName11;

	@Column(name = "s_cflat11")
	private String contactFlat11;

	@Column(name = "c_mobile11")
	private String contactMobile11;

	@Column(name = "s_email11")
	private String contactEmail11;

	// Additional contact details - 12
	@Column(name = "s_cname12")
	private String contactName12;

	@Column(name = "s_cflat12")
	private String contactFlat12;

	@Column(name = "c_mobile12")
	private String contactMobile12;

	@Column(name = "s_email12")
	private String contactEmail12;

	// Additional contact details - 13
	@Column(name = "s_cname13")
	private String contactName13;

	@Column(name = "s_cflat13")
	private String contactFlat13;

	@Column(name = "c_mobile13")
	private String contactMobile13;

	@Column(name = "s_email13")
	private String contactEmail13;

	// Additional contact details - 14
	@Column(name = "s_cname14")
	private String contactName14;

	@Column(name = "s_cflat14")
	private String contactFlat14;

	@Column(name = "c_mobile14")
	private String contactMobile14;

	@Column(name = "s_email14")
	private String contactEmail14;

	// Additional contact details - 15
	@Column(name = "s_cname15")
	private String contactName15;

	@Column(name = "s_cflat15")
	private String contactFlat15;

	@Column(name = "c_mobile15")
	private String contactMobile15;

	@Column(name = "s_email15")
	private String contactEmail15;

	// Additional contact details - 16
	@Column(name = "s_cname16")
	private String contactName16;

	@Column(name = "s_cflat16")
	private String contactFlat16;

	@Column(name = "c_mobile16")
	private String contactMobile16;

	@Column(name = "s_email16")
	private String contactEmail16;

	// Additional contact details - 17
	@Column(name = "s_cname17")
	private String contactName17;

	@Column(name = "s_cflat17")
	private String contactFlat17;

	@Column(name = "c_mobile17")
	private String contactMobile17;

	@Column(name = "s_email17")
	private String contactEmail17;

	// Additional contact details - 18
	@Column(name = "s_cname18")
	private String contactName18;

	@Column(name = "s_cflat18")
	private String contactFlat18;

	@Column(name = "c_mobile18")
	private String contactMobile18;

	@Column(name = "s_email18")
	private String contactEmail18;

	// Additional contact details - 19
	@Column(name = "s_cname19")
	private String contactName19;

	@Column(name = "s_cflat19")
	private String contactFlat19;

	@Column(name = "c_mobile19")
	private String contactMobile19;

	@Column(name = "s_email19")
	private String contactEmail19;

	@Column(name = "i_crmflag")
	private Short crmFlag;

	@Column(name = "i_accountsflag")
	private Short accountsFlag;

	// Transient fields for Excel
	@Transient
	private Integer excelRowNumber;

	@Transient
	private String stateNameForExcel;

//	@Transient
//	private String managerNameForExcel;

	@Transient
	private String planNameForExcel;

	@Transient
	private String crmTlEmailForExcel;

	@Transient
	private String crmExecutiveEmailForExcel;

	@Transient
	private String accTlEmailForExcel;

	@Transient
	private String accExecutiveEmailForExcel;
	
	@Lob
	@Column(name = "s_email_sent_to", columnDefinition = "LONGTEXT")
	private String emailSentTo;
	
	@Lob
	@Column(name = "s_services_and_taskcategory", columnDefinition = "LONGTEXT")
	private String serviceWithTaskCategoryId;
}
