package com.marcoscondejr.conde_finance_api.controller;

import com.marcoscondejr.conde_finance_api.dto.user.UserResponseDTO;
import com.marcoscondejr.conde_finance_api.enums.UserStatus;
import com.marcoscondejr.conde_finance_api.service.AdminUserService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("api/admin/users")
@Tag(name = "Admin - Users")
public class AdminUserController {

    @Autowired
    private AdminUserService service;

    @GetMapping
    public ResponseEntity<Page<UserResponseDTO>> getUsers(
            @RequestParam(required = false) UserStatus status,
            @Parameter(hidden = true)
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.getUsers(status, pageable));
    }

    @GetMapping("/pending-count")
    public ResponseEntity<Map<String, Long>> countPending() {
        return ResponseEntity.status(HttpStatus.OK).body(Map.of("count", this.service.countPending()));
    }

    @PatchMapping("/{id}/approve")
    public ResponseEntity<UserResponseDTO> approve(@PathVariable("id") Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.approve(id));
    }

    @PatchMapping("/{id}/reject")
    public ResponseEntity<UserResponseDTO> reject(@PathVariable("id") Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.reject(id));
    }

    @PatchMapping("/{id}/block")
    public ResponseEntity<UserResponseDTO> block(@PathVariable("id") Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.block(id));
    }

    @PatchMapping("/{id}/reactivate")
    public ResponseEntity<UserResponseDTO> reactivate(@PathVariable("id") Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(this.service.reactivate(id));
    }
}
