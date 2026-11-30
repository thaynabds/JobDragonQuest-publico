package dev.jobdragon.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.exception.FlywayValidateException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import dev.jobdragon.ApiTestSupport;

/**
 * O banco de produção já tem as migrações comerciais (V1000+). Uma migração nova do núcleo (V22, V23...) fica com
 * número menor e o Flyway, por padrão, a recusa como "fora de ordem" e a API não sobe. Este teste reproduz esse banco
 * num H2 separado: aplica tudo, desfaz a V22 e roda de novo com a configuração da aplicação.
 */
class MigracaoForaDeOrdemTest extends ApiTestSupport {

    @Autowired
    private Flyway flywayDaAplicacao;

    @Test
    void migracaoNovaDoNucleoEntraMesmoComAsComerciaisJaAplicadas() {
        DriverManagerDataSource banco = new DriverManagerDataSource(
                "jdbc:h2:mem:fora-de-ordem-" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        Flyway config = Flyway.configure().configuration(flywayDaAplicacao.getConfiguration()).dataSource(banco).load();
        config.migrate();

        // Volta o banco ao estado de produção antes deste deploy: V1003 aplicada e V22 ainda não.
        JdbcTemplate jdbc = new JdbcTemplate(banco);
        assertThat(jdbc.queryForObject("select max(cast(\"version\" as int)) from \"flyway_schema_history\" where \"version\" is not null", Integer.class))
                .isGreaterThanOrEqualTo(1000);
        jdbc.update("delete from \"flyway_schema_history\" where \"version\" = '22'");
        jdbc.execute("alter table profile_entry alter column skills varchar(500)");

        // Controle: com a regra padrão do Flyway, a API não subiria (foi o que aconteceu em 30/11).
        Flyway padrao = Flyway.configure().configuration(flywayDaAplicacao.getConfiguration()).dataSource(banco).outOfOrder(false).load();
        assertThatThrownBy(padrao::migrate).isInstanceOf(FlywayValidateException.class);

        // Com a configuração da aplicação, a V22 é aplicada e a validação passa.
        assertThat(config.migrate().migrationsExecuted).isEqualTo(1);
        config.validate();
        assertThat(jdbc.queryForObject("select count(*) from \"flyway_schema_history\" where \"version\" = '22' and \"success\"", Integer.class)).isEqualTo(1);
    }
}
