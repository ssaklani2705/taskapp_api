package com.webelement.taskapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ClientOutstandingDTO {
	private Integer clientId;
	private String societyName;
	private Double outstanding;
	private Integer noOfMembers;
	private String clientCode;
}
