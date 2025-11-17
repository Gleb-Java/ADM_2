package adm.reestr.repository.userRepository;

import adm.reestr.model.userModel.ActionToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface ActionTokenRepository extends JpaRepository<ActionToken, Long> {

    Optional<ActionToken> findByTokenHash(String token);

    @Transactional
    @Modifying
    @Query("""
    DELETE FROM ActionToken t
        WHERE t.expiresAt < : cutoff
        OR t.usedAt IS NOT NULL AND t.usedAt < :cutoff
    """)
    int deleteOlderThan (LocalDateTime cutoff);
}
