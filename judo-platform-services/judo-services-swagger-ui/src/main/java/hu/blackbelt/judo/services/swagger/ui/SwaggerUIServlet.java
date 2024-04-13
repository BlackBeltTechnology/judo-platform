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

import com.google.common.base.Charsets;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.io.ByteStreams;
import com.google.common.io.CharStreams;
import com.google.common.io.Closeables;
import com.google.common.io.Files;
import hu.blackbelt.judo.meta.openapi.API;
import hu.blackbelt.judo.meta.openapi.runtime.OpenapiModel;
import hu.blackbelt.judo.meta.openapi.runtime.exporter.OpenAPIExporter;
import hu.blackbelt.judo.meta.openapi.support.OpenapiModelResourceSupport;
import io.swagger.models.Scheme;
import io.swagger.models.Swagger;
import io.swagger.util.Json;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.Bundle;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.google.common.base.Strings.isNullOrEmpty;
import static hu.blackbelt.judo.services.swagger.ui.ServletUtils.getBaseUrl;
import static hu.blackbelt.judo.services.swagger.ui.ServletUtils.getRelativeUrl;
import static java.util.Optional.ofNullable;

/**
 *  Cache control: https://medium.com/pixelpoint/best-practices-for-cache-control-settings-for-your-website-ff262b38c5a2
 */

@RequiredArgsConstructor
@Slf4j
public class SwaggerUIServlet extends HttpServlet {

    public static final String SLASH = "/";
    public static final String DOT = ".";
    public static final String BACKSLASH = "\\\\";
    public static final String GZIP = "gzip";
    public static final String CONTENT_ENCODING = "Content-Encoding";
    public static final String IF_NONE_MATCH = "If-None-Match";
    public static final String ETAG = "ETag";

    public static final int CACHE_SIZE = 10000;
    public static final int CACHE_EXPIRATION_MINUTES = 60;
    public static final String NOT_FOUND = "Not found";

    public static final String ACCEPT_ENCODING = "Accept-Encoding";
    public static final String INDEX_HTML = "index.html";
    public static final String TEXT_HTML = "text/html";
    public static final String IMAGE_PNG = "image/png";
    public static final String TEXT_CSS = "text/css";
    public static final String APPLICATION_JAVASCRIPT = "application/javascript";
    public static final String APPLICATION_JSON = "application/json";
    public static final String APPLICATION_OCTET_STREAM = "application/octet-stream";
    public static final String SWAGGER_JSON = "swagger.json";

    private String etag = UUID.randomUUID().toString();

    @NonNull
    OpenapiModel openapiModel;

    @NonNull
    Bundle bundle;

    @NonNull
    String swaggerServletUrl;

    @NonNull
    String apiServletBaseUrl;

    private final LoadingCache<String, Optional<URL>> urlCache =
            CacheBuilder.newBuilder()
                    .maximumSize(CACHE_SIZE)
                    .expireAfterAccess(CACHE_EXPIRATION_MINUTES, TimeUnit.MINUTES)
                    .build(new CacheLoader<String, Optional<URL>>() {
                        @Override
                        public Optional<URL> load(String path) {
                            Optional<URL> url = ofNullable(bundle.getResource(path));
                            return url;
                        }
                    });

    Map<String, String> mimetypeMap = ImmutableMap.<String, String>builder()
            .put("html", TEXT_HTML)
            .put("png", IMAGE_PNG)
            .put("css", TEXT_CSS)
            .put("js", APPLICATION_JAVASCRIPT)
            .put("json", APPLICATION_JSON).build();


    private final Map<String, Function<ContentProcessorInfo, Void>> processorsByMimeType = ImmutableMap.of(
            APPLICATION_JAVASCRIPT, processCopy(),
            APPLICATION_JSON, processJsonCopy(),
            TEXT_HTML, processCopy(),
            TEXT_CSS, processCopy(),
            IMAGE_PNG, processCopy());

    @Override
    public void init() throws ServletException {
        super.init();
    }

