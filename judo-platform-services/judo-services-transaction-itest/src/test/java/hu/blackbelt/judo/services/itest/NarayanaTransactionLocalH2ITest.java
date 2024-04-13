package hu.blackbelt.judo.services.itest;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.junit.runner.RunWith;
import org.ops4j.pax.exam.Configuration;
import org.ops4j.pax.exam.Option;
import org.ops4j.pax.exam.junit.PaxExam;
import org.ops4j.pax.exam.spi.reactors.ExamReactorStrategy;
import org.ops4j.pax.exam.spi.reactors.PerClass;
import org.ops4j.pax.exam.util.Filter;
import org.osgi.framework.BundleContext;
import org.osgi.service.jdbc.DataSourceFactory;
import org.osgi.service.log.LogService;

import javax.inject.Inject;
import javax.resource.spi.TransactionSupport;
import javax.sql.DataSource;
import javax.transaction.TransactionManager;
import javax.transaction.UserTransaction;
import java.io.FileNotFoundException;
import java.net.MalformedURLException;

@RunWith(PaxExam.class)
@ExamReactorStrategy(PerClass.class)
public class NarayanaTransactionLocalH2ITest extends AbstractTransactionITest {

    @Inject
    LogService log;

    @Inject
    BundleContext bundleContext;

    @Rule
    public ExpectedException thrown = ExpectedException.none();

    @Inject
    @Filter(value = "(osgi.jdbc.driver.name=H2 JDBC Driver)")
    private DataSourceFactory dataSourceFactoryH2;

    @Inject
    @Filter(value = "(dataSourceName=h2-local)")
    private DataSource localH2;

    @Inject
    @Filter("(provider=narayana)")
    private TransactionManager transactionManagerNarayana;

    @Inject
    @Filter("(provider=narayana)")
    private org.ops4j.pax.transx.tm.TransactionManager transxTransactionManagerNarayana;

    @Inject
    @Filter("(provider=narayana)")
    private UserTransaction userTransactionNarayana;

    @Configuration
    public Option[] config() throws FileNotFoundException, MalformedURLException {
        return super.config(false, true, false, true, false, false, false);
    }

    @Test
    public void testNarayanaManagedLocalDataSourceFromH2LocalDataSource() throws Exception {
        testScenario(true, true,
                "testNarayanaManagedLocalDataSourceFromH2LocalDataSource",
                localH2,
                transxTransactionManagerNarayana,
                transactionManagerNarayana,
                userTransactionNarayana,
                TransactionSupport.TransactionSupportLevel.LocalTransaction);
    }

}

