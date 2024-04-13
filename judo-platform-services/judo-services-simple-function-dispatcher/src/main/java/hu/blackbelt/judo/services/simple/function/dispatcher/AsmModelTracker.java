package hu.blackbelt.judo.services.simple.function.dispatcher;

/*-
 * #%L
 * JUDO Services Simple Function Dispatcher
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

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import org.osgi.framework.BundleContext;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.framework.ServiceReference;
import org.osgi.util.tracker.ServiceTracker;
import org.osgi.util.tracker.ServiceTrackerCustomizer;

public class AsmModelTracker extends ServiceTracker<AsmModel, AsmModel> {

    private NameingConventioBasedDispatcherImpl dispatcher;

    AsmModelTracker(NameingConventioBasedDispatcherImpl dispatcher,
                    BundleContext bundleContext) throws InvalidSyntaxException {
        super(bundleContext, AsmModel.class, (ServiceTrackerCustomizer) null);
        this.dispatcher = dispatcher;
    }

    @Override
    public AsmModel addingService(ServiceReference<AsmModel> serviceReference) {
        AsmModel instance = super.addingService(serviceReference);
        dispatcher.bindAsmModel(instance);
        return instance;
    }

    @Override
    public void removedService(ServiceReference<AsmModel> serviceReference, AsmModel instance) {
        dispatcher.unbindAsmModel(instance);
        super.removedService(serviceReference, instance);
    }

    @Override
    public void modifiedService(ServiceReference<AsmModel> serviceReference,
                                AsmModel service) {
        super.modifiedService(serviceReference, service);
    }
}
