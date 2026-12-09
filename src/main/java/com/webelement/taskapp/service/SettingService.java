package com.webelement.taskapp.service;

import java.sql.Timestamp;
import java.util.Optional;
import java.util.regex.Pattern;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.webelement.taskapp.common.CommonFunction;
import com.webelement.taskapp.common.ResponseApi;
import com.webelement.taskapp.entity.SettingEntity;
import com.webelement.taskapp.repo.SettingRepository;

@Service
public class SettingService {

    public static final int HISTORY_MODULE_ID = 25;

    private static final short STATUS_ACTIVE = 1;
    private static final short STATUS_INACTIVE = 2;
    private static final short STATUS_DELETED = 3;

    private static final int MAX_AMOUNT = 999999;
    private static final int MAX_EMAIL_LENGTH = 5000;

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$"
    );

    @Autowired
    private SettingRepository settingRepository;

    @Autowired
    private CommonFunction commonFunction;

    // ===================== LIST =====================

    public ResponseEntity<?> list() {

        return ResponseEntity.ok(
            new ResponseApi<>(
                true,
                "Success",
                settingRepository.findByStatusNotOrderBySettingIdAsc(STATUS_DELETED)
            )
        );
    }

    // ===================== GET BY ID =====================

    public ResponseEntity<?> getById(Integer id) {

        Optional<SettingEntity> opt = findActiveRecord(id);

        if (opt.isEmpty()) {
            return bad("Setting not found");
        }

        return ResponseEntity.ok(
            new ResponseApi<>(true, "Success", opt.get())
        );
    }

    // ===================== ADD / UPDATE =====================

    public synchronized ResponseEntity<?> save(
            SettingEntity input,
            Integer userId,
            HttpServletRequest request) {

        if (input == null) {
            return bad("Setting details are required");
        }

        // Validate amounts
        Integer[] amounts = {
            input.getAmount1(),
            input.getAmount2(),
            input.getAmount3(),
            input.getAmount4()
        };

        for (int i = 0; i < amounts.length; i++) {

            if (amounts[i] == null
                    || amounts[i] < 0
                    || amounts[i] > MAX_AMOUNT) {

                return bad(
                    "Amount " + (i + 1)
                    + " must be between 0 and " + MAX_AMOUNT
                );
            }
        }

        // Validate email IDs
        String emailIds = input.getEmailIds();

        if (emailIds == null || emailIds.trim().isEmpty()) {
            return bad("At least one email ID is required");
        }

        emailIds = emailIds.trim();

        if (emailIds.length() > MAX_EMAIL_LENGTH) {
            return bad("Email IDs cannot exceed 5000 characters");
        }

        String[] emails = emailIds.split(",", -1);

        StringBuilder validEmails = new StringBuilder();

        for (String email : emails) {

            email = email.trim();

            if (email.isEmpty()) {
                return bad("Please remove empty email entries");
            }

            if (!EMAIL_PATTERN.matcher(email).matches()) {
                return bad("Invalid email address: " + email);
            }

            if (validEmails.length() > 0) {
                validEmails.append(",");
            }

            validEmails.append(email);
        }

        emailIds = validEmails.toString();

        boolean isEdit = input.getSettingId() != null
                && input.getSettingId() > 0;

        Timestamp now = new Timestamp(System.currentTimeMillis());

        SettingEntity entity;

        if (isEdit) {

            Optional<SettingEntity> opt =
                    findActiveRecord(input.getSettingId());

            if (opt.isEmpty()) {
                return bad("Setting not found");
            }

            Short status = input.getStatus();

            if (status == null
                    || (status != STATUS_ACTIVE
                    && status != STATUS_INACTIVE)) {

                return bad("Invalid status");
            }

            entity = opt.get();
            entity.setStatus(status);

        } else {

            if (settingRepository.existsByStatusNot(STATUS_DELETED)) {
                return bad(
                    "Setting already exists. Please edit the existing record."
                );
            }

            entity = new SettingEntity();
            entity.setStatus(STATUS_ACTIVE);
            entity.setRegdate(now);
        }

        // Set amount fields
        entity.setAmount1(input.getAmount1());
        entity.setAmount2(input.getAmount2());
        entity.setAmount3(input.getAmount3());
        entity.setAmount4(input.getAmount4());

        // Set email IDs
        entity.setEmailIds(emailIds);

        entity.setModdate(now);

        SettingEntity saved = settingRepository.save(entity);

        addHistory(
            userId,
            saved.getSettingId(),
            isEdit ? "Setting Updated" : "Setting Added",
            request
        );

        return ResponseEntity.ok(
            new ResponseApi<>(
                true,
                isEdit
                    ? "Setting updated successfully"
                    : "Setting added successfully",
                saved.getSettingId()
            )
        );
    }

    // ===================== DELETE (SOFT) =====================

    public ResponseEntity<?> delete(
            Integer id,
            Integer userId,
            HttpServletRequest request) {

        Optional<SettingEntity> opt = findActiveRecord(id);

        if (opt.isEmpty()) {
            return bad("Setting not found");
        }

        SettingEntity entity = opt.get();

        entity.setStatus(STATUS_DELETED);
        entity.setModdate(
            new Timestamp(System.currentTimeMillis())
        );

        settingRepository.save(entity);

        addHistory(
            userId,
            id,
            "Setting Deleted",
            request
        );

        return ResponseEntity.ok(
            new ResponseApi<>(
                true,
                "Setting deleted successfully",
                id
            )
        );
    }

    // ===================== HELPERS =====================

    private Optional<SettingEntity> findActiveRecord(Integer id) {

        return settingRepository.findById(id)
                .filter(s ->
                    s.getStatus() == null
                    || s.getStatus() != STATUS_DELETED
                );
    }

    private void addHistory(
            Integer userId,
            Integer recordId,
            String action,
            HttpServletRequest request) {

        try {

            commonFunction.createHistoryAccess(
                userId,
                commonFunction.resolveClientIp(request),
                commonFunction.getLocalIp(),
                action,
                HISTORY_MODULE_ID,
                recordId,
                -1
            );

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private ResponseEntity<?> bad(String message) {

        return ResponseEntity.badRequest().body(
            new ResponseApi<>(
                false,
                message,
                "Invalid"
            )
        );
    }
}