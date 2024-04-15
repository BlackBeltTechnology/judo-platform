package hu.blackbelt.judo.services.persistence.component;

import hu.blackbelt.judo.runtime.core.dao.rdbms.executors.ModifyStatementExecutor;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator;
import hu.blackbelt.judo.services.persistence.PersistenceReady;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;

import java.util.Dictionary;
import java.util.Hashtable;

@Component(configurationPolicy = ConfigurationPolicy.REQUIRE,
        immediate = true)
@NoArgsConstructor
@Slf4j
public class SingleDatasourcePersistenceReadyComponent {

    ServiceRegistration serviceRegistration = null;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    PersistenceReady persistenceReady;

    @Activate
    public void activate(ComponentContext componentContext) {
        Dictionary<String, Object> props = new Hashtable<>();
        props.put(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY, componentContext.getProperties().get(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY));
        serviceRegistration = componentContext.getBundleContext().registerService(PersistenceReady.class, new PersistenceReady() {}, props);
    }

    @Deactivate
    public void deactivate() {
        if (serviceRegistration != null) {
            try {
                serviceRegistration.unregister();
            } catch (Exception e) {
            }
        }
    }

}
