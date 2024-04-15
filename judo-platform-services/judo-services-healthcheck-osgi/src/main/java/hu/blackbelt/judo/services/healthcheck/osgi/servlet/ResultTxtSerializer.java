package hu.blackbelt.judo.services.healthcheck.osgi.servlet;

/*-
 * #%L
 * JUDO Services Healthcheck (for OSGi runtime)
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

import org.apache.felix.hc.api.Result;
import org.osgi.service.component.annotations.Component;

/** Serializes health check results into a simple text message (ideal to be used by a load balancer that would discard further
 * information). */
@Component(service = ResultTxtSerializer.class)
public class ResultTxtSerializer {
    public String serialize(final Result overallResult) {
        return overallResult.getStatus().toString();
    }
}
