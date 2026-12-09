package com.webelement.taskapp.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class SubordinateIds {
	private Integer loginType = 4;
	private List<Integer> dids = new ArrayList<>();  // directors
	private List<Integer> tlids = new ArrayList<>(); // team leaders
	private List<Integer> eids = new ArrayList<>();  // employees
}