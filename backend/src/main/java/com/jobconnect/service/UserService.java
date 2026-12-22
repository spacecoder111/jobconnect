package com.jobconnect.service;

import com.jobconnect.dto.UserDtos.*;
import com.jobconnect.entity.Company;
import com.jobconnect.entity.Enums.Role;
import com.jobconnect.entity.User;
import com.jobconnect.exception.ApiException;
import com.jobconnect.repository.CompanyRepository;
import com.jobconnect.repository.RefreshTokenRepository;
import com.jobconnect.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;

@Service
public class UserService {

    private static final long MAX_AVATAR_BYTES = 2L * 1024L * 1024L;
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final StorageService storageService;
    private final UserMapper userMapper;

    public UserService(
            UserRepository userRepository,
            CompanyRepository companyRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            StorageService storageService,
            UserMapper userMapper
    ) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.storageService = storageService;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        Company company = user.getRole() == Role.RECRUITER
                ? companyRepository.findByRecruiterId(userId).orElse(null) : null;
        return userMapper.toUserResponse(user, company);
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        user.setFullName(req.fullName().trim());
        user.setPhone(blankToNull(req.phone()));
        user.setLocation(blankToNull(req.location()));
        user.setHeadline(blankToNull(req.headline()));
        user.setBio(blankToNull(req.bio()));
        user.setExperienceYears(req.experienceYears());
        user.setSkillsCsv(blankToNull(req.skillsCsv()));
        user.setLinkedinUrl(blankToNull(req.linkedinUrl()));
        user.setGithubUrl(blankToNull(req.githubUrl()));
        user.setPortfolioUrl(blankToNull(req.portfolioUrl()));
        user = userRepository.save(user);

        Company company = user.getRole() == Role.RECRUITER
                ? companyRepository.findByRecruiterId(userId).orElse(null) : null;
        return userMapper.toUserResponse(user, company);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        if (user.getPasswordHash() != null && !passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUser(user);
    }

    @Transactional
    public UserResponse uploadAvatar(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Please choose an image file");
        }
        if (file.getSize() > MAX_AVATAR_BYTES) {
            throw ApiException.badRequest("Avatar image must be 2 MB or smaller");
        }
        String ct = file.getContentType();
        if (ct == null || !ALLOWED_IMAGE_TYPES.contains(ct.toLowerCase())) {
            throw ApiException.badRequest("Only JPG, PNG, or WEBP images are allowed");
        }
        String ext = switch (ct.toLowerCase()) {
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> "jpg";
        };
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw ApiException.badRequest("Failed to read uploaded image");
        }
        if (user.getAvatarPath() != null) {
            storageService.delete(user.getAvatarPath());
        }
        String key = storageService.store(bytes, "avatars", ext, ct);
        user.setAvatarPath(key);
        userRepository.save(user);
        Company company = user.getRole() == Role.RECRUITER
                ? companyRepository.findByRecruiterId(userId).orElse(null) : null;
        return userMapper.toUserResponse(user, company);
    }

    @Transactional(readOnly = true)
    public byte[] loadAvatar(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        if (user.getAvatarPath() == null) {
            throw ApiException.notFound("No avatar uploaded");
        }
        return storageService.load(user.getAvatarPath());
    }

    @Transactional
    public CompanyResponse upsertCompany(Long recruiterId, CompanyRequest req) {
        User recruiter = userRepository.findById(recruiterId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        Company company = companyRepository.findByRecruiterId(recruiterId).orElseGet(() -> {
            Company c = new Company();
            c.setRecruiter(recruiter);
            c.setVerified(false);
            return c;
        });
        company.setName(req.name().trim());
        company.setWebsite(blankToNull(req.website()));
        company.setIndustry(blankToNull(req.industry()));
        company.setCompanySize(blankToNull(req.companySize()));
        company.setLocation(blankToNull(req.location()));
        company.setDescription(blankToNull(req.description()));
        return userMapper.toCompanyResponse(companyRepository.save(company));
    }

    private String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
