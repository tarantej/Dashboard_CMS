package com.dashboard.controller;

import com.dashboard.Technology;
import com.dashboard.service.TechnologyService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.dashboard.DashboardUsers;
import com.dashboard.rbac.PermissionEvaluator;
import com.dashboard.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

@Controller
public class TechnologyController
{
    private final TechnologyService technologyService;
    private final PermissionEvaluator permissionEvaluator;
    private final UserRepository userRepository;

    public TechnologyController(TechnologyService technologyService, PermissionEvaluator permissionEvaluator, UserRepository userRepository) {
        this.technologyService = technologyService;
        this.permissionEvaluator = permissionEvaluator;
        this.userRepository = userRepository;
    }

    // List and search technologies
    @GetMapping("/dashboard/technologies")
    public String listTechnologies(Model model,
                                   Authentication authentication) {
        
        requirePermission(authentication, "TECHNOLOGIES_VIEW");

        model.addAttribute("technologies", technologyService.findAllTechnologies());
        model.addAttribute("pageTitle", "Technology");

        return "Dashboard/Technology/technology-index";
    }

    // Display Add Technology form
    @GetMapping("/dashboard/technologies/add")
    public String addTechnology(Model model) {

        model.addAttribute("technology", new Technology());
        model.addAttribute("pageTitle", "Add Technology");

        return "Dashboard/Technology/add-technology";
    }

    // Save new or edited technology
    @PostMapping("/dashboard/technologies/save")
    public String saveTechnology(
            @ModelAttribute("technology") Technology technology,
            Model model) {

        try {

            technologyService.saveTechnology(technology);

            return "redirect:/dashboard/technologies";

        } catch (IllegalArgumentException e) {

            model.addAttribute("pageTitle", "Add Technology");
            model.addAttribute("errorMessage", e.getMessage());

            return "Dashboard/Technology/add-technology";
        }
    }

    // Display Edit Technology form
    @GetMapping("/dashboard/technologies/edit/{id}")
    public String editTechnology(
            @PathVariable Integer id,
            Model model) {

        Optional<Technology> technology =
                technologyService.findTechnologyById(id);

        if (technology.isEmpty()) {
            return "redirect:/dashboard/technologies";
        }

        model.addAttribute("technology", technology.get());
        model.addAttribute("pageTitle", "Edit Technology");

        return "Dashboard/Technology/edit-technology";
    }

    // Update existing technology
    @PostMapping("/dashboard/technologies/update")
    public String updateTechnology(
            @ModelAttribute("technology") Technology technology,
            Model model) {

        try {

            technologyService.saveTechnology(technology);

            return "redirect:/dashboard/technologies";

        } catch (IllegalArgumentException e) {

            model.addAttribute("pageTitle", "Edit Technology");
            model.addAttribute("errorMessage", e.getMessage());

            return "Dashboard/Technology/edit-technology";
        }
    }

    private void requirePermission(
            Authentication authentication,
            String permissionKey) {

        DashboardUsers user = userRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if ("SUPER_ADMIN".equals(user.getUserRole())) {
            return;
        }

        if (!permissionEvaluator.hasSystemPermission(
                user.getUserId(), permissionKey)) {

            throw new AccessDeniedException("You do not have permission to perform this action.");
        }
    }
}