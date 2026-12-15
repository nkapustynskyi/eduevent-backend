package pl.lodz.p.io.backend.identity_provider.rest;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.lodz.p.io.backend.identity_provider.dto.UserRequestDto;
import pl.lodz.p.io.backend.identity_provider.dto.UserResponseDto;
import pl.lodz.p.io.backend.identity_provider.service.UserService;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDto> getUserById(@PathVariable UUID id) {
        return null;
    }

    @PostMapping
    public ResponseEntity<UserResponseDto> registerAccount(@RequestBody UserRequestDto body) {
        return null;
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponseDto> updateAccount(@PathVariable UUID id, @RequestBody UserRequestDto body) {
        return null;
    }
}
