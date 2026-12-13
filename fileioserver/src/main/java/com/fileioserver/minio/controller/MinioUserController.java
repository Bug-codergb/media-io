package com.fileioserver.minio.controller;

import com.fileioserver.common.result.Result;
import com.fileioserver.minio.dto.MinioUserInfo;
import com.fileioserver.minio.service.MinioConsoleUserService;

import io.minio.admin.UserInfo;

import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/minio/user")
public class MinioUserController {

    private final MinioConsoleUserService userService;

    public MinioUserController(MinioConsoleUserService userService) {
        this.userService = userService;
    }

    /** 列出用户 GET /minio/console/user */
    @GetMapping
    public Result<List<UserInfo>> listUsers() {
        Map<String, UserInfo> users = userService.listAllUsers();
        List<UserInfo> userList = new ArrayList<>();
        for (String key : users.keySet()) {
            UserInfo val = users.get(key);
            userList.add(val);
        }
        return Result.success(userList);
    }

    @PostMapping
    public Result<Map<String, Object>> createUser(@RequestBody MinioUserInfo userInfo) {

        userService.createUser(userInfo.getAccessKey(), userInfo.getSecretKey());

        return Result.success(null);
    }

    @DeleteMapping("/{username}")
    public Result<Map<String, Object>> deleteUser(@PathVariable String username) {
        userService.deleteUser(username);
        return Result.success(null);
    }

}