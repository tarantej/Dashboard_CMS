package com.dashboard.controller;

import java.io.IOException;

import com.dashboard.DashboardUsers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import java.sql.Timestamp;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import com.dashboard.repository.UserRepository;

import com.dashboard.service.RolePermissionService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import java.util.Map;

import com.dashboard.Project;
import com.dashboard.repository.ProjectRepository;
import com.dashboard.rbac.ProjectMembershipRepository;

@Controller
public class UserSettingController
{

    public record UserAccessRequest(
            Integer userId,
            Map<String, String> overrides
    ) {}

    public record RoleAccessRequest(
            String role,
            Map<String, Boolean> permissions
    ) {}

    public record PermissionView(
            String permissionKey,
            String moduleName,
            String action,
            String description
    ) {}

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private RolePermissionService rolePermissionService;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectMembershipRepository projectMembershipRepository;


    @GetMapping("/profile")
    public String UserProfile(Authentication authentication, Model model)
    {

//        System.out.println("================================");
//        System.out.println("Authentication Name : "
//                + authentication.getName());
//
//        System.out.println("Principal Class : "
//                + authentication.getPrincipal().getClass());
//
//        System.out.println("Principal : "
//                + authentication.getPrincipal());
//
//        System.out.println("================================");

        DashboardUsers user = userRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        //  Get Session Username
        model.addAttribute("username", authentication.getName());

        //  Get profile details

        model.addAttribute("first_name", user.getFirstName());
        model.addAttribute("last_name", user.getLastName());
        model.addAttribute("email", user.getEmail());
        model.addAttribute("user_role", user.getUserRole());

        model.addAttribute("phone_number", user.getPhoneNumber());
        model.addAttribute("bio", user.getUserBio());

        model.addAttribute("city", user.getUserCity());
        model.addAttribute("country", user.getUserCountry());

        model.addAttribute("profile_picture", user.getProfilePicture());
        model.addAttribute("oauth_provider", user.getOauthProvider());
        model.addAttribute("oauth_picture", user.getOauthPicture());

        model.addAttribute("created_at", user.getCreatedAt());
        model.addAttribute("updated_at", user.getUpdatedAt());





        //  Breadcrumbs

        model.addAttribute("pageTitle", "Profile");

        return "Dashboard/User/profile";
    }

    @PostMapping("/profile")
    public String UserUpdateProfile(
            Authentication authentication,
            @RequestParam("profilePicture") MultipartFile file)
            throws IOException {

        if (file.isEmpty()) {
            return "redirect:/profile";
        }

        DashboardUsers user = userRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String filename =
                System.currentTimeMillis() + "_"
                        + file.getOriginalFilename();

        Path uploadPath = Paths.get(
                "src/main/resources/static/uploads/profile");

        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        Files.copy(
                file.getInputStream(),
                uploadPath.resolve(filename),
                StandardCopyOption.REPLACE_EXISTING);

        user.setProfilePicture(filename);
        userRepository.save(user);

        return "redirect:/profile";
    }

    @GetMapping("/account-settings")
    public String UserAccountSettings(
            Authentication authentication,
            @RequestParam(defaultValue = "account") String section,
            Model model) {

        DashboardUsers user = userRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("username", authentication.getName());

        // Account Information
        model.addAttribute("first_name", user.getFirstName());
        model.addAttribute("last_name", user.getLastName());
        model.addAttribute("email", user.getEmail());
        model.addAttribute("phone_number", user.getPhoneNumber());
        model.addAttribute("bio", user.getUserBio());

        // Location Information
        model.addAttribute("city", user.getUserCity());
        model.addAttribute("country", user.getUserCountry());

        // Determine selected section
        String sectionTitle = switch (section) {
            case "security" -> "Security";
            case "notifications" -> "Notifications";
            case "danger-zone" -> "Danger Zone";
            default -> {
                section = "account";
                yield "Account";
            }
        };

        model.addAttribute("activeSection", section);
        model.addAttribute(
                "pageTitle",
                "Account Settings / " + sectionTitle
        );

        return "Dashboard/User/account-settings";
    }

    @PostMapping("/account-settings")
    public String UserUpdateAccountSettings(
            Authentication authentication,
            @RequestParam("firstName") String firstName,
            @RequestParam("lastName") String lastName,
            @RequestParam("email") String email,
            @RequestParam("phoneNumber") String phoneNumber,
            @RequestParam("bio") String bio,
            @RequestParam("city") String city,
            @RequestParam("country") String country,
            RedirectAttributes redirectAttributes) {

        // Retrieve authenticated user
        DashboardUsers user = userRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Trim submitted values
        firstName = firstName.trim();
        lastName = lastName.trim();
        email = email.trim().toLowerCase();

        // Validate required fields
        if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "First name, last name and email are required.");

