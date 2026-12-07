package com.gloliveira.eventmanager.controller;

import com.gloliveira.eventmanager.dto.request.LoginRequestDTO;
import com.gloliveira.eventmanager.dto.response.TokenResponseDTO;
import com.gloliveira.eventmanager.exception.ErrorResponse;
import com.gloliveira.eventmanager.security.JwtTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint público de autenticação que troca credenciais por um token JWT.
 * <p>
 * Credenciais inválidas lançam {@code BadCredentialsException}, convertida em {@code 401} pelo
 * {@code GlobalExceptionHandler} com mensagem genérica, sem revelar se o usuário existe.
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticação", description = "Login e emissão de token JWT")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;

    @PostMapping("/login")
    @Operation(summary = "Autentica o usuário e retorna um token JWT",
            description = "Use o accessToken retornado no botão Authorize do Swagger para chamar /api/events.")
    @ApiResponse(responseCode = "200", description = "Autenticado com sucesso")
    @ApiResponse(responseCode = "400", description = "Campos obrigatórios ausentes",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "Usuário ou senha inválidos",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<TokenResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
        log.info("Login realizado: username={}", authentication.getName());
        return ResponseEntity.ok(jwtTokenService.issueToken(authentication));
    }
}
