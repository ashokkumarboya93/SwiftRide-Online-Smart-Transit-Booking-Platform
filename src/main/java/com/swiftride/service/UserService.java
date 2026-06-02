package com.swiftride.service;

import com.swiftride.dto.UserDTO;
import org.springframework.web.multipart.MultipartFile;

public interface UserService {
    UserDTO getProfile();
    UserDTO updateProfile(String fullName, String phoneNumber, String currentPassword, String newPassword);
    UserDTO uploadProfileImage(MultipartFile file);
}
