/**
 * Infraestrutura de autenticação JWT.
 * <ul>
 *     <li>{@link com.gloliveira.eventmanager.security.SecurityProperties} — parâmetros validados de JWT e do usuário seed;</li>
 *     <li>{@link com.gloliveira.eventmanager.security.JwtConfig} — beans de assinatura/validação (HS256);</li>
 *     <li>{@link com.gloliveira.eventmanager.security.JwtTokenService} — emissão do token no login;</li>
 *     <li>{@link com.gloliveira.eventmanager.security.RestAuthenticationEntryPoint} e
 *     {@link com.gloliveira.eventmanager.security.RestAccessDeniedHandler} — respostas 401/403 em JSON.</li>
 * </ul>
 * A validação do token em cada requisição é feita pelo <i>OAuth2 Resource Server</i> do Spring Security,
 * sem filtros customizados.
 */
package com.gloliveira.eventmanager.security;
