package hu.blackbelt.judo.services.itest;

import org.ops4j.pax.exam.Option;
import org.ops4j.pax.exam.cm.ConfigurationOption;

import java.util.Optional;

import static org.ops4j.pax.exam.cm.ConfigurationAdminOptions.newConfiguration;

public class ServicesTestUtil {

    public static Option newH2DataSourceConfiguration(boolean xa, Optional<String> pool) {

        String name = "h2-" + (xa ? "xa" : "local") + (pool.isPresent() ? "-" + pool.get() : "");
        ConfigurationOption configurationOption = newConfiguration("org.ops4j.datasource").factory(true);
        if (pool.isPresent())  {
            configurationOption.put("pool", pool.get());
        }

        configurationOption
                .put("xa", Boolean.toString(xa))
                .put("dataSourceName", name)
                .put("osgi.jdbc.driver.name", "H2 JDBC Driver")
                .put("user", "sa")
                .put("password", "sa")
                .put("databaseName", name)
                .put("url", "jdbc:h2:mem:" + name);

        return configurationOption.asOption();

    }

    public static Option newHsqldbDataSourceConfiguration(boolean xa, Optional<String> pool) {

        String name = "hsqldb-" + (xa ? "xa" : "local") + (pool.isPresent() ? "-" + pool.get() : "");
        ConfigurationOption configurationOption = newConfiguration("org.ops4j.datasource").factory(true);
        if (pool.isPresent())  {
            configurationOption.put("pool", pool.get());
        }

        configurationOption
                .put("xa", Boolean.toString(xa))
                .put("dataSourceName", name)
//                .put("osgi.jdbc.driver.name", "hsqldb")
                .put("osgi.jdbc.driver.name", "org.hsqldb.hsqldb-native")
                .put("user", "sa")
                .put("password", "sa")
                .put("databaseName", name)
                .put("url", "jdbc:hsqldb:mem:test:" + name);

        return configurationOption.asOption();
    }


}
