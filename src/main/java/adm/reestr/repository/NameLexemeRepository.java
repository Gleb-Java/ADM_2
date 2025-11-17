package adm.reestr.repository;

import adm.reestr.enums.NameLexemeType;
import adm.reestr.model.NameLexeme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NameLexemeRepository extends JpaRepository<NameLexeme, Long> {

    @Query("select nl.valueNorm from NameLexeme nl where nl.type = :type")
    List<String> findAllNormByType(@Param("type") NameLexemeType type);

    Optional<NameLexeme> findByTypeAndValueNorm(NameLexemeType type, String valueNorm);

}
