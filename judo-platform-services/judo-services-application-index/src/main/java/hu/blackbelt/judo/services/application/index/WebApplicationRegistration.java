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

import lombok.Builder;
import lombok.Getter;

import java.util.Objects;

@Builder
@Getter
public class WebApplicationRegistration {
    private String bundleSymbolicName;
    private String bundleName;
    private String version;
    private String url;
    private String bundleDescription;
    private String modelName;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        WebApplicationRegistration that = (WebApplicationRegistration) o;
        return bundleSymbolicName.equals(that.bundleSymbolicName) && version.equals(that.version);
    }

    @Override
    public int hashCode() {
        return Objects.hash(bundleSymbolicName, version);
    }
}
