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

import com.google.common.base.Optional;
import com.google.common.base.Strings;

import jakarta.servlet.http.HttpServletRequest;

public final class ServletUtils {

    public static final String SLASH = "/";
    public static final String HTTP = "http";

    public static final int HTTP_PORT = 80;
    public static final int HTTPS_PORT = 443;
    public static final String SCHEMA_POSTFIX = "://";
    public static final String COLON = ":";
    public static final String REGEX_LAST_SLASH = "/$";
    public static final String REGEX_FIRST_SLASH = "^/";


    private ServletUtils() {
    }

    /**
     * Returns the URL (including query parameters) minus the scheme, host, and
     * context path.  This method probably be moved to a more general purpose
     * class.
     *
     * @param request {@link HttpServletRequest}
     * @param contextPath The context path URL relative from
     */
    public static String getRelativeUrl(HttpServletRequest request, String contextPath) {

        StringBuffer buf = request.getRequestURL();

/*        if (request.getQueryString() != null) {
            buf.append("?");
            buf.append(request.getQueryString());
        } */

        return buf.substring(getBaseUrl(request).length()
                + contextPath.replaceAll(REGEX_LAST_SLASH, "").replaceAll(REGEX_FIRST_SLASH, "").length() + 1)
                .replaceAll(REGEX_LAST_SLASH, "").replaceAll(REGEX_FIRST_SLASH, "");
    }

    /**
     * Returns the base url (e.g, <tt>http://myhost:8080/myapp</tt>) suitable for
     * using in a base tag or building reliable urls.
     *
     * @param request {@link HttpServletRequest}
     * @return The nase URL of servlet root
     */
    public static String getBaseUrl(HttpServletRequest request) {
        if (request.getServerPort() == HTTP_PORT || request.getServerPort() == HTTPS_PORT) {
            return (request.getScheme() + SCHEMA_POSTFIX + request.getServerName() + request.getContextPath()).replaceAll(REGEX_LAST_SLASH, "");
        } else {
            return (request.getScheme() + SCHEMA_POSTFIX + request.getServerName() + COLON + request.getServerPort() + request.getContextPath())
                    .replaceAll(REGEX_LAST_SLASH, "");
        }
    }

    /**
     * Returns the server root (with context path removed).
     *
     * For example:
     *   Request url is: http://xx.yyy/zzzz/aaaa/bbbb/cccc
     *   Context path is: /bbbb/cccc
     *   Retuns: http://xx.yyy/zzzz
     * @param request
     * @return
     */
    @SuppressWarnings("checkstyle:returncount")
    public static String getRootUrl(HttpServletRequest request, String contextPath) {
        final String baseUrl = getBaseUrl(request);
        final String servletPart = contextPath.replaceAll(REGEX_LAST_SLASH, "").replace(REGEX_FIRST_SLASH, "");

        if (Strings.isNullOrEmpty(servletPart)) {
            return baseUrl;
        } else if (baseUrl.endsWith(servletPart)) {
            return baseUrl.substring(0, baseUrl.lastIndexOf(servletPart)).replaceAll(REGEX_LAST_SLASH, "");
        } else {
            return baseUrl;
        }
    }

    /**
     * Returns the ansolute service URL.
     * When the given Service URL is started with http, on that case returns with it./
     * When serviceURL start with SLASH, the given context URL is removed and serviceURL added.
     * @param request
     * @param contextPath
     * @param serviceUrl
     * @return
     */
    public static String getAbsoluteUrlForService(HttpServletRequest request, String contextPath, String serviceUrl) {
        String apiPath;
        String mContext = Optional.fromNullable(contextPath).or("").replaceAll(REGEX_FIRST_SLASH, "").replaceAll(REGEX_LAST_SLASH, "");
        if (!Strings.isNullOrEmpty(mContext)) {
            mContext = SLASH + mContext;
        }

        if (Strings.isNullOrEmpty(serviceUrl)) {
            apiPath = ServletUtils.getRootUrl(request, contextPath) + mContext;
        } else if (serviceUrl.startsWith(HTTP)) {
            apiPath = serviceUrl;
        } else if (serviceUrl.startsWith(SLASH)) {
            apiPath = ServletUtils.getRootUrl(request, contextPath) + serviceUrl;
        } else {
            apiPath = ServletUtils.getRootUrl(request, contextPath) + mContext + SLASH + serviceUrl;
        }
        return apiPath;
    }

}
