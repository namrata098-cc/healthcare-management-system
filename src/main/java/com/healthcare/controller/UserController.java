package com.healthcare.controller;

import com.healthcare.dto.UserDTO;
import com.healthcare.entity.User;
import com.healthcare.entity.User.Role;
import com.healthcare.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<UserDTO.Response> registerUser(@Valid @RequestBody UserDTO.RegistrationRequest request) {
        User user = new User(request.getFullName(), request.getEmail(), request.getPassword(), request.getRole());
        user.setPhoneNumber(request.getPhoneNumber());
        User createdUser = userService.registerUser(user);
        return new ResponseEntity<>(UserDTO.Response.fromEntity(createdUser), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isCurrentUser(#id, authentication)")
    public ResponseEntity<UserDTO.Response> getUserById(@PathVariable Long id) {
        return userService.findById(id)
                .map(UserDTO.Response::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserDTO.Response>> getAllUsers(@RequestParam(required = false) Role role) {
        List<User> users = (role != null) ? userService.findByRole(role) : userService.findAllUsers();
        return ResponseEntity.ok(users.stream().map(UserDTO.Response::fromEntity).toList());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isCurrentUser(#id, authentication)")
    public ResponseEntity<UserDTO.Response> updateUserProfile(
            @PathVariable Long id,
            @Valid @RequestBody UserDTO.UpdateRequest request) {
        User updatedUser = userService.updateUserProfile(id, request.getFullName(), request.getPhoneNumber());
        return ResponseEntity.ok(UserDTO.Response.fromEntity(updatedUser));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    // Retained for backward compatibility
    public static class UpdateUserRequest extends UserDTO.UpdateRequest {
    }
}

