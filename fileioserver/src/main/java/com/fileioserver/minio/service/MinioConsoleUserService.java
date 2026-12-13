package com.fileioserver.minio.service;

import com.fileioserver.minio.config.MinioProperties;

import io.minio.admin.MinioAdminClient;
import io.minio.admin.Status;
import io.minio.admin.UserInfo;
import io.minio.errors.MinioException;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class MinioConsoleUserService {

        private final MinioAdminClient adminClient;

        /**
         * 列出所有用户
         */
        public Map<String, UserInfo> listAllUsers() {
                try {

                        return adminClient.listUsers();
                } catch (MinioException e) {

                }
                return null;
        }

        /**
         * 创建用户
         */
        public void createUser(String username, String password) {
                try {
                        adminClient.addUser(username, Status.ENABLED, password, null, null);
                } catch (MinioException e) {
                        throw new RuntimeException("创建用户失败: " + e.getMessage(), e);
                }

        }

        public void deleteUser(String username) {
                try {
                        adminClient.deleteUser(username);
                } catch (MinioException e) {
                        throw new RuntimeException("删除用户失败: " + e.getMessage(), e);
                }
        }
}