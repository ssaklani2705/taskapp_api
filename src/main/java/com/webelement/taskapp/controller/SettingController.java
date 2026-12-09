package com.webelement.taskapp.controller;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.webelement.taskapp.entity.SettingEntity;
import com.webelement.taskapp.service.SettingService;

@RestController
@RequestMapping("/admin/setting")
public class SettingController {

    @Autowired
    private SettingService settingService;

    @GetMapping("/list")
    public ResponseEntity<?> list() {
        return settingService.list();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        return settingService.getById(id);
    }

    // settingId null = Add, settingId > 0 = Update
    @PostMapping("/save")
    public ResponseEntity<?> save(
            @RequestBody SettingEntity setting,
            @RequestParam Integer userId,
            HttpServletRequest httpRequest) {

        return settingService.save(setting, userId, httpRequest);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(
            @PathVariable Integer id,
            @RequestParam Integer userId,
            HttpServletRequest httpRequest) {

        return settingService.delete(id, userId, httpRequest);
    }
}