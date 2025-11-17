package adm.reestr.dao;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ContractCounterDao {
    private final NamedParameterJdbcTemplate jdbc;

    private static final String SQL = """
        INSERT INTO contract_counters(counter_type, seq_value)
        VALUES (:type, LAST_INSERT_ID(1))
        ON DUPLICATE KEY UPDATE seq_value = LAST_INSERT_ID(seq_value + 1)
        """;

    public long nextVal(String type) {
        var p = new MapSqlParameterSource().addValue("type", type);
        jdbc.update(SQL, p);                  // тот же connection внутри @Transactional
        return jdbc.getJdbcTemplate().queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

}