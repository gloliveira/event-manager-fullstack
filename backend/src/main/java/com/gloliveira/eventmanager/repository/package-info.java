/**
 * Acesso a dados com Spring Data JPA. O filtro de soft delete é aplicado na entidade
 * ({@code @SQLRestriction}), portanto os métodos herdados já retornam apenas registros ativos.
 */
package com.gloliveira.eventmanager.repository;
