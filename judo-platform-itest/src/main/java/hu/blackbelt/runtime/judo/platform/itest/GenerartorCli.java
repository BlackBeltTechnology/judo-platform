package hu.blackbelt.runtime.judo.platform.itest;

import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.Class;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.JarURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.*;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@CommandLine.Command(name = "generate", mixinStandardHelpOptions = true, version = "1.0",
        description = "Generates ESM test models.")
@Slf4j
public class GenerartorCli implements Callable {

    @CommandLine.Option(
            names = { "-mf", "--modelFilter" },
            paramLabel = "Model name prefix",
            description = "Model name prefix to filter")
    String modelFilter;

    @CommandLine.Option(
            names = { "-t", "--threads" },
            paramLabel = "Threads",
            description = "Run in parallel threads")
    Integer threads = 4;

    @CommandLine.Option(
            names = {"-D", "--define"},
            paramLabel = "key=value",
            description = "Define properties (repeatable)")
    Map<String, String> defs = new LinkedHashMap<>();

    @CommandLine.Option(
            names = { "-o", "--output" },
            paramLabel = "Output directory",
            description = "The output directory where the files written")
    String output;

    @CommandLine.Parameters(
            arity = "0..*",
            paramLabel = "Tests",
            description = "one / multiple / all models to generate")
    String[] models;

    private static final Pattern TOKEN = Pattern.compile("[^\\s,]+"); // runs of non-space, non-comma

    public static List<String> extractWords(List<String> lines) {
        return lines.stream()
                .filter(Objects::nonNull)
                .flatMap(s -> {
                    Matcher m = TOKEN.matcher(s);
                    List<String> tokens = new ArrayList<>();
                    while (m.find()) tokens.add(m.group());
                    return tokens.stream();
                })
                .collect(Collectors.toList());
    }
    @Override
    public Object call() throws Exception {
        List<String> modules = extractWords(Stream.of(Objects.requireNonNullElseGet(models, () -> new String[]{})).toList());
        log.info("Processing models: " + modules.stream().collect(Collectors.joining(" ")));
        Generator.modelRoot = output;
        invokeGenerateBulk(modules);
        return 0;
    }

    public static void main(String... args) {
        log.debug("ARGS: " + Arrays.toString(args));
        long nulls = Arrays.stream(args).filter(Objects::isNull).count();
        if (nulls > 0) {
            log.warn("Args contains " + nulls + " null(s)");
        }
        String[] safeArgs = Arrays.stream(args)
                .filter(Objects::nonNull)          // drop nulls
                .toArray(String[]::new);

        int exitCode = new CommandLine(new GenerartorCli()).execute(safeArgs);
        System.exit(exitCode);
    }
    /**
     * Loads a class (by simple name) from the same package as this class,
     * finds exactly one static no-arg method whose name starts with "generate",
     * and invokes it via reflection.
     *
     * @param simpleClassName simple (unqualified) name of the class to load
     * @return the return value of the invoked generate* method (may be null)
     * @throws IllegalArgumentException if the class cannot be found
     * @throws IllegalStateException if none or multiple matching methods are found, or invocation fails
     */
    public Object invokeGenerate(String simpleClassName) {
        // Resolve FQCN within the same package as this class
        Package pkg = GenerartorCli.class.getPackage();
        String packageName = (pkg != null) ? pkg.getName() : "";
        String fqcn = packageName.isEmpty() ? simpleClassName : packageName + "." + simpleClassName;

        final Class<?> target;
        try {
            target = Class.forName(fqcn);
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException(
                    "No class named '" + fqcn + "' found in package '" + packageName + "'.", e);
        }

        // Find static no-arg methods starting with "generate"
        List<Method> candidates = Arrays.stream(target.getDeclaredMethods())
                .filter(m -> Modifier.isStatic(m.getModifiers()))
                .filter(m -> m.getName().startsWith("generate"))
                .filter(m -> m.getParameterCount() == 0)
                .collect(Collectors.toList());

        if (candidates.isEmpty()) {
            throw new IllegalStateException(
                    "No static no-arg method starting with 'generate' found in " + fqcn + ".");
        }
        if (candidates.size() > 1) {
            String found = candidates.stream()
                    .map(Method::toGenericString)
                    .collect(Collectors.joining("\n  "));
            throw new IllegalStateException(
                    "Multiple static no-arg 'generate*' methods found in " + fqcn + ":\n  " + found);
        }

        Map params = new HashMap();
        params.putAll(defs);
        params.put("modelName", simpleClassName);
        params.put("packageName", simpleClassName
                .replaceAll("_", "")
                .toLowerCase());

        saveModelPomFromTemplate(
                output + "/" + simpleClassName + "/pom.xml", params
        );


        Method method = candidates.get(0);
        try {
            method.setAccessible(true); // allow non-public
            return method.invoke(null);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Failed to invoke " + method.toGenericString() + ".", e);
        }
    }

