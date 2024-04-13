package hu.blackbelt.judo.services.itest;

import lombok.extern.slf4j.Slf4j;
import org.ops4j.pax.exam.CoreOptions;
import org.ops4j.pax.exam.Option;
import org.ops4j.pax.exam.options.MavenArtifactUrlReference;
import org.ops4j.pax.transx.jdbc.ManagedDataSourceBuilder;

import javax.resource.spi.TransactionSupport;
import javax.sql.DataSource;
import javax.transaction.*;
import java.io.FileNotFoundException;
import java.net.MalformedURLException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

import static hu.blackbelt.judo.services.itest.ServicesTestUtil.*;
import static hu.blackbelt.judo.services.itest.ServicesTestUtil.newH2DataSourceConfiguration;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.ops4j.pax.exam.CoreOptions.mavenBundle;
import static org.ops4j.pax.exam.CoreOptions.systemProperty;
import static org.ops4j.pax.exam.OptionUtils.combine;
import static org.ops4j.pax.exam.karaf.options.KarafDistributionOption.editConfigurationFilePut;
import static org.ops4j.pax.exam.karaf.options.KarafDistributionOption.features;

@Slf4j
public class AbstractTransactionITest {

    public static MavenArtifactUrlReference transxRepo() {
        return CoreOptions.maven().groupId("org.ops4j.pax.transx").artifactId("pax-transx-features").versionAsInProject().classifier("features").type("xml");
    }

    public Option[] config(boolean hsqldb, boolean h2, boolean geronimo, boolean narayna, boolean atomikos, boolean transx, boolean xa) throws FileNotFoundException, MalformedURLException {
        return combine(KarafFeatureProvider.karafConfig(this.getClass()),
                features(transxRepo(),

                        "pax-transx-tm-api",
                        narayna ? "pax-transx-tm-narayana" : null,
                        geronimo ? "pax-transx-tm-geronimo" : null,
                        atomikos ? "pax-transx-tm-atomikos" : null,
                        "pax-transx-tm",
                        "pax-transx-connector",
                        "pax-transx-jdbc"
                ),


                h2 ? mavenBundle("com.h2database", "h2").versionAsInProject() : null,

                hsqldb ? mavenBundle("org.hsqldb", "hsqldb").versionAsInProject() : null,

                systemProperty("com.arjuna.ats.arjuna.recovery.periodicRecoveryInitilizationOffset").value("1"),

                hsqldb ? newHsqldbDataSourceConfiguration(xa, Optional.ofNullable(transx ? "transx" : null)) : null,
                h2 ? newH2DataSourceConfiguration(xa, Optional.ofNullable(transx ? "transx" : null)) : null,

                editConfigurationFilePut("etc/org.ops4j.pax.web.cfg",
                        "org.osgi.service.http.port", "8484"),

                geronimo ? systemProperty("org.apache.geronimo.tm.recoverable").value("true") : null,
                geronimo ? systemProperty("org.apache.geronimo.tm.howl.logFileDir").value("./data/geronimo") : null,
                narayna ? systemProperty("com.arjuna.ats.arjuna.hornetqjournal.storeDir").value("./data/narayana/HornetqJournalStore") : null,
                narayna ? systemProperty("com.arjuna.ats.arjuna.objectstore.objectStoreDir").value("./data/narayana/ObjectStore") : null,
                atomikos ? systemProperty("com.atomikos.icatch.log_base_dir").value("./data/atomikos") : null
        );
    }

    public void testScenario(
                             boolean createManaged,
                             boolean suspend,
                             String name, DataSource dataSource,
                             org.ops4j.pax.transx.tm.TransactionManager paxTransactionManager,
                             TransactionManager transactionManager,
                             UserTransaction userTransaction,
                             TransactionSupport.TransactionSupportLevel transactionSupportLevel) throws Exception {


        DataSource managedDs = dataSource;
        if (createManaged) {
            managedDs = ManagedDataSourceBuilder.builder()
                    .dataSource(dataSource)
                    .transactionManager(paxTransactionManager)
                    .transaction(transactionSupportLevel)
                    .connectionTimeout(1000)
                    .houseKeepingPeriod(10000)
                    .maxLifetime(10000)
                    .name(name)
                    .build();
        }
        try {
            createTable(managedDs);
            testGetConnection(managedDs);
            testTransactionManagerWithDataSource(transactionManager, managedDs, suspend);
            testUserTransactionWithDataSource(transactionManager, userTransaction, managedDs);
        } catch (Exception e) {
            throw e;
        } finally {
            dropTable(managedDs);
        }
    }

