package hu.blackbelt.judo.platform.configuraton;

import lombok.extern.slf4j.Slf4j;
import org.junit.Assert;
import org.junit.Test;

import java.util.Dictionary;

@Slf4j
public class TemplateProcessorTest {

    /*
    @Test
    public void testJavaMailSender() {
        Dictionary props = new java.util.Hashtable();

        props.put(ConfigurationMapper.PROP_STORE_TYPE, ConfigurationMapper.STORE_TYPE_FS_NAME);
        props.put(ConfigurationMapper.PROP_AUTH_TYPE, ConfigurationMapper.AUTH_TYPE_AD_NAME);

        TemplateProcessor t = new TemplateProcessor(props);

        Assert.assertTrue(t.isProcess(ConfigurationMapper.CFG_PASSWORD_NOTIFICATION_SERVICE));
        Assert.assertFalse(t.isProcess(ConfigurationMapper.CFG_SMTP_BASED_NOTIFIER));
    }


    @Test
    public void testPidEvaulation() {
        Dictionary props = new java.util.Hashtable();

        props.put(ConfigurationMapper.PROP_STORE_TYPE, ConfigurationMapper.STORE_TYPE_FS_NAME);
        props.put(ConfigurationMapper.PROP_AUTH_TYPE, ConfigurationMapper.AUTH_TYPE_AD_NAME);
        props.put(ConfigurationMapper.PROP_APP_NAME, "test");
        props.put(ConfigurationMapper.PROP_APP_CAPITALIZED_NAME, "Test");
        props.put(ConfigurationMapper.PROP_GROUP_ID, "hu.blackbelt.test");
        props.put(ConfigurationMapper.PROP_PASSWORD_NOTIFICATION, true);
        props.put(ConfigurationMapper.PROP_SMS_NOTIFICATION, true);
        props.put(ConfigurationMapper.PROP_DB_TYPE, ConfigurationMapper.DbType.HSQLDB.getName());

        TemplateProcessor t = new TemplateProcessor(props);


        Assert.assertEquals("hu.blackbelt.judo.business.security.impl.password.notification.SmtpBasedSmsNotifierImpl",
                t.getConfigPidName(ConfigurationMapper.CFG_SMTP_BASED_NOTIFIER));

        Assert.assertEquals("org.ops4j.datasource-test",
                t.getConfigPidName(ConfigurationMapper.CFG_DATASOURCE));


        Assert.assertEquals("hu.blackbelt.rdbms.db.schema.regular.SchemaEvolutionComponent-test",
                t.getConfigPidName(ConfigurationMapper.CFG_SCHEMA_EVOLUTION_COMPONENT));

    }


    @Test
    public void testRdbmsFileStoreEvaulation() {
        Dictionary props = new java.util.Hashtable();

        props.put(ConfigurationMapper.PROP_STORE_TYPE, ConfigurationMapper.STORE_TYPE_RDBMS_NAME);
        props.put(ConfigurationMapper.PROP_AUTH_TYPE, ConfigurationMapper.AUTH_TYPE_AD_NAME);
        props.put(ConfigurationMapper.PROP_APP_NAME, "test");
        props.put(ConfigurationMapper.PROP_APP_CAPITALIZED_NAME, "Test");
        props.put(ConfigurationMapper.PROP_GROUP_ID, "hu.blackbelt.test");
        props.put(ConfigurationMapper.PROP_PASSWORD_NOTIFICATION, true);
        props.put(ConfigurationMapper.PROP_SMS_NOTIFICATION, true);
        props.put(ConfigurationMapper.PROP_DB_TYPE, ConfigurationMapper.DbType.HSQLDB.getName());



        TemplateProcessor t = new TemplateProcessor(props);
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_FILE_SYSTEM_FILE_STORE_SERVICE));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_RDBMS_FILE_STORE_SERVICE));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_RDBMS_FILE_STORE_LUQUIBASE_EXECUTOR));
    }


    @Test
    @SuppressWarnings("checkstyle:methodlength")
    public void testTemplateEvaulation() {
        Dictionary props = new java.util.Hashtable();

        props.put(ConfigurationMapper.PROP_STORE_TYPE, ConfigurationMapper.STORE_TYPE_FS_NAME);
        props.put(ConfigurationMapper.PROP_AUTH_TYPE, ConfigurationMapper.AUTH_TYPE_AD_NAME);
        props.put(ConfigurationMapper.PROP_APP_NAME, "test");
        props.put(ConfigurationMapper.PROP_APP_CAPITALIZED_NAME, "Test");
        props.put(ConfigurationMapper.PROP_GROUP_ID, "hu.blackbelt.test");
        props.put(ConfigurationMapper.PROP_PASSWORD_NOTIFICATION, true);
        props.put(ConfigurationMapper.PROP_SMS_NOTIFICATION, true);
        props.put(ConfigurationMapper.PROP_DB_TYPE, ConfigurationMapper.DbType.HSQLDB.getName());
        props.put(ConfigurationMapper.PROP_HSQLDB_SERVER, true);
        props.put(ConfigurationMapper.PROP_APACHEDS_SERVER, true);

        TemplateProcessor t = new TemplateProcessor(props);

        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_AD_AUTHENTICATION_PROVIDER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_DATASOURCE));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_DATASOURCE_TRANSACTION_MANAGER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_FILE_SYSTEM_FILE_STORE_SERVICE));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_RDBMS_FILE_STORE_SERVICE));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_RDBMS_FILE_STORE_LUQUIBASE_EXECUTOR));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_DB_AUTHENTICATION_PROVIDER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_HSQL_DB_SERVER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_SCHEMA_EVOLUTION_COMPONENT));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_LDAP_PARAMETERS));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_PASSWORD_NOTIFICATION_SERVICE));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_QUERYDSL_PERSISTENCE));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_TRANSACTION_MANAGER_PROVIDER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_QUERYDSL_PERSITENCE_PROVIDER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_QUERY_DSL_SECURITY_DAO));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_SMTP_BASED_NOTIFIER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_SMTP_CLIENT_SERVICE_EMAIL));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_SMTP_CLIENT_SERVICE_SMS));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_SOAP_SABRE_DAO));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_TRANSACTION_SERVICE_LISTENER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_QUERY_DSL_SECURITY_DAO));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_AUDIT_LOG_DB_SERVICE));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_AUDIT_LOG_EVENT_BASED_SERVICE));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_AUDIT_LOG_FILE_SERVICE));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_MIME_TYPE_RESOLVER_SERVICE));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_AUDIT_LOG_ENTRY_CREATEOR_DAO));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_CXF_REST_SERVER_MANAGER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_JUDO_REST_PROVIDER_FACTORY));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_LOG_SMTP_SERVER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_EXCEPTION_HANDLER_LOGGER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_WEB_APP_SERVLET));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_CXF_SOAP_SERVER_MANAGER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_UPLOAD_SERVLET));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_APACHEDS_SERVER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_CAMUNDA_WORKFLOW));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_MOQUETTE_SERVER));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_MQTT_HEALTHCHECK));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_I18N_SERVICE));
        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_SESSIONREVOCATIONCLEANUP));

    }

    @Test
    public void testUtf8Template() {
        Dictionary props = new java.util.Hashtable();

        props.put("passwordNotificationEmailSubject", "ÁRVÍZTŰRŐTÜKÖRFÓRÓGÉP árvíztűrőtükörfúrógép");

        TemplateProcessor t = new TemplateProcessor(props);

        LOGGER.info(t.getConfig(ConfigurationMapper.CFG_PASSWORD_NOTIFICATION_SERVICE));
    }

     */

}