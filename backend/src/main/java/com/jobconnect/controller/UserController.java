package com.jobconnect.controller;

import com.jobconnect.dto.ApiResponse;
import com.jobconnect.dto.UserDtos.*;
import com.jobconnect.security.SecurityUtils;
import com.jobconnect.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getMe() {
        return ResponseEntity.ok(ApiResponse.ok(userService.getProfile(SecurityUtils.getCurrentUserId())));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> updateMe(@Valid @RequestBody UpdateProfileRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", userService.updateProfile(SecurityUtils.getCurrentUserId(), req)));
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        userService.changePassword(SecurityUtils.getCurrentUserId(), req);
        return ResponseEntity.ok(ApiResponse.okMessage("Password changed. Please sign in again on other devices."));
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserResponse>> uploadAvatar(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.ok("Avatar updated", userService.uploadAvatar(SecurityUtils.getCurrentUserId(), file)));
    }

    @GetMapping("/me/avatar")
    public ResponseEntity<byte[]> getAvatar() {
        byte[] data = userService.loadAvatar(SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).body(data);
    }

    @PutMapping("/me/company")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<CompanyResponse>> upsertCompany(@Valid @RequestBody CompanyRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Company profile saved", userService.upsertCompany(SecurityUtils.getCurrentUserId(), req)));
    }
}