            return "redirect:/account-settings";
        }

        // Validate email format
        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Please enter a valid email address.");

            return "redirect:/account-settings";
        }

        // Check whether another user already uses this email
        var existingEmail = userRepository.findByEmail(email);

        if (existingEmail.isPresent()
                && !existingEmail.get().getUserId().equals(user.getUserId())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "This email address is already registered.");

            return "redirect:/account-settings";
        }

        // Update account information
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email);
        user.setPhoneNumber(phoneNumber.trim());
        user.setUserBio(bio.trim());
        user.setUserCity(city.trim());
        user.setUserCountry(country.trim());

        // Update timestamp
        user.setUpdatedAt(new Timestamp(System.currentTimeMillis()));

        // Save changes
        userRepository.save(user);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Your account information has been updated successfully.");

        return "redirect:/account-settings?section=account";

    }

    @PostMapping("/account-settings/change-password")
    public String changePassword(
            Authentication authentication,
            @RequestParam("currentPassword") String currentPassword,
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            RedirectAttributes redirectAttributes) {

        DashboardUsers user = userRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Check whether the account has a locally stored password
        if (user.getPassword() == null || user.getPassword().isBlank()) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "This account does not have a local password.");

            return "redirect:/account-settings?section=security";
        }

        // Verify current password
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Your current password is incorrect.");

            return "redirect:/account-settings?section=security";
        }

        // Validate new password length
        if (newPassword.length() < 8) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Your new password must contain at least 8 characters.");

            return "redirect:/account-settings?section=security";
        }

        // Ensure new password is different
        if (passwordEncoder.matches(newPassword, user.getPassword())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Your new password must be different from your current password.");

            return "redirect:/account-settings?section=security";
        }

        // Confirm new password
        if (!newPassword.equals(confirmPassword)) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "New password and confirmation do not match.");

            return "redirect:/account-settings";
        }

        // Encode and save new password
        user.setPassword(passwordEncoder.encode(newPassword));

        userRepository.save(user);

        redirectAttributes.addFlashAttribute(
                "passwordSuccessMessage",
                "Your password has been updated successfully.");

        return "redirect:/account-settings";
    }

    @GetMapping("/system-settings")
    public String UserSystemSettings(
            Authentication authentication,
            @RequestParam(defaultValue = "site-settings") String section,
            @RequestParam(defaultValue = "PROJECT_MANAGER") String selectedRole,
            @RequestParam(required = false) Integer selectedUserId,
            @RequestParam(required = false) Integer selectedProjectId,
            Model model) {

        model.addAttribute("username", authentication.getName());

        String sectionTitle = switch (section) {

            case "software-information" -> "Software Information";
            case "email" -> "Email";
            case "localization" -> "Localization";

            case "maintenance" -> "Maintenance";
            case "database-backups" -> "Database & Backups";
            case "system-health" -> "System Health";

            case "access-control" -> "Access Control";
            case "activity-logs" -> "Activity Logs";
            case "account-security" -> "Account & Security";

            default -> {
                section = "site-settings";
                yield "Site Settings";
            }
        };

        model.addAttribute("activeSection", section);

        // Project Access: load database-backed projects
        if ("access-control".equals(section)) {

            var projects = projectRepository.findAllByOrderByDisplayOrderAsc();

            model.addAttribute("projects", projects);

            Integer activeProjectId = selectedProjectId;

            if (activeProjectId == null && !projects.isEmpty()) {
                activeProjectId = projects.get(0).getProjectId();
            }

            model.addAttribute("selectedProjectId", activeProjectId);

            Project selectedProject = null;

            if (activeProjectId != null) {
                selectedProject = projectRepository.findById(activeProjectId)
                        .orElse(null);
            }

            model.addAttribute(
                    "projectMemberships",
                    selectedProject != null
                            ? projectMembershipRepository.findByProject(selectedProject)
                            : java.util.List.of()
            );
        }

        // Access Control: load database-backed RBAC information
        if ("access-control".equals(section)) {

            var roles = rolePermissionService.getAllRoles();

            // Validate selected role against the database
            final String requestedRole = selectedRole;

            boolean roleExists = roles.stream()
                    .anyMatch(r -> r.getRole().equals(requestedRole));

            if (!roleExists) {
                selectedRole = "PROJECT_MANAGER";
            }

            model.addAttribute("roles", roles);

            model.addAttribute(
                    "users",
                    rolePermissionService.getAllUsers()
            );

            model.addAttribute(
                    "permissionCatalogue",
                    rolePermissionService.getAllPermissions()
                            .stream()
                            .map(permission -> Map.of(
                                    "permissionKey", permission.getPermissionKey(),
                                    "moduleName", permission.getModuleName(),
                                    "action", permission.getAction().name(),
                                    "description", permission.getDescription() == null
                                            ? ""
                                            : permission.getDescription()
                            ))
                            .toList()
            );

            model.addAttribute("selectedRole", selectedRole);

            model.addAttribute(
                    "rolePermissions",
                    rolePermissionService.getRolePermissions(selectedRole)
            );

            if (selectedUserId != null) {

                DashboardUsers selectedUser = userRepository.findById(selectedUserId)
                        .orElse(null);

                if (selectedUser != null) {
                    model.addAttribute("selectedUser", selectedUser);

                    model.addAttribute(
                            "userRolePermissions",
                            rolePermissionService.getRolePermissions(
                                    selectedUser.getUserRole()
                            )
                    );

                    var userOverrideEffects = new java.util.HashMap<String, String>();

                    rolePermissionService.getUserOverrides(selectedUserId)
                            .forEach(override -> userOverrideEffects.put(
                                    override.getPermission().getPermissionKey(),
                                    override.getEffect().name()
                            ));

                    model.addAttribute("userOverrideEffects", userOverrideEffects);
                }
            }
        }

        model.addAttribute(
                "pageTitle",
                "System Settings / " + sectionTitle
        );

        return "Dashboard/User/system-settings";
    }

    @PostMapping("/system-settings/role-access")
    @ResponseBody
    public ResponseEntity<Map<String, String>> saveRoleAccess(
            Authentication authentication,
            @RequestBody RoleAccessRequest request) {

        if (request == null
                || request.role() == null
                || request.permissions() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid role access request."));
        }

        DashboardUsers actor = userRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String actorRole = actor.getUserRole();
        String targetRole = request.role();

        boolean isSuperAdmin = "SUPER_ADMIN".equals(actorRole);
        boolean isAdministrator = "ADMINISTRATOR".equals(actorRole);

        if (!isSuperAdmin && !isAdministrator) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Access denied."));
        }

        if ("SUPER_ADMIN".equals(targetRole)) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Super Admin permissions cannot be modified."));
        }

        if ("ADMINISTRATOR".equals(targetRole) && !isSuperAdmin) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Only Super Admin can modify Administrator permissions."));
        }

        rolePermissionService.saveRolePermissions(
                targetRole,
                request.permissions()
        );

        return ResponseEntity.ok(
                Map.of("message", "Role permissions saved successfully.")
        );
    }

    @PostMapping("/system-settings/user-access")
    @ResponseBody
    public ResponseEntity<Map<String, String>> saveUserAccess(
            Authentication authentication,
            @RequestBody UserAccessRequest request) {


        if (request == null
                || request.userId() == null
                || request.overrides() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid user access request."));
        }

        DashboardUsers actor = userRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        DashboardUsers target = userRepository
                .findById(request.userId())
                .orElseThrow(() -> new IllegalArgumentException("Target user not found"));

        String actorRole = actor.getUserRole();
        String targetRole = target.getUserRole();

        boolean isSuperAdmin = "SUPER_ADMIN".equals(actorRole);
        boolean isAdministrator = "ADMINISTRATOR".equals(actorRole);

        if (!isSuperAdmin && !isAdministrator) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Access denied."));
        }

        if ("SUPER_ADMIN".equals(targetRole)) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Super Admin permissions cannot be modified."));
        }

        if ("ADMINISTRATOR".equals(targetRole) && !isSuperAdmin) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Only Super Admin can modify Administrator permissions."));
        }

        rolePermissionService.saveUserOverrides(
                request.userId(),
                request.overrides()
        );

        return ResponseEntity.ok(
                Map.of("message", "User access permissions saved successfully.")
        );
    }

    @GetMapping("/activity-log")
    public String UserActivityLog(Authentication authentication, Model model)
    {
        //  Get Session Username
        model.addAttribute(
                "username",
                authentication.getName()
        );

        //  Breadcrumbs

        model.addAttribute("pageTitle", "Activity Log");

        return "Dashboard/User/activity-log";
    }

    @GetMapping("/notifications")
    public String UserNotifications(Authentication authentication, Model model)
    {
        //  Get Session Username
        model.addAttribute(
                "username",
                authentication.getName()
        );

        //  Breadcrumbs

        model.addAttribute("pageTitle", "Notifications");

        return "Dashboard/User/notifications";
    }

    @GetMapping("/messages")
    public String UserMessages(Authentication authentication, Model model)
    {
        //  Get Session Username
        model.addAttribute(
                "username",
                authentication.getName()
        );

        //  Breadcrumbs

        model.addAttribute("pageTitle", "Messages");

        return "Dashboard/User/messages";
    }

}