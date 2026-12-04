package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Dto.AdminResponse;
import com.citucss.jbphoto.Dto.LoginRequest;
import com.citucss.jbphoto.Dto.RegisterRequest;
import com.citucss.jbphoto.Entity.Admin;
import com.citucss.jbphoto.Service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminAuthController {
    public static final String SESSION_KEY = "adminId";

    private final AuthService authService;

    public AdminAuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public AdminResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        Admin admin = authService.login(request.username(), request.password(), httpRequest.getRemoteAddr());

        // Start a fresh session on every login
        HttpSession old = httpRequest.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = httpRequest.getSession(true);
        session.setAttribute(SESSION_KEY, admin.getId());

        return authService.toResponse(admin);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminResponse register(@Valid @RequestBody RegisterRequest request, HttpServletRequest httpRequest) {
        return authService.register(request, httpRequest.getRemoteAddr());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    @GetMapping("/me")
    public AdminResponse me(@SessionAttribute(SESSION_KEY) Integer adminId) {
        return authService.getProfile(adminId);
    }
}