    @Override
    public void doGet(HttpServletRequest request,
                      HttpServletResponse response)
            throws IOException {

        log.info(String.format("Method: %s Server: %s Port: %d ContextPath: %s ServletPath: %s PathInfo: %s RequestURI: %s RequestURL: %s",
                request.getMethod(), request.getServerName(), request.getServerPort(), request.getContextPath(), request.getServletPath(),
                request.getPathInfo(), request.getRequestURI(), request.getRequestURL()));

        String path = getRelativeUrl(request, swaggerServletUrl);
        if (isNullOrEmpty(path) || path.equalsIgnoreCase(SLASH)) {
            redirectToIndex(request, response);
            return;
        }

        // Checking last modification header. If the bundle hasn't been modified, the browser have to use
        if (request.getHeader(IF_NONE_MATCH) != null) {
            if (request.getHeader(IF_NONE_MATCH).equals(etag)) {
                response.setStatus(HttpServletResponse.SC_NOT_MODIFIED);
                return;
            }
        }

        Optional<PushbackInputStream> inputStream = Optional.empty();
        boolean gzipped = false;
        boolean isIndexHtmlFile = false;
        HttpServletResponse responseWrapped = response;

        // GZip if available
        if (acceptsGZipEncoding(request)) {
            responseWrapped.addHeader(CONTENT_ENCODING, GZIP);
            responseWrapped = new GZipServletResponseWrapper(response);
            gzipped = true;
        }

        try {

            // If path ends with swagger.json, get the endpoint name from it
            if (path.endsWith(SWAGGER_JSON)) {
                File file = new File(path);
                String endpointName = file.getParentFile().getName();

                Optional<API> endpoint = getEndpoints()
                        .filter(s -> s.getInfo().getTitle().equalsIgnoreCase(endpointName))
                        .findFirst();

                if (endpoint.isPresent()) {
                    log.info("Endpoint found: " + endpointName);
                    Swagger swagger = OpenAPIExporter.convertModelToOpenAPI(endpoint.get());

                    final int serverPort = request.getServerPort();
                    if ((serverPort == 80) || (serverPort == 443)) {
                        swagger.setHost(request.getServerName());
                    } else {
                        swagger.setHost(request.getServerName() + ":" + serverPort);

                    }
                    swagger.setSchemes(ImmutableList.of(Scheme.forValue(request.getScheme())));
                    swagger.setBasePath(apiServletBaseUrl + SLASH + openapiModel.getName());

                    String swaggerJson = Json.pretty().writeValueAsString(swagger);
                    inputStream = Optional.of(
                            new PushbackInputStream(
                                    new ByteArrayInputStream(swaggerJson.getBytes(StandardCharsets.UTF_8))));

                } else {
                    log.info("Endpoint not found: " + endpointName);
                    responseWrapped.sendError(HttpServletResponse.SC_NOT_FOUND, NOT_FOUND);
                }

            } else {
                // Get path from bundle
                inputStream = getBundleContent(path);
            }

            // If not found, go upper to find index
            if (!inputStream.isPresent()) {
                inputStream = getFirstMatchingIndexOnPath(path);
                if (!inputStream.isPresent()) {
                    responseWrapped.sendError(HttpServletResponse.SC_NOT_FOUND, NOT_FOUND);
                    return;
                }
            }

            // If URL is invalid, means there is no data on stream, go upper.
            if (!isStreamAvailable(inputStream.get())) {
                // Loading index
                if (path.endsWith(SLASH)) {
                    inputStream = getBundleContent(path + INDEX_HTML);
                    isIndexHtmlFile = true;
                    if (!inputStream.isPresent() || !isStreamAvailable(inputStream.get())) {
                        responseWrapped.sendError(HttpServletResponse.SC_NOT_FOUND, NOT_FOUND);
                        return;
                    }
                } else {
                    responseWrapped.sendRedirect(getBaseUrl(request) + path + SLASH);
                    return;
                }
            }

            String extension = Files.getFileExtension(isIndexHtmlFile ? INDEX_HTML : path);

            String contentType = mimetypeMap.get(extension);
            if (contentType == null) {
                contentType = APPLICATION_OCTET_STREAM;
            }
            responseWrapped.setContentType(contentType);
            responseWrapped.setCharacterEncoding(Charsets.UTF_8.name());

            log.info("Content type of " + path + " is " + contentType);

            ContentProcessorInfo ci = ContentProcessorInfo.builder()
                    .path(path)
                    .request(request)
                    .response(responseWrapped)
                    .stream(inputStream.get()).build();

            if (path.endsWith(INDEX_HTML) || path.endsWith(SWAGGER_JSON)) {
                setCacheHeader(responseWrapped, false, true, true);
                processSimpleTemplating().apply(ci);
            } else if (ofNullable(contentType).isPresent()
                    && ofNullable(processorsByMimeType.get(contentType)).isPresent()) {
                if (contentType.equals(IMAGE_PNG) || contentType.equals(TEXT_CSS) || contentType.equals(APPLICATION_JSON)) {
                    setCacheHeader(responseWrapped, true, false, false);
                } else {
                    setCacheHeader(responseWrapped, false, true, true);
                }
                processorsByMimeType.get(contentType).apply(ci);
            } else {
                setCacheHeader(responseWrapped, false, true, false);
                processCopy().apply(ci);
            }

        } finally {
            Closeables.closeQuietly(inputStream.orElse(null));
            if (gzipped) {
                ((GZipServletResponseWrapper) responseWrapped).close();
            }
        }
    }

