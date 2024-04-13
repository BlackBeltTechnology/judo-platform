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

import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

@ObjectClassDefinition(name = "Apache Felix Health Check Verbose Text Serializer", description = "Serializes health check results to a verbose text format")
@interface ResultTxtVerboseSerializerConfiguration {

    @AttributeDefinition(name = "Total Width", description = "Total width of all columns in verbose txt rendering (in characters)")
    int totalWidth() default 140;

    @AttributeDefinition(name = "Name Column Width", description = "Column width of health check name (in characters)")
    int colWidthName() default 30;

    @AttributeDefinition(name = "Result Column Width", description = "Column width of health check result (in characters)")
    int colWidthResult() default 25;

    @AttributeDefinition(name = "Timing Column Width", description = "Column width of health check timing (in characters)")
    int colWidthTiming() default 22;

}
