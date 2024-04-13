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

@ObjectClassDefinition(name = "Apache Felix Health Check Result HTML Serializer", description = "Serializer for health check results in HTML format")
@interface ResultHtmlSerializerConfiguration {

    String CSS_STYLE_DEFAULT = "body { font-size:12px; font-family:arial,verdana,sans-serif;background-color:#FFFDF1; }\n"
            + "h1 { font-size:20px;}\n"
            + "table { font-size:12px; border:#ccc 1px solid; border-radius:3px; }\n"
            + "table th { padding:5px; text-align: left; background: #ededed; }\n"
            + "table td { padding:5px; border-top: 1px solid #ffffff; border-bottom:1px solid #e0e0e0; border-left: 1px solid #e0e0e0; }\n"
            + ".statusOK { background-color:#CCFFCC;}\n"
            + ".statusWARN { background-color:#FFE569;}\n"
            + ".statusTEMPORARILY_UNAVAILABLE { background-color:#dab6fc;}\n"
            + ".statusCRITICAL { background-color:#F0975A;}\n"
            + ".statusHEALTH_CHECK_ERROR { background-color:#F16D4E;}\n"
            + ".helpText { color:grey; font-size:80%; }\n";

    @AttributeDefinition(name = "CSS Style", description = "CSS Style - can be configured to change the look and feel of the html result page.")
    String styleString() default CSS_STYLE_DEFAULT;

}
