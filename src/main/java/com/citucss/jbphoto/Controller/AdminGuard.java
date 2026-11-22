package com.citucss.jbphoto.Controller;

import com.citucss.jbphoto.Exceptions.ApiException;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;

// Returns the logged-in admin's id or throws a proper 401.
final class AdminGuard {
    private AdminGuard() {}

    static Integer requireAdmin(HttpSession session) {
        Object id = session.getAttribute(AdminAuthController.SESSION_KEY);
        if (!(id instanceof Integer adminId)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Admin login required.");
        }
        return adminId;
    }
}
