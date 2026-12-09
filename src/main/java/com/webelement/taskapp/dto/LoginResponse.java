package com.webelement.taskapp.dto;

import java.util.List;

import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Data
@Getter
@Setter
@NoArgsConstructor
@ToString
public class LoginResponse {
	private String token;
	private int userId;
	private String username;
	private String refreshToken;
	private int sessionId;
	private String isAdmin;
	private String designationName;
	private List<ModulePermissionDTO> modules;
	private String emailId;
	private Integer roleId;
	private int designationId;
	private Integer serviceId;
	private SubordinateIds subordinates = new SubordinateIds();

	public LoginResponse(String token, int userId, String username, Integer sessionId, String isAdmin,
			String designationName, List<ModulePermissionDTO> modules, String emailId, Integer roleId,Integer designationId,Integer serviceId) {
		this.token = token;
		this.userId = userId;
		this.username = username;
		this.sessionId = sessionId != null ? sessionId : 0;
		this.isAdmin = isAdmin;
		this.designationName = designationName;
		this.modules = modules;
		this.emailId = emailId;
		this.roleId = roleId;
		this.designationId = designationId;
		this.serviceId = serviceId;
	}
}