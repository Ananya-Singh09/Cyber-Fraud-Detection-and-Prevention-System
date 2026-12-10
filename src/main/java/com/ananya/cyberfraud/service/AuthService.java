package com.ananya.cyberfraud.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ananya.cyberfraud.dto.Dtos.AuthResponse;
import com.ananya.cyberfraud.dto.Dtos.LoginRequest;
import com.ananya.cyberfraud.dto.Dtos.RegisterRequest;
import com.ananya.cyberfraud.dto.Dtos.UserDto;
import com.ananya.cyberfraud.entity.AppUser;
import com.ananya.cyberfraud.entity.Role;
import com.ananya.cyberfraud.exception.ApiException;
import com.ananya.cyberfraud.repository.AppUserRepository;
import com.ananya.cyberfraud.security.JwtService;

@Service
public class AuthService {

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final AuditService audit;

    public AuthService(AppUserRepository users, PasswordEncoder encoder, JwtService jwt, AuditService audit) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.audit = audit;
    }

    /** Self-registration always creates a CUSTOMER; analyst/admin accounts are created by the system. */
    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (users.existsByEmailIgnoreCase(req.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        String city = req.homeCity() == null || req.homeCity().isBlank() ? "Delhi" : req.homeCity().trim();
        double[] coords = Cities.coords(city);
        AppUser user = users.save(new AppUser(req.fullName().trim(), req.email().trim().toLowerCase(),
                encoder.encode(req.password()), Role.CUSTOMER, city, "IN",
                coords == null ? null : coords[0], coords == null ? null : coords[1]));
        audit.log(user.getEmail(), "REGISTER", "New customer account");
        return new AuthResponse(jwt.issue(user), UserDto.of(user));
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        AppUser user = users.findByEmailIgnoreCase(req.email().trim())
                .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> {
                    audit.log(req.email(), "LOGIN_FAILED", "Bad email or password");
                    return new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email or password.");
                });
        audit.log(user.getEmail(), "LOGIN", "Role " + user.getRole());
        return new AuthResponse(jwt.issue(user), UserDto.of(user));
    }
}
