package com.dashboard.controller;

import com.dashboard.DashboardUsers;
import com.dashboard.repository.UserRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.dashboard.rbac.PermissionEvaluator;

@ControllerAdvice(annotations = Controller.class)
public class GlobalModelAttributes
{
    private final UserRepository userRepository;

    private final PermissionEvaluator permissionEvaluator;

    public GlobalModelAttributes(UserRepository userRepository,
                                 PermissionEvaluator permissionEvaluator) {
        this.userRepository = userRepository;
        this.permissionEvaluator = permissionEvaluator;
    }

    @ModelAttribute
    public void addUserAttributes(Model model) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getPrincipal().equals("anonymousUser")) {
            return;
        }

        DashboardUsers user;

        if (authentication.getPrincipal() instanceof OAuth2User oauthUser) {

            String email = oauthUser.getAttribute("email");

            user = userRepository.findByEmail(email).orElse(null);

        } else {

            user = userRepository.findByUsername(authentication.getName())
                    .orElse(null);
        }

        if (user != null) {
            model.addAttribute("first_name", user.getFirstName());
            model.addAttribute("profile_picture", user.getProfilePicture());
            model.addAttribute("oauth_provider", user.getOauthProvider());
            model.addAttribute("oauth_picture", user.getOauthPicture());



            boolean canViewPages = permissionEvaluator.hasSystemPermission(
                    user.getUserId(), "PAGES_VIEW");

            boolean canViewProjects = permissionEvaluator.hasSystemPermission(
                    user.getUserId(), "PROJECTS_VIEW");

            boolean canViewTechnologies = permissionEvaluator.hasSystemPermission(
                    user.getUserId(), "TECHNOLOGIES_VIEW");

            boolean canViewMedia = permissionEvaluator.hasSystemPermission(
                    user.getUserId(), "MEDIA_VIEW");

            model.addAttribute("canViewPages", canViewPages);
            model.addAttribute("canViewProjects", canViewProjects);
            model.addAttribute("canViewTechnologies", canViewTechnologies);
            model.addAttribute("canViewMedia", canViewMedia);

            model.addAttribute(
                    "canViewContent",
                    canViewPages || canViewProjects
                            || canViewTechnologies || canViewMedia
            );


            model.addAttribute(
                    "canManageUsers",
                    "SUPER_ADMIN".equals(user.getUserRole())
                            || "ADMINISTRATOR".equals(user.getUserRole())
            );

            model.addAttribute(
                    "canViewSystemSettings",
                    "SUPER_ADMIN".equals(user.getUserRole())
                            || "ADMINISTRATOR".equals(user.getUserRole())
            );
        }
    }
}