    public void testGetConnection(DataSource ds) throws SQLException {
        try (Connection connection = ds.getConnection()) {
            long startTime = System.nanoTime();
            //log.info("======== Dialect: " + JDBCUtils.dialect(connection).getName()
            //        + " Determined time: " + Long.toString(System.nanoTime() - startTime));
        } finally {
            log.info("======== Close ");
        }
    }


    public void testTransactionManagerWithDataSource(TransactionManager transactionManager, DataSource ds, boolean suspendTest) throws Exception {

        assertThat(transactionManager.getStatus(), equalTo(Status.STATUS_NO_TRANSACTION));

        transactionManager.begin();
        assertThat(transactionManager.getStatus(), equalTo(Status.STATUS_ACTIVE));
        log.info("TRANSACTION BEGIN OK");

        insertRecord(ds, 1);
        assertThat(countRecord(ds), equalTo(1));
        log.info("INSERT RECORD OK");

        transactionManager.rollback();
        assertThat(countRecord(ds), equalTo(0));
        assertThat(transactionManager.getStatus(), equalTo(Status.STATUS_NO_TRANSACTION));
        log.info("TRANSACTION ROLLBACK OK");

        transactionManager.begin();
        assertThat(transactionManager.getStatus(), equalTo(Status.STATUS_ACTIVE));
        log.info("TRANSACTION BEGIN OK");

        Transaction transaction = transactionManager.suspend();
        assertThat(transactionManager.getStatus(), equalTo(Status.STATUS_NO_TRANSACTION));
        log.info("TRANSACTION SUSPEND OK - " + transaction.toString());

        transactionManager.resume(transaction);
        assertThat(transactionManager.getStatus(), equalTo(Status.STATUS_ACTIVE));
        log.info("TRANSACTION RESSUME OK - " + transaction.toString());

        insertRecord(ds, 1);
        assertThat(countRecord(ds), equalTo(1));
        log.info("INSERT RECORD OK");

        transactionManager.commit();
        assertThat(transactionManager.getStatus(), equalTo(Status.STATUS_NO_TRANSACTION));
        assertThat(countRecord(ds), equalTo(1));
        log.info("TRANSACTION COMMIT OK");

        deleteRecord(ds);
        log.info("DELETE RECORD OK");
        assertThat(countRecord(ds), equalTo(0));
        assertThat(transactionManager.getStatus(), equalTo(Status.STATUS_NO_TRANSACTION));


        if (suspendTest) {
            transactionManager.begin();
            assertThat(transactionManager.getStatus(), equalTo(Status.STATUS_ACTIVE));
            log.info("TRANSACTION BEGIN OK");

            suspendRessumeInOtherThread(transactionManager, ds);
            assertThat(transactionManager.getStatus(), equalTo(Status.STATUS_ACTIVE));
            assertThat(countRecord(ds), equalTo(1));
            transactionManager.commit();
            assertThat(transactionManager.getStatus(), equalTo(Status.STATUS_NO_TRANSACTION));
            assertThat(countRecord(ds), equalTo(1));
            log.info("TRANSACTION COMMIT OK");

            deleteRecord(ds);
            log.info("DELETE RECORD OK");
            assertThat(countRecord(ds), equalTo(0));

            transactionManager.begin();
            //transactionManager.resume(suspendRessumeInOtherThread(ds));

            log.info("TRANSACTION BEGIN OK");

            suspendRessumeInOtherThread(transactionManager, ds);
            assertThat(countRecord(ds), equalTo(1));
            transactionManager.rollback();
            assertThat(countRecord(ds), equalTo(0));
            log.info("TRANSACTION ROLLBACK OK");
            assertThat(transactionManager.getStatus(), equalTo(Status.STATUS_NO_TRANSACTION));

            deleteRecord(ds);
            assertThat(countRecord(ds), equalTo(0));
            assertThat(transactionManager.getStatus(), equalTo(Status.STATUS_NO_TRANSACTION));
        }
    }

