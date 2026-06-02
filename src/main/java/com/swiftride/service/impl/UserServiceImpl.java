package com.swiftride.service.impl;

import com.swiftride.dto.UserDTO;
import com.swiftride.entity.User;
import com.swiftride.exception.BadRequestException;
import com.swiftride.exception.ResourceNotFoundException;
import com.swiftride.mapper.EntityDtoMapper;
import com.swiftride.repository.UserRepository;
import com.swiftride.service.UserService;
import com.swiftride.util.AuditLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogger auditLogger;

    @Value("${app.upload.dir}")
    private String uploadDir;

    private User getCurrentAuthenticatedUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        String email;
        if (principal instanceof UserDetails) {
            email = ((UserDetails) principal).getUsername();
        } else {
            email = principal.toString();
        }

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found."));
    }

    @Override
    public UserDTO getProfile() {
        return EntityDtoMapper.toUserDTO(getCurrentAuthenticatedUser());
    }

    @Override
    @Transactional
    public UserDTO updateProfile(String fullName, String phoneNumber, String currentPassword, String newPassword) {
        User user = getCurrentAuthenticatedUser();

        if (StringUtils.hasText(fullName)) {
            user.setFullName(fullName);
        }
        if (StringUtils.hasText(phoneNumber)) {
            user.setPhoneNumber(phoneNumber);
        }

        // Handle password change if specified
        if (StringUtils.hasText(currentPassword) && StringUtils.hasText(newPassword)) {
            if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
                throw new BadRequestException("Current password does not match.");
            }
            if (newPassword.length() < 6) {
                throw new BadRequestException("New password must be at least 6 characters.");
            }
            user.setPassword(passwordEncoder.encode(newPassword));
        }

        User updatedUser = userRepository.save(user);
        auditLogger.log("UPDATE_PROFILE", user.getEmail(), "Updated profile details");
        return EntityDtoMapper.toUserDTO(updatedUser);
    }

    @Override
    @Transactional
    public UserDTO uploadProfileImage(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BadRequestException("Uploaded file is empty.");
        }

        User user = getCurrentAuthenticatedUser();
        try {
            // Ensure directories exist
            String subDir = "profiles";
            Path uploadPath = Paths.get(uploadDir, subDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            // Generate clean unique file name
            String originalFileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
            String fileExtension = "";
            int lastDot = originalFileName.lastIndexOf('.');
            if (lastDot != -1) {
                fileExtension = originalFileName.substring(lastDot);
            }
            String newFileName = "user_" + user.getId() + "_" + UUID.randomUUID() + fileExtension;
            Path targetLocation = uploadPath.resolve(newFileName);

            // Copy file to directory
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

            // Set file path in database: "/uploads/profiles/filename.ext"
            String profileImageUrl = "/uploads/" + subDir + "/" + newFileName;
            user.setProfileImage(profileImageUrl);
            User updatedUser = userRepository.save(user);

            auditLogger.log("UPLOAD_PROFILE_IMAGE", user.getEmail(), "Uploaded new profile image: " + profileImageUrl);
            return EntityDtoMapper.toUserDTO(updatedUser);
        } catch (IOException ex) {
            throw new BadRequestException("Could not store file. Please try again! Error: " + ex.getMessage());
        }
    }
}
