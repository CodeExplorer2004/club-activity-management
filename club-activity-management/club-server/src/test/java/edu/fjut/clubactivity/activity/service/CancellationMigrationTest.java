package edu.fjut.clubactivity.activity.service;

import java.sql.DriverManager;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import static org.assertj.core.api.Assertions.assertThat;

class CancellationMigrationTest {
    @Test
    void additiveMigrationPreservesExistingActivityRows() throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:h2:mem:cancel_migration;MODE=MySQL;DATABASE_TO_LOWER=TRUE", "sa", "")) {
            var dataSource = new SingleConnectionDataSource(connection, true);
            var jdbc = new JdbcTemplate(dataSource);
            jdbc.execute("create table activity_info (id bigint primary key, title varchar(120) not null)");
            jdbc.update("insert into activity_info(id,title) values (1, '原有活动')");
            new ResourceDatabasePopulator(new ClassPathResource("db/migrate-activity-cancellation.sql")).execute(dataSource);
            assertThat(jdbc.queryForObject("select title from activity_info where id=1", String.class)).isEqualTo("原有活动");
            assertThat(jdbc.queryForMap("select cancel_reason,cancelled_at from activity_info where id=1").values()).containsOnlyNulls();
        }
    }
}