    public void testUserTransactionWithDataSource(TransactionManager transactionManager, UserTransaction userTransaction, DataSource ds) throws Exception {
        assertThat(userTransaction.getStatus(), equalTo(Status.STATUS_NO_TRANSACTION));
        userTransaction.begin();
        assertThat(userTransaction.getStatus(), equalTo(Status.STATUS_ACTIVE));
        insertRecord(ds, 1);
        assertThat(countRecord(ds), equalTo(1));
        assertThat(userTransaction.getStatus(), equalTo(Status.STATUS_ACTIVE));
        userTransaction.rollback();
        assertThat(userTransaction.getStatus(), equalTo(Status.STATUS_NO_TRANSACTION));
        assertThat(countRecord(ds), equalTo(0));
        assertThat(userTransaction.getStatus(), equalTo(Status.STATUS_NO_TRANSACTION));
        userTransaction.begin();
        assertThat(userTransaction.getStatus(), equalTo(Status.STATUS_ACTIVE));
        insertRecord(ds, 1);
        assertThat(countRecord(ds), equalTo(1));
        assertThat(userTransaction.getStatus(), equalTo(Status.STATUS_ACTIVE));
        userTransaction.commit();
        assertThat(userTransaction.getStatus(), equalTo(Status.STATUS_NO_TRANSACTION));
        assertThat(countRecord(ds), equalTo(1));
        deleteRecord(ds);
        assertThat(countRecord(ds), equalTo(0));
        assertThat(userTransaction.getStatus(), equalTo(Status.STATUS_NO_TRANSACTION));
    }

    private Transaction suspendRessumeInOtherThread(TransactionManager transactionManager, DataSource ds) throws SQLException, InvalidTransactionException, SystemException, InterruptedException {
        final Transaction originalThreadTransaction = transactionManager.suspend(); //transactionManager.getTransaction(); //transactionManager.suspend();
        log.info("SUSPEND BEFORE THREAD OK " + originalThreadTransaction.toString());

        // //transactionManager.getTransaction(); //
        Runnable runnable = () -> {
            try {
                transactionManager.resume(originalThreadTransaction);
                insertRecord(ds, 1);
                assertThat(countRecord(ds), equalTo(1));
                log.info("RESSUME IN THREAD OK " + originalThreadTransaction.toString());

                Transaction threadTransaction = transactionManager.suspend();
                log.info("SUSPEND IN THREAD OK " + threadTransaction.toString());
                assertThat(originalThreadTransaction, equalTo(threadTransaction));
                assertThat(countRecord(ds), equalTo(0));
                log.info("EXIT FROM THREAD");

            }
            catch (Exception e) {
                log.info(String.format("Error: ", e));
            }
        };
        log.info("RUN THREAD");
        Thread thread = new Thread(runnable);
        thread.start();
        thread.join();
        log.info("RETURN FROM THREAD");
        assertThat(thread.isAlive(), equalTo(false));
        transactionManager.resume(originalThreadTransaction);
        assertThat(countRecord(ds), equalTo(1));

        return originalThreadTransaction;
    }

    private void createTable(DataSource ds) throws SQLException {
        try (Connection connection = ds.getConnection();
             Statement createTable = connection.createStatement()) {

            String sql =  "CREATE TABLE REGISTRATION " +
                    "(id INTEGER not NULL, " +
                    " first VARCHAR(255), " +
                    " last VARCHAR(255), " +
                    " age INTEGER, " +
                    " PRIMARY KEY ( id ))";
            createTable.executeUpdate(sql);
        }
    }

    private void dropTable(DataSource ds) throws SQLException {
        try (Connection connection = ds.getConnection();
             Statement createTable = connection.createStatement()) {
            createTable.executeUpdate("DROP TABLE REGISTRATION");
        }
    }

    private void insertRecord(DataSource ds, Integer id) throws SQLException {
        try (Connection connection = ds.getConnection();
             Statement insertTable = connection.createStatement()) {
            insertTable.executeUpdate("INSERT INTO REGISTRATION (ID) VALUES (" + Integer.toString(id) + ")");
        }
    }

    private void deleteRecord(DataSource ds) throws SQLException {
        try (Connection connection = ds.getConnection();
             Statement insertTable = connection.createStatement()) {
            insertTable.executeUpdate("DELETE FROM REGISTRATION");
        }
        assertThat(countRecord(ds), equalTo(0));
    }

    private Integer countRecord(DataSource ds) throws SQLException {
        try (Connection connection = ds.getConnection();
             Statement countStatement = connection.createStatement();
             ResultSet resultSet = countStatement.executeQuery("SELECT COUNT(*) AS count FROM REGISTRATION")) {

            Integer count = 0;

            while (resultSet.next()){
                count = resultSet.getInt("count");
            }
            return count;
        }
    }
}
