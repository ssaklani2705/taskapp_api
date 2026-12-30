package com.webelement.taskapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClientDashboardDTO {

	private Integer clientId;
	private String clientName;
	private String clientCode;
}
