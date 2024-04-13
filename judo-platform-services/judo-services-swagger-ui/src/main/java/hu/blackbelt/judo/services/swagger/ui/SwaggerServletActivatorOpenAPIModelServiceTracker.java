package hu.blackbelt.judo.services.swagger.ui;

/*-
 * #%L
 * JUDO Services Swagger UI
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

import com.google.common.collect.Sets;
import hu.blackbelt.judo.meta.openapi.runtime.OpenapiModel;
import hu.blackbelt.judo.tatami.core.AbstractModelTracker;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.BundleContext;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.http.HttpService;
import org.osgi.service.http.NamespaceException;

import javax.servlet.ServletException;
import java.util.Set;

@Component(immediate = true, service = SwaggerServletActivatorOpenAPIModelServiceTracker.class,
        configurationPolicy = ConfigurationPolicy.REQUIRE)
@Slf4j
public class SwaggerServletActivatorOpenAPIModelServiceTracker extends AbstractModelTracker<OpenapiModel> {

    public static final String API_SPEC_URL = "/api-spec";
    public static final String SLASH = "/";

    private ComponentContext componentContext;

    Set<OpenapiModel> openAPIModels = Sets.newConcurrentHashSet();

    @Reference
    HttpService httpService;

    String apiRoot = "/api";

    @Activate
    protected void activate(ComponentContext contextPar) {
        componentContext = contextPar;
        if (contextPar.getProperties().get("apiRoot") != null) {
            apiRoot = (String) contextPar.getProperties().get("apiRoot");
        }
        openTracker(contextPar.getBundleContext());
    }

    @Deactivate
    protected void deactivate() {
        closeTracker();
    }


    @Override
    public void install(OpenapiModel openAPIModel) {
        try {
            httpService.registerServlet(getServletUrl(openAPIModel),
                    new SwaggerUIServlet(openAPIModel, componentContext.getBundleContext().getBundle(),
                            getServletUrl(openAPIModel), apiRoot), null, null);
            openAPIModels.add(openAPIModel);
        } catch (ServletException | NamespaceException e) {
            log.error("Could not register servlet: ", e);
        }
    }

    @Override
    public void uninstall(OpenapiModel openAPIModel) {
        openAPIModels.remove(openAPIModel);
        try {
            httpService.unregister(getServletUrl(openAPIModel));
        } catch (IllegalStateException e) {
            if (!e.getMessage().startsWith("Service already unregistered")) {
                throw e;
            }
        }
    }

    @Override
    public Class<OpenapiModel> getModelClass() {
        return OpenapiModel.class;
    }

    private String getServletUrl(OpenapiModel openapiModel) {
        return API_SPEC_URL + SLASH + openapiModel.getName();
    }
}

