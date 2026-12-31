package hu.blackbelt.judo.services.cxf.osgi.component;

import com.fasterxml.jackson.databind.ObjectMapper;
import hu.blackbelt.judo.runtime.core.jaxrs.providers.PayloadMessageBodyWriter;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import jakarta.ws.rs.ext.MessageBodyWriter;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = PayloadMessageBodyWriterComponent.Config.class)
public class PayloadMessageBodyWriterComponent {

    @Reference(cardinality = ReferenceCardinality.OPTIONAL, policyOption = ReferencePolicyOption.GREEDY)
    ObjectMapper objectMapper;

    @ObjectClassDefinition
    public @interface Config {

    }

    ServiceRegistration serviceRegistration = null;

    @Activate
    public void activate(ComponentContext componentContext) {
        PayloadMessageBodyWriter payloadMessageBodyWriter = PayloadMessageBodyWriter.builder()
                .objectMapper(objectMapper)
                .build();
        serviceRegistration = componentContext.getBundleContext().registerService(
                MessageBodyWriter.class,
                payloadMessageBodyWriter,
                componentContext.getProperties());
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
