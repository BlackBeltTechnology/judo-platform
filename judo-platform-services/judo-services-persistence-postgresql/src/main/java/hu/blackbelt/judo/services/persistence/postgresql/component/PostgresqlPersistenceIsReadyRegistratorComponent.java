package hu.blackbelt.judo.services.persistence.postgresql.component;


import hu.blackbelt.judo.services.persistence.PersistenceReady;
import hu.blackbelt.judo.services.persistence.SchemaIsReady;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;

@Component(configurationPolicy = ConfigurationPolicy.REQUIRE)
public class PostgresqlPersistenceIsReadyRegistratorComponent {

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    SchemaIsReady schemaIsReady;

    private ServiceRegistration<PersistenceReady> ready;

    @Activate
    protected void activate(ComponentContext componentContext) {
        ready = componentContext.getBundleContext().registerService(PersistenceReady.class, new PersistenceReady() {}, componentContext.getProperties());
    }

    @Deactivate
    protected void deactivate() {
        if (ready != null) {
            try {
                ready.unregister();
            } catch (IllegalStateException e) {
                if (!e.getMessage().startsWith("Service already unregistered")) {
                    throw e;
                }
            }
            ready = null;
        }
    }
}
