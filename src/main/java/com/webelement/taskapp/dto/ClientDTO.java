package com.webelement.taskapp.dto;

import lombok.*;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.webelement.taskapp.entity.TransactionEntity;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClientDTO {

	private Integer clientId;
	private String name;
	private String code;
	private String pan;
	private Short status;
	private Short gstFlag;
	private String gstNo;

	private Integer stateId;
	private String stateName;

	private String addressLine1;
	private String addressLine2;
	private String city;
	private String pincode;

	private String contactName;
	private String contactEmail;
	private String contactMobile;
	private String emails;

	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
	private LocalDate startDate;

	private Double monthlyCharge;
	private Double outstanding;

	private Integer userId;

	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	private Date regdate;

	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	private Date moddate;

	private Short taxFlag;
	private String location;

	private Integer planId;
	private String planName;

	// Additional client details
	private String tan;

	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
	private LocalDate lastElection;

	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
	private LocalDate coopDate;

	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
	private LocalDate nextElectionDue;

	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
	private LocalDate societyDate;

	private String registrationNo;
	private Integer noOfMembers;
	
	private Short crmFlag;
	private Short accountsFlag;

	private Integer crmTl;
	private Integer crmExecutive;
	private Integer accTl;
	private Integer accExecutive;

	// Additional contact details - 1
	private String contactName1;
	private String contactFlat1;
	private String contactMobile1;
	private String contactEmail1;

	// Additional contact details - 2
	private String contactName2;
	private String contactFlat2;
	private String contactMobile2;
	private String contactEmail2;

	// Additional contact details - 3
	private String contactName3;
	private String contactFlat3;
	private String contactMobile3;
	private String contactEmail3;

	// Additional contact details - 4
	private String contactName4;
	private String contactFlat4;
	private String contactMobile4;
	private String contactEmail4;

	// Additional contact details - 5
	private String contactName5;
	private String contactFlat5;
	private String contactMobile5;
	private String contactEmail5;

	// Additional contact details - 6
	private String contactName6;
	private String contactFlat6;
	private String contactMobile6;
	private String contactEmail6;

	// Additional contact details - 7
	private String contactName7;
	private String contactFlat7;
	private String contactMobile7;
	private String contactEmail7;

	// Additional contact details - 8
	private String contactName8;
	private String contactFlat8;
	private String contactMobile8;
	private String contactEmail8;

	// Additional contact details - 9
	private String contactName9;
	private String contactFlat9;
	private String contactMobile9;
	private String contactEmail9;

	// Additional contact details - 10
	private String contactName10;
	private String contactFlat10;
	private String contactMobile10;
	private String contactEmail10;

	// Additional contact details - 11
	private String contactName11;
	private String contactFlat11;
	private String contactMobile11;
	private String contactEmail11;

	// Additional contact details - 12
	private String contactName12;
	private String contactFlat12;
	private String contactMobile12;
	private String contactEmail12;

	// Additional contact details - 13
	private String contactName13;
	private String contactFlat13;
	private String contactMobile13;
	private String contactEmail13;

	// Additional contact details - 14
	private String contactName14;
	private String contactFlat14;
	private String contactMobile14;
	private String contactEmail14;

	// Additional contact details - 15
	private String contactName15;
	private String contactFlat15;
	private String contactMobile15;
	private String contactEmail15;

	// Additional contact details - 16
	private String contactName16;
	private String contactFlat16;
	private String contactMobile16;
	private String contactEmail16;

	// Additional contact details - 17
	private String contactName17;
	private String contactFlat17;
	private String contactMobile17;
	private String contactEmail17;

	// Additional contact details - 18
	private String contactName18;
	private String contactFlat18;
	private String contactMobile18;
	private String contactEmail18;

	// Additional contact details - 19
	private String contactName19;
	private String contactFlat19;
	private String contactMobile19;
	private String contactEmail19;

	private String crmTlName;
	private String crmExecutiveName;
	private String accTlName;
	private String accExecutiveName;
	
	private String teamType;
	private Integer assignedUserId;

	private List<TransactionEntity> transactionHistory;

	// Constructor for getClientById projection
	public ClientDTO(Integer clientId, String name, String code, String pan, Short status, Short gstFlag, String gstNo,
			Integer stateId, String stateName, String addressLine1, String addressLine2, String city, String pincode,
			String contactName, String contactEmail, String contactMobile, String emails, LocalDate startDate,
			Double monthlyCharge, Double outstanding, Integer userId, Date regdate, Date moddate, Short taxFlag,
			String location, Integer planId, String planName, String tan, LocalDate lastElection, LocalDate coopDate,
			LocalDate nextElectionDue, LocalDate societyDate, String registrationNo, Integer noOfMembers, Short crmFlag, Short accountsFlag, Integer crmTl,
			Integer crmExecutive, Integer accTl, Integer accExecutive, String contactName1, String contactFlat1,
			String contactMobile1, String contactEmail1, String contactName2, String contactFlat2,
			String contactMobile2, String contactEmail2, String contactName3, String contactFlat3,
			String contactMobile3, String contactEmail3, String contactName4, String contactFlat4,
			String contactMobile4, String contactEmail4, String contactName5, String contactFlat5,
			String contactMobile5, String contactEmail5, String contactName6, String contactFlat6,
			String contactMobile6, String contactEmail6, String contactName7, String contactFlat7,
			String contactMobile7, String contactEmail7, String contactName8, String contactFlat8,
			String contactMobile8, String contactEmail8, String contactName9, String contactFlat9,
			String contactMobile9, String contactEmail9, String contactName10, String contactFlat10,
			String contactMobile10, String contactEmail10, String contactName11, String contactFlat11,
			String contactMobile11, String contactEmail11, String contactName12, String contactFlat12,
			String contactMobile12, String contactEmail12, String contactName13, String contactFlat13,
			String contactMobile13, String contactEmail13, String contactName14, String contactFlat14,
			String contactMobile14, String contactEmail14, String contactName15, String contactFlat15,
			String contactMobile15, String contactEmail15, String contactName16, String contactFlat16,
			String contactMobile16, String contactEmail16, String contactName17, String contactFlat17,
			String contactMobile17, String contactEmail17, String contactName18, String contactFlat18,
			String contactMobile18, String contactEmail18, String contactName19, String contactFlat19,
			String contactMobile19, String contactEmail19) {

		this.clientId = clientId;
		this.name = name;
		this.code = code;
		this.pan = pan;
		this.status = status;
		this.gstFlag = gstFlag;
		this.gstNo = gstNo;
		this.stateId = stateId;
		this.stateName = stateName;
		this.addressLine1 = addressLine1;
		this.addressLine2 = addressLine2;
		this.city = city;
		this.pincode = pincode;
		this.contactName = contactName;
		this.contactEmail = contactEmail;
		this.contactMobile = contactMobile;
		this.emails = emails;
		this.startDate = startDate;
		this.monthlyCharge = monthlyCharge;
		this.outstanding = outstanding;
//		this.name1 = name1;
//		this.emailId1 = emailId1;
//		this.name2 = name2;
//		this.emailId2 = emailId2;
//		this.name3 = name3;
//		this.emailId3 = emailId3;
		this.userId = userId;
		this.regdate = regdate;
		this.moddate = moddate;
		this.taxFlag = taxFlag;
		this.location = location;
		this.planId = planId;
		this.planName = planName;

		// Additional client details
		this.tan = tan;
		this.lastElection = lastElection;
		this.coopDate = coopDate;
		this.nextElectionDue = nextElectionDue;
		this.societyDate = societyDate;
		this.registrationNo = registrationNo;
		this.noOfMembers = noOfMembers;

		this.crmFlag = crmFlag;
		this.accountsFlag = accountsFlag;
		this.crmTl = crmTl;
		this.crmExecutive = crmExecutive;
		this.accTl = accTl;
		this.accExecutive = accExecutive;

		// Contact 1
		this.contactName1 = contactName1;
		this.contactFlat1 = contactFlat1;
		this.contactMobile1 = contactMobile1;
		this.contactEmail1 = contactEmail1;

		// Contact 2
		this.contactName2 = contactName2;
		this.contactFlat2 = contactFlat2;
		this.contactMobile2 = contactMobile2;
		this.contactEmail2 = contactEmail2;

		// Contact 3
		this.contactName3 = contactName3;
		this.contactFlat3 = contactFlat3;
		this.contactMobile3 = contactMobile3;
		this.contactEmail3 = contactEmail3;

		// Contact 4
		this.contactName4 = contactName4;
		this.contactFlat4 = contactFlat4;
		this.contactMobile4 = contactMobile4;
		this.contactEmail4 = contactEmail4;

		// Contact 5
		this.contactName5 = contactName5;
		this.contactFlat5 = contactFlat5;
		this.contactMobile5 = contactMobile5;
		this.contactEmail5 = contactEmail5;

		// Contact 6
		this.contactName6 = contactName6;
		this.contactFlat6 = contactFlat6;
		this.contactMobile6 = contactMobile6;
		this.contactEmail6 = contactEmail6;

		// Contact 7
		this.contactName7 = contactName7;
		this.contactFlat7 = contactFlat7;
		this.contactMobile7 = contactMobile7;
		this.contactEmail7 = contactEmail7;

		// Contact 8
		this.contactName8 = contactName8;
		this.contactFlat8 = contactFlat8;
		this.contactMobile8 = contactMobile8;
		this.contactEmail8 = contactEmail8;

		// Contact 9
		this.contactName9 = contactName9;
		this.contactFlat9 = contactFlat9;
		this.contactMobile9 = contactMobile9;
		this.contactEmail9 = contactEmail9;

		// Contact 10
		this.contactName10 = contactName10;
		this.contactFlat10 = contactFlat10;
		this.contactMobile10 = contactMobile10;
		this.contactEmail10 = contactEmail10;

		// Contact 11
		this.contactName11 = contactName11;
		this.contactFlat11 = contactFlat11;
		this.contactMobile11 = contactMobile11;
		this.contactEmail11 = contactEmail11;

		// Contact 12
		this.contactName12 = contactName12;
		this.contactFlat12 = contactFlat12;
		this.contactMobile12 = contactMobile12;
		this.contactEmail12 = contactEmail12;

		// Contact 13
		this.contactName13 = contactName13;
		this.contactFlat13 = contactFlat13;
		this.contactMobile13 = contactMobile13;
		this.contactEmail13 = contactEmail13;

		// Contact 14
		this.contactName14 = contactName14;
		this.contactFlat14 = contactFlat14;
		this.contactMobile14 = contactMobile14;
		this.contactEmail14 = contactEmail14;

		// Contact 15
		this.contactName15 = contactName15;
		this.contactFlat15 = contactFlat15;
		this.contactMobile15 = contactMobile15;
		this.contactEmail15 = contactEmail15;

		// Contact 16
		this.contactName16 = contactName16;
		this.contactFlat16 = contactFlat16;
		this.contactMobile16 = contactMobile16;
		this.contactEmail16 = contactEmail16;

		// Contact 17
		this.contactName17 = contactName17;
		this.contactFlat17 = contactFlat17;
		this.contactMobile17 = contactMobile17;
		this.contactEmail17 = contactEmail17;

		// Contact 18
		this.contactName18 = contactName18;
		this.contactFlat18 = contactFlat18;
		this.contactMobile18 = contactMobile18;
		this.contactEmail18 = contactEmail18;

		// Contact 19
		this.contactName19 = contactName19;
		this.contactFlat19 = contactFlat19;
		this.contactMobile19 = contactMobile19;
		this.contactEmail19 = contactEmail19;
	}

//	 Get details
	// Constructor for getClientById projection
	public ClientDTO(Integer clientId, String name, String code, String pan, Short status, Short gstFlag, String gstNo,
			Integer stateId, String stateName, String addressLine1, String addressLine2, String city, String pincode,
			String contactName, String contactEmail, String contactMobile, String emails, LocalDate startDate,
			Double monthlyCharge, Double outstanding, Integer userId, Date regdate, Date moddate, Short taxFlag,
			String location, Integer planId, String planName, String tan, LocalDate lastElection, LocalDate coopDate,
			LocalDate nextElectionDue, LocalDate societyDate, String registrationNo, Integer noOfMembers, Short crmFlag, Short accountsFlag, Integer crmTl,
			Integer crmExecutive, Integer accTl, Integer accExecutive, String contactName1, String contactFlat1,
			String contactMobile1, String contactEmail1, String contactName2, String contactFlat2,
			String contactMobile2, String contactEmail2, String contactName3, String contactFlat3,
			String contactMobile3, String contactEmail3, String contactName4, String contactFlat4,
			String contactMobile4, String contactEmail4, String contactName5, String contactFlat5,
			String contactMobile5, String contactEmail5, String contactName6, String contactFlat6,
			String contactMobile6, String contactEmail6, String contactName7, String contactFlat7,
			String contactMobile7, String contactEmail7, String contactName8, String contactFlat8,
			String contactMobile8, String contactEmail8, String contactName9, String contactFlat9,
			String contactMobile9, String contactEmail9, String contactName10, String contactFlat10,
			String contactMobile10, String contactEmail10, String contactName11, String contactFlat11,
			String contactMobile11, String contactEmail11, String contactName12, String contactFlat12,
			String contactMobile12, String contactEmail12, String contactName13, String contactFlat13,
			String contactMobile13, String contactEmail13, String contactName14, String contactFlat14,
			String contactMobile14, String contactEmail14, String contactName15, String contactFlat15,
			String contactMobile15, String contactEmail15, String contactName16, String contactFlat16,
			String contactMobile16, String contactEmail16, String contactName17, String contactFlat17,
			String contactMobile17, String contactEmail17, String contactName18, String contactFlat18,
			String contactMobile18, String contactEmail18, String contactName19, String contactFlat19,
			String contactMobile19, String contactEmail19, String crmTlName, String crmExecutiveName, String accTlName,
			String accExecutiveName) {

		this.clientId = clientId;
		this.name = name;
		this.code = code;
		this.pan = pan;
		this.status = status;
		this.gstFlag = gstFlag;
		this.gstNo = gstNo;
		this.stateId = stateId;
		this.stateName = stateName;
		this.addressLine1 = addressLine1;
		this.addressLine2 = addressLine2;
		this.city = city;
		this.pincode = pincode;
		this.contactName = contactName;
		this.contactEmail = contactEmail;
		this.contactMobile = contactMobile;
		this.emails = emails;
		this.startDate = startDate;
		this.monthlyCharge = monthlyCharge;
		this.outstanding = outstanding;
//		this.name1 = name1;
//		this.emailId1 = emailId1;
//		this.name2 = name2;
//		this.emailId2 = emailId2;
//		this.name3 = name3;
//		this.emailId3 = emailId3;
		this.userId = userId;
		this.regdate = regdate;
		this.moddate = moddate;
		this.taxFlag = taxFlag;
		this.location = location;
		this.planId = planId;
		this.planName = planName;

		// Additional client details
		this.tan = tan;
		this.lastElection = lastElection;
		this.coopDate = coopDate;
		this.nextElectionDue = nextElectionDue;
		this.societyDate = societyDate;
		this.registrationNo = registrationNo;
		this.noOfMembers = noOfMembers;

		this.crmFlag = crmFlag;
		this.accountsFlag = accountsFlag;
		this.crmTl = crmTl;
		this.crmExecutive = crmExecutive;
		this.accTl = accTl;
		this.accExecutive = accExecutive;

		// Contact 1
		this.contactName1 = contactName1;
		this.contactFlat1 = contactFlat1;
		this.contactMobile1 = contactMobile1;
		this.contactEmail1 = contactEmail1;

		// Contact 2
		this.contactName2 = contactName2;
		this.contactFlat2 = contactFlat2;
		this.contactMobile2 = contactMobile2;
		this.contactEmail2 = contactEmail2;

		// Contact 3
		this.contactName3 = contactName3;
		this.contactFlat3 = contactFlat3;
		this.contactMobile3 = contactMobile3;
		this.contactEmail3 = contactEmail3;

		// Contact 4
		this.contactName4 = contactName4;
		this.contactFlat4 = contactFlat4;
		this.contactMobile4 = contactMobile4;
		this.contactEmail4 = contactEmail4;

		// Contact 5
		this.contactName5 = contactName5;
		this.contactFlat5 = contactFlat5;
		this.contactMobile5 = contactMobile5;
		this.contactEmail5 = contactEmail5;

		// Contact 6
		this.contactName6 = contactName6;
		this.contactFlat6 = contactFlat6;
		this.contactMobile6 = contactMobile6;
		this.contactEmail6 = contactEmail6;

		// Contact 7
		this.contactName7 = contactName7;
		this.contactFlat7 = contactFlat7;
		this.contactMobile7 = contactMobile7;
		this.contactEmail7 = contactEmail7;

		// Contact 8
		this.contactName8 = contactName8;
		this.contactFlat8 = contactFlat8;
		this.contactMobile8 = contactMobile8;
		this.contactEmail8 = contactEmail8;

		// Contact 9
		this.contactName9 = contactName9;
		this.contactFlat9 = contactFlat9;
		this.contactMobile9 = contactMobile9;
		this.contactEmail9 = contactEmail9;

		// Contact 10
		this.contactName10 = contactName10;
		this.contactFlat10 = contactFlat10;
		this.contactMobile10 = contactMobile10;
		this.contactEmail10 = contactEmail10;

		// Contact 11
		this.contactName11 = contactName11;
		this.contactFlat11 = contactFlat11;
		this.contactMobile11 = contactMobile11;
		this.contactEmail11 = contactEmail11;

		// Contact 12
		this.contactName12 = contactName12;
		this.contactFlat12 = contactFlat12;
		this.contactMobile12 = contactMobile12;
		this.contactEmail12 = contactEmail12;

		// Contact 13
		this.contactName13 = contactName13;
		this.contactFlat13 = contactFlat13;
		this.contactMobile13 = contactMobile13;
		this.contactEmail13 = contactEmail13;

		// Contact 14
		this.contactName14 = contactName14;
		this.contactFlat14 = contactFlat14;
		this.contactMobile14 = contactMobile14;
		this.contactEmail14 = contactEmail14;

		// Contact 15
		this.contactName15 = contactName15;
		this.contactFlat15 = contactFlat15;
		this.contactMobile15 = contactMobile15;
		this.contactEmail15 = contactEmail15;

		// Contact 16
		this.contactName16 = contactName16;
		this.contactFlat16 = contactFlat16;
		this.contactMobile16 = contactMobile16;
		this.contactEmail16 = contactEmail16;

		// Contact 17
		this.contactName17 = contactName17;
		this.contactFlat17 = contactFlat17;
		this.contactMobile17 = contactMobile17;
		this.contactEmail17 = contactEmail17;

		// Contact 18
		this.contactName18 = contactName18;
		this.contactFlat18 = contactFlat18;
		this.contactMobile18 = contactMobile18;
		this.contactEmail18 = contactEmail18;

		// Contact 19
		this.contactName19 = contactName19;
		this.contactFlat19 = contactFlat19;
		this.contactMobile19 = contactMobile19;
		this.contactEmail19 = contactEmail19;

		this.crmTlName = crmTlName;
		this.crmExecutiveName = crmExecutiveName;
		this.accTlName = accTlName;
		this.accExecutiveName = accExecutiveName;
	}

	// For recurring
	public ClientDTO(Integer clientId, String name,String code) {
		this.clientId = clientId;
		this.name = name;
		this.code = code;
	}

}
