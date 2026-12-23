package com.webelement.taskapp.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ClientSummaryDTO {
	private long totalClients;
	private long totalMembers;
	private double totalOutstanding;
	private String electionMonth; // e.g. "January 2027"
	private List<ElectionDueDTO> elections;
	private List<ClientOutstandingDTO> outstandingList;
//	private Integer clientCode;
}