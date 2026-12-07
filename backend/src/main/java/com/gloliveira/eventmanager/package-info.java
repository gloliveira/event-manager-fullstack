/**
 * API REST do Sistema de Gestão de Eventos.
 *
 * <h2>Organização em camadas</h2>
 * <pre>
 *  HTTP ──► controller ──► service ──► repository ──► PostgreSQL
 *              │              │
 *              ▼              ▼
 *        dto (records)   domain.entity (JPA)
 * </pre>
 * <ul>
 *     <li>{@code config} — configurações transversais (segurança, CORS, OpenAPI);</li>
 *     <li>{@code security} — emissão/validação de JWT e respostas 401/403;</li>
 *     <li>{@code controller} — contratos HTTP (rotas, status, validação de entrada);</li>
 *     <li>{@code service} — regras de negócio e transações;</li>
 *     <li>{@code repository} — acesso a dados com Spring Data JPA;</li>
 *     <li>{@code domain.entity} — modelo persistido;</li>
 *     <li>{@code dto} — objetos de entrada/saída da API, desacoplados da entidade;</li>
 *     <li>{@code exception} — exceções de negócio e tratamento global de erros.</li>
 * </ul>
 * Dependências fluem sempre "para dentro": controllers não acessam repositories diretamente e
 * entidades JPA nunca são expostas na API.
 */
package com.gloliveira.eventmanager;
