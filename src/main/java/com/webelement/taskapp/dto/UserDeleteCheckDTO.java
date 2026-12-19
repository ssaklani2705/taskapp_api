package com.webelement.taskapp.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDeleteCheckDTO {
	private boolean canDelete = true;
	private long clientCount;
	private long openTaskCount;
	private List<UserOption> otherUsers = new ArrayList<>(); // same designation, same reporting person
	private List<UserOption> reportees = new ArrayList<>();  // TL only

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	public static class UserOption {
		private Integer userId;
		private String name;
	}
}
