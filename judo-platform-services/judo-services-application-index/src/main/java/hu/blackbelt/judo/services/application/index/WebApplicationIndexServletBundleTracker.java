package hu.blackbelt.judo.services.application.index;

/*-
 * #%L
 * JUDO Services Application Index Page
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.osgi.utils.osgi.api.BundleCallback;
import hu.blackbelt.osgi.utils.osgi.api.BundleTrackerManager;
import hu.blackbelt.osgi.utils.osgi.api.BundleUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.event.Event;
import org.osgi.service.event.EventAdmin;
import org.ops4j.pax.web.service.http.HttpService;
import org.ops4j.pax.web.service.http.NamespaceException;

import jakarta.servlet.ServletException;
import java.util.*;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.function.Predicate;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Slf4j
public class WebApplicationIndexServletBundleTracker {

    public static final String WEB_CONTEXT_PATH = "Web-ContextPath";

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    EventAdmin eventAdmin;

    @Reference
    BundleTrackerManager bundleTrackerManager;

    @Getter
    Set<WebApplicationRegistration> webApplicationRegistrations = new CopyOnWriteArraySet<>();

    ComponentContext componentContext;

    @Reference
    HttpService httpService;


    String webApplicationIndexRoot = "/apps";

    @Activate
    public void activate(final ComponentContext componentContext) throws ServletException, NamespaceException {
        if (componentContext.getProperties().get("webApplicationIndexRoot") != null) {
            webApplicationIndexRoot = (String) componentContext.getProperties().get("webApplicationIndexRoot");
        }

        httpService.registerServlet(webApplicationIndexRoot,
                new WebApplicationIndexServlet(
                        componentContext.getBundleContext().getBundle(),
                        webApplicationIndexRoot,
                        getWebApplicationRegistrations()),
                null,
                null);

        this.componentContext = componentContext;
        bundleTrackerManager.registerBundleCallback(this.getClass().getName(),
                new WebApplicationRegisterCallback(componentContext.getBundleContext()),
                new WebApplicationUnregisterCallback(),
                new ModelBundlePredicate());
    }

    @Deactivate
    public void deactivate(final ComponentContext componentContext) {
        bundleTrackerManager.unregisterBundleCallback(this.getClass().getName());
    }

    private static class ModelBundlePredicate implements Predicate<Bundle> {
        @Override
        public boolean test(Bundle trackedBundle) {
            return BundleUtil.hasHeader(trackedBundle, WEB_CONTEXT_PATH);
        }
    }

    private class WebApplicationRegisterCallback implements BundleCallback {

        BundleContext bundleContext;

        public WebApplicationRegisterCallback(BundleContext bundleContext) {
            this.bundleContext = bundleContext;
        }

        @Override
        public void accept(Bundle trackedBundle) {
            String key = trackedBundle.getSymbolicName();
            if (webApplicationRegistrations.stream().filter(a -> a.getBundleSymbolicName().equals(key)).findAny().isPresent()) {
                log.error("Web Application already loaded: " + key);
            } else {
                eventAdmin.postEvent(createEvent(key, null, "DEPLOY"));
                try {
                    // todo: JNG-3398
                    String[] modelNameSplitted = trackedBundle.getHeaders().get(Constants.BUNDLE_NAME).split(" - ");
                    String modelName = "";
                    if (modelNameSplitted != null && modelNameSplitted.length > 0) {
                        modelName = modelNameSplitted[0];
                    }
                    String url = trackedBundle.getHeaders().get(WEB_CONTEXT_PATH);
                    if (!url.endsWith("/")) {
                        url = url + "/";
                    }

                    WebApplicationRegistration applicationRegistration = WebApplicationRegistration.builder()
                            .bundleSymbolicName(trackedBundle.getSymbolicName())
                            .bundleName(trackedBundle.getHeaders().get(Constants.BUNDLE_NAME))
                            .bundleDescription(trackedBundle.getHeaders().get(Constants.BUNDLE_DESCRIPTION))
                            .version(trackedBundle.getVersion().toString())
                            .url(url)
                            .modelName(modelName)
                            .build();
                    webApplicationRegistrations.add(applicationRegistration);
                } catch (Exception e) {
                    log.error("Could not load web application: " + trackedBundle.getSymbolicName() + "(" + trackedBundle.getBundleId() + ")", e);
                }
            }
        }

        @Override
        public Thread process(Bundle bundle) {
            return null;
        }
    }

    private class WebApplicationUnregisterCallback implements BundleCallback {

        @Override
        public void accept(Bundle trackedBundle) {
            String key = trackedBundle.getSymbolicName();
            eventAdmin.postEvent(createEvent(key, null, "UNDEPLOY"));

            if (webApplicationRegistrations.stream().filter(a -> a.getBundleSymbolicName().equals(key)).findAny().isPresent()) {

                WebApplicationRegistration registration = webApplicationRegistrations.stream().filter(a -> a.getBundleSymbolicName().equals(key)).findAny().get();
                log.info("Unregistering web application: " + key);
                webApplicationRegistrations.remove(registration);
            } else {
                log.error("Web application is not registered: " + key);
            }
        }

        @Override
        public Thread process(Bundle bundle) {
            return null;
        }
    }

    private Event createEvent(String modelName, String sourceModelType, String eventType) {
        final Map<String, Object> props = new TreeMap<>();
        props.put("modelName", modelName);
        props.put("eventType", eventType);
        if (sourceModelType != null) {
            props.put("sourceModelType", sourceModelType);
        }

        return new Event("hu/blackbelt/judo/Event/WEB_APPLICATION", props);
    }
}