    /**
     * Discovers classes in the same package as this class whose simple names start with 'modelFilter'.
     * Works for classes loaded from directories and JARs. Only top-level classes (no '$').
     */
    private List<String> discoverCrudClassesInSamePackage() {
        log.info("Discovering modules with given prefix: " + modelFilter);
        Package pkg = GenerartorCli.class.getPackage();
        String packageName = (pkg != null) ? pkg.getName() : "";
        String packagePath = packageName.replace('.', '/');

        Set<String> found = new LinkedHashSet<>();
        try {
            ClassLoader cl = Thread.currentThread().getContextClassLoader();
            if (cl == null) cl = GenerartorCli.class.getClassLoader();
            Enumeration<URL> resources = (packagePath.isEmpty())
                    ? cl.getResources("") // default package: scan classpath roots
                    : cl.getResources(packagePath);

            while (resources.hasMoreElements()) {
                URL url = resources.nextElement();
                String protocol = url.getProtocol();

                if ("file".equals(protocol)) {
                    File dir = new File(URLDecoder.decode(url.getPath(), StandardCharsets.UTF_8.name()));
                    if (dir.isDirectory()) {
                        File[] files = dir.listFiles((d, name) -> name.endsWith(".class"));
                        if (files != null) {
                            for (File f : files) {
                                String simple = f.getName();
                                simple = simple.substring(0, simple.length() - ".class".length());
                                if (simple.indexOf('$') >= 0) continue; // skip inner classes
                                if (modelFilter.endsWith("*")) {
                                    if (simple.startsWith(modelFilter.substring(0, modelFilter.length() - 1))) {
                                        found.add(simple);
                                    }
                                } else if (modelFilter.equals(simple)) {
                                    found.add(simple);
                                }
                            }
                        }
                    }
                } else if ("jar".equals(protocol)) {
                    try {
                        JarURLConnection conn = (JarURLConnection) url.openConnection();
                        try (JarFile jar = conn.getJarFile()) {
                            String prefix = packagePath.isEmpty() ? "" : (packagePath + "/");
                            for (JarEntry entry : Collections.list(jar.entries())) {
                                String name = entry.getName();
                                if (entry.isDirectory() || !name.endsWith(".class")) continue;
                                if (!name.startsWith(prefix)) continue;

                                // Ensure it's EXACTLY in this package (no subpackages)
                                String remainder = name.substring(prefix.length());
                                if (remainder.contains("/")) continue;

                                String simple = remainder.substring(0, remainder.length() - ".class".length());
                                if (simple.indexOf('$') >= 0) continue; // skip inner classes
                                if (modelFilter.endsWith("*")) {
                                    if (simple.startsWith(modelFilter.substring(0, modelFilter.length() - 1))) {
                                        found.add(simple);
                                    }
                                } else if (modelFilter.equals(simple)) {
                                    found.add(simple);
                                }
                            }
                        }
                    } catch (IOException e) {
                        // Skip problematic JARs but continue scanning others
                    }
                }
            }
        } catch (IOException e) {
            // fall through with whatever we found so far
        }

        log.info("Found: " + found.stream().collect(Collectors.joining(" ")));

        return new ArrayList<>(found);
    }

