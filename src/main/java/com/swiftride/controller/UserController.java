package com.swiftride.controller;

import com.swiftride.dto.ApiResponse;
import com.swiftride.dto.UpdateProfileRequest;
import com.swiftride.dto.UserDTO;
import com.swiftride.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Tag(name = "User Profile Controller", description = "Endpoints for managing user accounts and profiles")
public class UserController {

    private final UserService userService;

    @GetMapping("/profile")
    @Operation(summary = "Get user profile", description = "Retrieve current authenticated user's details")
    public ResponseEntity<ApiResponse<UserDTO>> getProfile() {
        UserDTO profile = userService.getProfile();
        return ResponseEntity.ok(ApiResponse.success("Profile retrieved successfully", profile));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update user profile", description = "Update full name, phone number or change password")
    public ResponseEntity<ApiResponse<UserDTO>> updateProfile(@RequestBody UpdateProfileRequest request) {
        UserDTO updated = userService.updateProfile(
                request.getFullName(),
                request.getPhoneNumber(),
                request.getCurrentPassword(),
                request.getNewPassword()
        );
        return ResponseEntity.ok(ApiResponse.success("Profile updated successfully", updated));
    }

    @PostMapping(value = "/profile/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload profile picture", description = "Upload a profile photo for the authenticated user")
    public ResponseEntity<ApiResponse<UserDTO>> uploadImage(@RequestParam("file") MultipartFile file) {
        UserDTO updated = userService.uploadProfileImage(file);
        return ResponseEntity.ok(ApiResponse.success("Profile image uploaded successfully", updated));
    }
}
