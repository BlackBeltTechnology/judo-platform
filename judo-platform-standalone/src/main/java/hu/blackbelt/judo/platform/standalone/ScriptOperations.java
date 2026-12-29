package hu.blackbelt.judo.platform.standalone;

/*-
 * #%L
 * JUDO Platform Standalone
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

import com.google.inject.Injector;
import hu.blackbelt.judo.dao.api.DAO;
import hu.blackbelt.judo.dao.api.IdentifierProvider;
import hu.blackbelt.judo.dispatcher.api.Dispatcher;
import hu.blackbelt.judo.dispatcher.api.VariableResolver;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.operation.utils.AbstractGeneratedScript;
import hu.blackbelt.judo.runtime.core.dispatcher.DispatcherFunctionRegistry;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.emf.ecore.EOperation;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

/**
 * The operations that are scripts in the model. Their classes are in a jar inside the jar of the model, which Karaf
 * installs as a bundle of its own.
 */
final class ScriptOperations implements AutoCloseable {

    private static final String DESCRIPTORS = "OSGI-INF/";
    private static final String DESCRIPTOR = ".xml";

    /** By the name of the operation in the model. */
    private final Map<String, AbstractGeneratedScript> scripts = new TreeMap<>();
    private Path jar;
    private URLClassLoader classes;

    private ScriptOperations() {
    }

    static ScriptOperations load(final String modelName, final AsmModel model, final ClassLoader loader) throws IOException {
        final ScriptOperations operations = new ScriptOperations();
        try (InputStream content = loader.getResourceAsStream("model/" + modelName + "-script2operation.jar")) {
            if (content != null) {
                operations.jar = Files.createTempFile(modelName + "-script2operation", ".jar");
                Files.copy(content, operations.jar, StandardCopyOption.REPLACE_EXISTING);
                operations.classes = new URLClassLoader(new URL[]{operations.jar.toUri().toURL()}, loader);
                operations.create(model);
            }
            return operations;
        } catch (IOException | RuntimeException | LinkageError e) {
            operations.close();
            throw e;
        }
    }

    private void create(final AsmModel model) throws IOException {
        final Map<String, String> operations = new HashMap<>();
        new AsmUtils(model.getResourceSet()).all(EOperation.class).forEach(operation -> operations.put(className(operation), AsmUtils.getOperationFQName(operation)));

        final String descriptors;
        try (JarFile file = new JarFile(jar.toFile())) {
            descriptors = file.getManifest().getMainAttributes().getValue("Service-Component");
        }
        if (descriptors == null) {
            return;
        }
        for (String descriptor : descriptors.trim().split("\\s*,\\s*")) {
            final String name = descriptor.substring(DESCRIPTORS.length(), descriptor.length() - DESCRIPTOR.length());
            final String operation = operations.get(name);
            if (operation == null) {
                throw new IllegalStateException("The script " + name + " does not belong to an operation of the model");
            }
            try {
                scripts.put(operation, (AbstractGeneratedScript) classes.loadClass(name).getDeclaredConstructor().newInstance());
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("The script of the operation " + operation + " cannot be loaded", e);
            }
        }
    }

    /** The same names as in Script2JavaGenerator of judo-script-codegen: package and class are Java names, the class has a capital letter. */
    private static String className(final EOperation operation) {
        final String type = Arrays.stream(AsmUtils.getClassifierFQName(operation.getEContainingClass()).split("\\."))
                .map(AsmUtils::safeName).collect(Collectors.joining("."));
        return type + "." + AsmUtils.safeName(StringUtils.capitalize(operation.getName()));
    }

    int size() {
        return scripts.size();
    }

    void register(final Injector injector, final DispatcherFunctionRegistry registry) {
        scripts.forEach((operation, script) -> {
            script.setDao(injector.getInstance(DAO.class));
            script.setDispatcher(injector.getInstance(Dispatcher.class));
            script.setIdProvider(injector.getInstance(IdentifierProvider.class));
            script.setVariableResolver(injector.getInstance(VariableResolver.class));
            script.setAsmModel(injector.getInstance(AsmModel.class));
            registry.register(operation, script, true);
        });
    }

    @Override
    public void close() throws IOException {
        try {
            if (classes != null) {
                classes.close();
            }
        } finally {
            if (jar != null) {
                Files.deleteIfExists(jar);
            }
        }
    }
}
