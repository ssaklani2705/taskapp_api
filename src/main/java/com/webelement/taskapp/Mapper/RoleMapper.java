package com.webelement.taskapp.Mapper;

import java.sql.Timestamp;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.dto.ModulePermissionDTO;
import com.webelement.taskapp.dto.RoleRequest;
import com.webelement.taskapp.entity.PermissionEntity;
import com.webelement.taskapp.entity.RoleEntity;
import com.webelement.taskapp.entity.TransactionEntity;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class RoleMapper {
	
	private final CommonFunction commonFunction;

	public RoleEntity toEntity(RoleRequest request) {
		Timestamp now = new Timestamp(System.currentTimeMillis());
		return RoleEntity.builder().name(request.getName())
				.sequence(request.getSequence())
				.admin(toYesNo(request.getAdmin()))
				.status(request.getStatus() != null ? request.getStatus() : 1).regdate(now).moddate(now).build();
	}

	public RoleEntity updateEntity(RoleEntity existing, RoleRequest request) {
		return existing.toBuilder().name(request.getName())
				.sequence(request.getSequence())
				.admin(toYesNo(request.getAdmin()))
				.status(request.getStatus() != null ? request.getStatus() : existing.getStatus())
				.moddate(new Timestamp(System.currentTimeMillis())).build();
	}

	
	public PermissionEntity toPermissionEntity(Integer roleId, ModulePermissionDTO m) {
		return PermissionEntity.builder().roleId(roleId).moduleId(m.getModuleId()).add(toYesNo(m.getAddPer()))
				.edit(toYesNo(m.getEditPer())).delete(toYesNo(m.getDeletePer())).approve(toYesNo(m.getApprovePer()))
				.adminApprove(toYesNo(m.getAdminApprovePer())).view(toYesNo(m.getViewPer()))
				.exportExcel(toYesNo(m.getExportExcel())).build();
	}

	public boolean hasAnyPermission(ModulePermissionDTO m) {
		return "Y".equalsIgnoreCase(m.getViewPer()) || "Y".equalsIgnoreCase(m.getAddPer())
				|| "Y".equalsIgnoreCase(m.getEditPer()) || "Y".equalsIgnoreCase(m.getDeletePer())
				|| "Y".equalsIgnoreCase(m.getApprovePer()) || "Y".equalsIgnoreCase(m.getAdminApprovePer())
				|| "Y".equalsIgnoreCase(m.getExportExcel());
	}

	private String toYesNo(String value) {
		return "Y".equalsIgnoreCase(value) ? "Y" : "N";
	}

	private String formatName(String raw) {
		if (raw == null || raw.trim().isEmpty())
			return "";
		return Arrays.stream(raw.trim().split("\\s+"))
				.map(w -> w.substring(0, 1).toUpperCase() + w.substring(1).toLowerCase())
				.collect(Collectors.joining(" "));
	}

	public RoleRequest toRequest(RoleEntity e) {
		return RoleRequest.builder().roleId(e.getRoleId()).sequence(e.getSequence()).name(e.getName()).admin(e.getAdmin()).status(e.getStatus())
				.build();
	}

	public RoleRequest toRequestWithModules(RoleEntity e) {
		  List<TransactionEntity> history =
		            commonFunction.getTransactionLogs(23, e.getRoleId());
		return RoleRequest.builder().roleId(e.getRoleId()).name(e.getName())
				.sequence(e.getSequence())
				.admin(e.getAdmin()).status(e.getStatus())
				.module(e.getPermissions().stream().map(this::toModuleDto).collect(Collectors.toList())).transactionHistory(history).build();
	}

	public ModulePermissionDTO toModuleDto(PermissionEntity p) {
		return ModulePermissionDTO.builder().moduleId(p.getModuleId()).addPer(p.getAdd()).editPer(p.getEdit())
				.deletePer(p.getDelete()).approvePer(p.getApprove()).adminApprovePer(p.getAdminApprove())
				.viewPer(p.getView()).exportExcel(p.getExportExcel()).build();
	}
}