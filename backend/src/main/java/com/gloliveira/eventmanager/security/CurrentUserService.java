package com.gloliveira.eventmanager.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Obtém o usuário autenticado a partir do {@link SecurityContextHolder}.
 * <p>
 * Nas rotas protegidas o subject do JWT (ou o username do login) já está em {@link Authentication#getName()}.
 * Usado pela auditoria de eventos ({@code createdBy}/{@code updatedBy}/{@code deletedBy}).
 */
@Component
public class CurrentUserService {

    /**
     * @return username do usuário autenticado
     * @throws IllegalStateException se não houver autenticação (não deveria ocorrer em rotas protegidas)
     */
    public String requireUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()
                || "anonymousUser".equals(authentication.getName())) {
            throw new IllegalStateException("Não há usuário autenticado para registrar na auditoria.");
        }
        return authentication.getName();
    }
}