    /**
     * Invokes {@link #invokeGenerate(String)} for each provided simple class name
     * using a parallel executor limited to 4 threads. If {@code simpleClassNames}
     * is null or empty, it discovers all classes in the same package whose simple
     * names start with 'modelFilter' and invokes those instead.
     *
     * @param simpleClassNames list of simple class names (same package as this class), or null/empty to auto-discover "CRUD_*"
     * @return map from simple class name to returned value of its single generate* method
     * @throws IllegalStateException if any invocation fails, or if discovery finds none
     */
    public Map<String, Object> invokeGenerateBulk(List<String> simpleClassNames) {
        List<String> targets = (simpleClassNames == null || simpleClassNames.isEmpty())
                ? discoverCrudClassesInSamePackage()
                : new ArrayList<>(simpleClassNames);

        if (targets.isEmpty()) {
            throw new IllegalStateException("No target classes to process (no inputs and no classes starting with '" + modelFilter + "' found).");
        }

        // Preserve input order in results
        Map<String, Object> results = new LinkedHashMap<>();
        List<Throwable> failures = new ArrayList<>();

        int poolSize = Math.min(threads, Math.max(threads, targets.size()));
        ExecutorService pool = Executors.newFixedThreadPool(poolSize);
        try {
            List<Callable<AbstractMap.SimpleEntry<String, Object>>> tasks = new ArrayList<>(targets.size());
            for (String name : targets) {
                tasks.add(() -> new AbstractMap.SimpleEntry<>(name, invokeGenerate(name)));
            }
            List<Future<AbstractMap.SimpleEntry<String, Object>>> futures = pool.invokeAll(tasks);
            for (Future<AbstractMap.SimpleEntry<String, Object>> f : futures) {
                try {
                    AbstractMap.SimpleEntry<String, Object> e = f.get();
                    results.put(e.getKey(), e.getValue());
                } catch (ExecutionException ex) {
                    failures.add(ex.getCause() != null ? ex.getCause() : ex);
                }
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Bulk invocation interrupted.", ie);
        } finally {
            pool.shutdownNow();
        }

        if (!failures.isEmpty()) {
            IllegalStateException ise = new IllegalStateException(
                    "One or more generate* invocations failed: " +
                            failures.stream().map(Throwable::toString).collect(Collectors.joining(" | ")));
            failures.forEach(ise::addSuppressed);
            throw ise;
        }

        saveReactorPomFromTemplate(
                output + "/pom.xml",
                targets, defs
        );

        return results;
    }

    /**
     * Loads 'pom-template.xml' from the classpath root, replaces tokens of the form
     * @@variableName@@ using the provided map, and writes the result to {@code outputFileName}.
     * Unprovided tokens remain unchanged.
     *
     * @param outputFileName file name (or path) to write the rendered template
     * @param params mapping of variableName -> value used to replace @@variableName@@
     * @return the path to the written file
     */
    public Path saveModelPomFromTemplate(String outputFileName, Map<String, String> params) {
        if (outputFileName == null || outputFileName.isBlank()) {
            throw new IllegalArgumentException("outputFileName must not be null/blank.");
        }
        Map<String, String> safeParams = (params == null) ? Map.of() : params;

        // Load template from classpath root
        InputStream in = null;
        try {
            ClassLoader cl = Thread.currentThread().getContextClassLoader();
            if (cl != null) in = cl.getResourceAsStream("pom-template.xml");
            if (in == null) in = GenerartorCli.class.getClassLoader().getResourceAsStream("pom-template.xml");
            if (in == null) {
                throw new IllegalStateException("Resource 'pom-template.xml' not found on classpath root.");
            }

            String template;
            try (InputStream is = in) {
                template = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }

            String rendered = template;
            for (Map.Entry<String, String> e : safeParams.entrySet()) {
                if (e.getKey() == null) continue;
                String token = "@@" + e.getKey() + "@@";
                String value = (e.getValue() == null) ? "" : e.getValue();
                rendered = rendered.replace(token, value);
            }

            Path out = Paths.get(outputFileName);
            if (out.getParent() != null) {
                Files.createDirectories(out.getParent());
            }
            Files.writeString(out, rendered, StandardCharsets.UTF_8);
            return out;

        } catch (IOException ioe) {
            throw new IllegalStateException("Failed to read template or write output file.", ioe);
        }
    }

    /**
     * Convenience overload that accepts assignments like "name=value".
     * Later duplicates win. Invalid items (missing '=') cause an IllegalArgumentException.
     */
    public Path saveModelPomFromTemplate(String outputFileName, String... assignments) {
        Map<String, String> map = new LinkedHashMap<>();
        if (assignments != null) {
            for (String s : assignments) {
                if (s == null) continue;
                int eq = s.indexOf('=');
                if (eq <= 0) {
                    throw new IllegalArgumentException(
                            "Invalid assignment (expected name=value): " + s);
                }
                String name = s.substring(0, eq).trim();
                String value = s.substring(eq + 1); // keep value as-is (may contain '=')
                map.put(name, value);
            }
        }
        return saveModelPomFromTemplate(outputFileName, map);
    }

    /**
     * Creates a Maven reactor (aggregator) pom.xml that lists the given modules.
     * It first tries to load "pom-reactor-template.xml" from the classpath root.
     * Tokens in the template use @@name@@ (e.g., @@groupId@@, @@artifactId@@, @@version@@, @@modules@@).
     * If the template is not found, a built-in default template is used.
     *
     * Recognized tokens:
     *   - @@groupId@@     (defaults to "com.example" if not provided)
     *   - @@artifactId@@  (defaults to "reactor-parent" if not provided)
     *   - @@version@@     (defaults to "1.0.0-SNAPSHOT" if not provided)
     *   - @@modules@@     (auto-generated from moduleNames)
     *
     * @param outputFileName output file path for the generated POM
     * @param moduleNames list of module directory names to include under <modules>
     * @param params optional extra replacements (e.g., groupId, artifactId, version)
     * @return path to the written pom
     */
    public static Path saveReactorPomFromTemplate(String outputFileName,
                                                  List<String> moduleNames,
                                                  Map<String, String> params) {
        if (outputFileName == null || outputFileName.isBlank()) {
            throw new IllegalArgumentException("outputFileName must not be null/blank.");
        }
        if (moduleNames == null || moduleNames.isEmpty()) {
            throw new IllegalArgumentException("moduleNames must not be null/empty.");
        }

        // Build the <modules> content
        String modulesXml = moduleNames.stream()
                .map(GenerartorCli::escapeXml)
                .map(m -> "    <module>" + m + "</module>")
                .collect(java.util.stream.Collectors.joining(System.lineSeparator()));

        // Load template or use default
        String template = null;
        try (InputStream in1 = getResource("pom-reactor-template.xml")) {
            if (in1 != null) {
                template = new String(in1.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            }
        } catch (IOException ignore) { /* fall back */ }

        // Prepare replacements (defaults + overrides)
        Map<String, String> map = new LinkedHashMap<>();
        if (params != null) map.putAll(params);
        map.put("modules", modulesXml);

        // Apply and write
        String rendered = replaceTokens(template, map);
        try {
            Path out = java.nio.file.Paths.get(outputFileName);
            if (out.getParent() != null) {
                java.nio.file.Files.createDirectories(out.getParent());
            }
            java.nio.file.Files.writeString(out, rendered, java.nio.charset.StandardCharsets.UTF_8);
            return out;
        } catch (IOException ioe) {
            throw new IllegalStateException("Failed to write reactor pom to: " + outputFileName, ioe);
        }
    }

    /**
     * Overload that accepts "name=value" assignments for params (e.g., groupId, artifactId, version).
     */
    public static Path saveReactorPomFromTemplate(String outputFileName,
                                                  List<String> moduleNames,
                                                  String... assignments) {
        Map<String, String> map = new LinkedHashMap<>();
        if (assignments != null) {
            for (String s : assignments) {
                if (s == null) continue;
                int eq = s.indexOf('=');
                if (eq <= 0) {
                    throw new IllegalArgumentException("Invalid assignment (expected name=value): " + s);
                }
                String name = s.substring(0, eq).trim();
                String value = s.substring(eq + 1);
                map.put(name, value);
            }
        }
        return saveReactorPomFromTemplate(outputFileName, moduleNames, map);
    }

    private static InputStream getResource(String name) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        InputStream in = (cl != null) ? cl.getResourceAsStream(name) : null;
        if (in == null) in = GenerartorCli.class.getClassLoader().getResourceAsStream(name);
        return in;
    }

    private static String replaceTokens(String template, Map<String, String> params) {
        String out = template;
        if (params != null) {
            for (Map.Entry<String, String> e : params.entrySet()) {
                if (e.getKey() == null) continue;
                String token = "@@" + e.getKey() + "@@";
                String value = (e.getValue() == null) ? "" : e.getValue();
                out = out.replace(token, value);
            }
        }
        return out;
    }

    private static String escapeXml(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&apos;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    static void assertTrue(boolean logical) {
        if (!logical) {
            throw new IllegalStateException();
        }
    }

    static void assertTrue(boolean logical, String display) {
        if (!logical) {
            throw new IllegalStateException(display);
        }
    }

    static void fail() {
        throw new IllegalStateException();
    }

    static void fail(String entry, Exception e) {
        throw new IllegalStateException(entry, e);
    }
}