    private void redirectToIndex(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String url = response.encodeRedirectURL(request.getContextPath()) + swaggerServletUrl + SLASH + INDEX_HTML;
        log.info("Redirect to: " + url);
        response.sendRedirect(url);
    }

    private boolean acceptsGZipEncoding(HttpServletRequest httpRequest) {
        String acceptEncoding = httpRequest.getHeader(ACCEPT_ENCODING);
        return acceptEncoding != null && acceptEncoding.indexOf(GZIP) != -1;
    }

    private Optional<PushbackInputStream> getBundleContent(List<String> pathes) throws IOException {
        for (String path : pathes) {
            Optional<PushbackInputStream> bundleContent = getBundleContent(path);
            if (bundleContent.isPresent()) {
                return bundleContent;
            }
        }
        return Optional.empty();
    }

    @SneakyThrows(ExecutionException.class)
    private Optional<PushbackInputStream> getBundleContent(String path) throws IOException {
        String pathFixed = path.replaceAll(BACKSLASH, SLASH);
        Optional<URL> url = urlCache.get(pathFixed);
        if (!url.isPresent()) {
            return Optional.empty();
        } else {
            return Optional.of(new PushbackInputStream(url.get().openStream()));
        }
    }

    private Optional<PushbackInputStream> getFirstMatchingIndexOnPath(String path) throws IOException {
        // If content not found we searching for index upside - Have to set as parameter
        File f = new File(path);
        String fname = f.getName();
        Optional<PushbackInputStream> is = Optional.empty();
        while (!is.isPresent() && f != null && !fname.contains(DOT)) {
            f = f.getParentFile();
            if (f != null) {
                is = getBundleContent(f.toString() + SLASH + INDEX_HTML);
            }
        }
        return is;
    }

    private boolean isStreamAvailable(PushbackInputStream pushbackInputStream) throws IOException {
        int r = pushbackInputStream.read();
        if (r == -1) {
            pushbackInputStream.close();
            return false;
        } else {
            pushbackInputStream.unread(r);
            return true;
        }
    }

    private Function<ContentProcessorInfo, Void> processCopy() {
        return info -> {
            try {
                ByteStreams.copy(info.getStream(), info.getResponse().getOutputStream());
            } catch (IOException e) {
                log.warn("ProcessCopy", e);
            }
            return null;
        };
    }

    private Function<ContentProcessorInfo, Void> processJsonCopy() {
        return info -> {
            try {
                ByteStreams.copy(new JsonInputStream(info.getStream()), info.getResponse().getOutputStream());
            } catch (IOException e) {
                log.warn("ProcessJsonCopy", e);
            }
            return null;
        };
    }

    @SuppressWarnings("checkstyle:anoninnerlength")
    private Function<ContentProcessorInfo, Void> processSimpleTemplating() {
        return info -> {

            // Scripting parameters
            ImmutableMap.Builder<String, String> parameterBuilder = ImmutableMap.<String, String>builder();
            parameterBuilder.put("rootUrl", getBaseUrl(info.getRequest()));
            parameterBuilder.put("path", info.getPath());
            parameterBuilder.put("servletPath", info.getRequest().getServletPath());
            parameterBuilder.put("JSON_LIST",
                    getEndpoints()
                    .map(s -> "{name: \"" + s.getInfo().getTitle()
                            + "\", url: \"" + swaggerServletUrl +
                            SLASH + s.getInfo().getTitle() + SLASH + "swagger.json\"}")
                    .collect(Collectors.joining(",")));

            try {
                CharStreams.copy(new TemplateTokenReplaceReader(
                        new InputStreamReader(info.getStream(), Charset.forName(Charsets.UTF_8.name())),
                        new MapTokenResolver(parameterBuilder.build())
                ), info.getResponse().getWriter());
            } catch (IOException e) {
                log.warn("ProcessTemplate", e);
            }
            return null;
        };
    }

    private Stream<API> getEndpoints() {
        // Scripting parameters
        return OpenapiModelResourceSupport
                .openapiModelResourceSupportBuilder()
                .resourceSet(openapiModel.getResourceSet())
                .build().getStreamOfOpenapiAPI();
    }

    private void setCacheHeader(HttpServletResponse response,
                                boolean usePublicCacheControl,
                                boolean useNoCacheControl,
                                boolean useETag) {
        if (useNoCacheControl) {
            response.setHeader("Cache-Control", "no-cache");
        } else if (usePublicCacheControl) {
            response.setHeader("Cache-Control", "public, max-age=31536000");
        }
        if (useETag) {
            response.setHeader(ETAG, etag);
        }
    }

}
