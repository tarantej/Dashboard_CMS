
package com.dashboard.controller;

import com.dashboard.Page;
import com.dashboard.service.PageService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.dashboard.DashboardUsers;
import com.dashboard.rbac.PermissionEvaluator;
import com.dashboard.repository.UserRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;

@Controller
@RequestMapping("/dashboard/pages")
public class PageController {

    private final PageService pageService;
    private final PermissionEvaluator permissionEvaluator;
    private final UserRepository userRepository;

    public PageController(PageService pageService, PermissionEvaluator permissionEvaluator, UserRepository userRepository) {
        this.pageService = pageService;
        this.permissionEvaluator = permissionEvaluator;
        this.userRepository = userRepository;
    }

    // All Pages
    @GetMapping
    public String listPages(Authentication authentication,
                            Model model) {
        requirePermission(authentication, "PAGES_VIEW");

        model.addAttribute("pages", pageService.getAllPages());
        model.addAttribute("pageTitle", "All Pages");
        return "Dashboard/Pages/pages-index";
    }

    // Add New Page
    @GetMapping("/add")
    public String addPage(Authentication authentication,
                          Model model) {
        requirePermission(authentication, "PAGES_CREATE");

        model.addAttribute("page", new Page());
        model.addAttribute("pageTitle", "Add Page");
        return "Dashboard/Pages/add_new_page";
    }

    // Save Page
    @PostMapping("/save")
    public String savePage(@ModelAttribute("page") Page page,
                           Authentication authentication) {
        requirePermission(authentication, "PAGES_CREATE");
        pageService.createPage(page);
        return "redirect:/dashboard/pages";
    }

    // Edit Page
    @GetMapping("/edit/{id}")
    public String editPage(
            @PathVariable Integer id,
            Authentication authentication,
            Model model) {
        requirePermission(authentication, "PAGES_UPDATE");

        model.addAttribute("page", pageService.getPageById(id));
        model.addAttribute("pageTitle", "Edit Page");
        return "Dashboard/Pages/edit_page";
    }

    // Update Page
    @PostMapping("/update/{id}")
    public String updatePage(Authentication authentication,
            @PathVariable Integer id,
            @ModelAttribute("page") Page page) {

        requirePermission(authentication, "PAGES_UPDATE");

        pageService.updatePage(id, page);
        return "redirect:/dashboard/pages";
    }

    // Move to Trash
    @PostMapping("/trash/{id}")
    public String trashPage(Authentication authentication,
                            @PathVariable Integer id) {

        requirePermission(authentication, "PAGES_DELETE");
        pageService.moveToTrash(id);
        return "redirect:/dashboard/pages";
    }

    // Restore Page
    @PostMapping("/restore/{id}")
    public String restorePage(Authentication authentication,
                              @PathVariable Integer id) {

        requirePermission(authentication, "PAGES_DELETE");

        pageService.restorePage(id);
        return "redirect:/dashboard/pages";
    }

    // Permanently Delete
    @PostMapping("/delete/{id}")
    public String deletePage(Authentication authentication, @PathVariable Integer id) {

        requirePermission(authentication, "PAGES_DELETE");
        pageService.deletePage(id);
        return "redirect:/dashboard/pages";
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

            throw new AccessDeniedException(
                    "You do not have permission to perform this action.");
        }
    }
}