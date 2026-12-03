package dev.jobdragon.identity;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

    Optional<UserAccount> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByRole(Role role);

    List<UserAccount> findByDeletionRequestedAtBefore(java.time.Instant limit);

    /** Contas sem exclusão pedida cujo último acesso é anterior ao limite (candidatas à regra de inatividade). */
    List<UserAccount> findByDeletionRequestedAtIsNullAndLastLoginAtBefore(java.time.Instant limit);

    List<UserAccount> findByRoleIn(Collection<Role> roles);

    /** Busca por parte do e-mail ou do nome, sem diferenciar maiúsculas. O termo é parâmetro, nunca concatenado. */
    @Query("select u from UserAccount u where lower(u.email) like lower(concat('%', :term, '%')) "
            + "or lower(u.displayName) like lower(concat('%', :term, '%'))")
    Page<UserAccount> search(@Param("term") String term, Pageable pageable);
}
