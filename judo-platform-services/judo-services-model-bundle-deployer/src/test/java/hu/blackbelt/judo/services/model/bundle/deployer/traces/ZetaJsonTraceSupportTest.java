package hu.blackbelt.judo.services.model.bundle.deployer.traces;

/*-
 * #%L
 * JUDO Services Model Bundle Deployer
 * %%
 * Copyright (C) 2018 - 2026 BlackBelt Technology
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
import hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel;
import hu.blackbelt.judo.tatami.asm2keycloak.Asm2KeycloakWork;
import hu.blackbelt.judo.tatami.asm2rdbms.Asm2RdbmsWork;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.psm2asm.Psm2AsmWork;
import hu.blackbelt.model.northwind.Demo;
import org.eclipse.emf.ecore.EObject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.LoadArguments.asmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.SaveArguments.asmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.loadAsmModel;
import static hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel.LoadArguments.keycloakLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel.SaveArguments.keycloakSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel.loadKeycloakModel;
import static hu.blackbelt.judo.meta.psm.runtime.PsmModel.LoadArguments.psmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.psm.runtime.PsmModel.SaveArguments.psmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.psm.runtime.PsmModel.loadPsmModel;
import static hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel.LoadArguments.rdbmsLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel.SaveArguments.rdbmsSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel.buildRdbmsModel;
import static hu.blackbelt.judo.meta.rdbmsDataTypes.support.RdbmsDataTypesModelResourceSupport.registerRdbmsDataTypesMetamodel;
import static hu.blackbelt.judo.meta.rdbmsNameMapping.support.RdbmsNameMappingModelResourceSupport.registerRdbmsNameMappingMetamodel;
import static hu.blackbelt.judo.meta.rdbmsRules.support.RdbmsTableMappingRulesModelResourceSupport.registerRdbmsTableMappingRulesMetamodel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Model bundles generated on the Zeta path carry JSON traces (tatami {@code TransformationTrace.saveToJson});
 * the deployer must load them like the XMI ones (judo-platform-itest failed with "Content is not allowed in prolog").
 * See change: split-etl-artifacts.
 */
class ZetaJsonTraceSupportTest {

    private static final String MODEL = "demo";
    private static final String DIALECT = "hsqldb";

    @TempDir
    static File dir;

    static Map<String, TreeSet<String>> expectedRdbmsTrace;
    static Map<String, TreeSet<String>> expectedKeycloakTrace;
    static Map<String, TreeSet<String>> expectedPsm2AsmTrace;

    @BeforeAll
    static void generateZetaModelBundleContent() throws Exception {
        PsmModel psmModel = new Demo().fullDemo();
        TransformationContext ctx = new TransformationContext(MODEL);
        ctx.put(psmModel);
        new Psm2AsmWork(ctx).execute();
        new Asm2RdbmsWork(ctx, DIALECT).execute();
        new Asm2KeycloakWork(ctx).execute();

        AsmModel asmModel = ctx.getByClass(AsmModel.class).orElseThrow();
        hu.blackbelt.judo.tatami.psm2asm.Psm2AsmTransformationTrace psm2AsmTrace =
                ctx.getByClass(hu.blackbelt.judo.tatami.psm2asm.Psm2AsmTransformationTrace.class).orElseThrow();
        assertTrue(psm2AsmTrace.isZetaTrace(), "default mode must produce a Zeta psm2asm trace");
        psmModel.savePsmModel(psmSaveArgumentsBuilder().validateModel(false).file(file("psm.model")));
        psm2AsmTrace.save(file("psm2asm.model"));
        expectedPsm2AsmTrace = byFragment(psm2AsmTrace.getTransformationTrace());
        RdbmsModel rdbmsModel = Asm2RdbmsWork.getRdbmsModel(ctx, DIALECT).orElseThrow();
        KeycloakModel keycloakModel = ctx.getByClass(KeycloakModel.class).orElseThrow();
        hu.blackbelt.judo.tatami.asm2rdbms.Asm2RdbmsTransformationTrace rdbmsTrace =
                Asm2RdbmsWork.getAsm2RdbmsTrace(ctx, DIALECT).orElseThrow();
        hu.blackbelt.judo.tatami.asm2keycloak.Asm2KeycloakTransformationTrace keycloakTrace =
                ctx.getByClass(hu.blackbelt.judo.tatami.asm2keycloak.Asm2KeycloakTransformationTrace.class).orElseThrow();
        assertTrue(keycloakTrace.isZetaTrace(), "default mode must produce a Zeta asm2keycloak trace");

        // Same files and save calls as tatami DefaultWorkflowSave.
        asmModel.saveAsmModel(asmSaveArgumentsBuilder().validateModel(false).file(file("asm.model")));
        rdbmsModel.saveRdbmsModel(rdbmsSaveArgumentsBuilder().validateModel(false).file(file("rdbms_" + DIALECT + ".model")));
        keycloakModel.saveKeycloakModel(keycloakSaveArgumentsBuilder().validateModel(false).file(file("keycloak.model")));
        rdbmsTrace.save(file("asm2rdbms_" + DIALECT + ".model"));
        keycloakTrace.save(file("asm2keycloak.model"));

        expectedRdbmsTrace = byFragment(rdbmsTrace.getTransformationTrace());
        expectedKeycloakTrace = byFragment(keycloakTrace.getTransformationTrace());
    }

    @Test
    void zetaTraceFilesAreDetectedAsJsonAndXmiIsNot() throws Exception {
        // asm2keycloak keeps the Zeta trace (saved as JSON); asm2rdbms converts to the legacy map (saved as XMI).
        try (BufferedInputStream is = ZetaJsonTraceSupport.markable(new FileInputStream(file("asm2rdbms_" + DIALECT + ".model")))) {
            assertFalse(ZetaJsonTraceSupport.isJson(is));
        }
        try (BufferedInputStream is = ZetaJsonTraceSupport.markable(new FileInputStream(file("asm2keycloak.model")))) {
            assertTrue(ZetaJsonTraceSupport.isJson(is));
            assertEquals('{', firstNonBlank(is), "isJson must not consume the stream");
        }
        byte[] xmi = "\uFEFF  <?xml version=\"1.0\"?><xmi:XMI/>".getBytes(StandardCharsets.UTF_8);
        assertFalse(ZetaJsonTraceSupport.isJson(ZetaJsonTraceSupport.markable(new ByteArrayInputStream(xmi))));
    }

    @Test
    void asm2RdbmsZetaTraceLoadsLikeTheInMemoryTrace() throws Exception {
        AsmModel asmModel = loadAsm();
        RdbmsModel rdbmsModel = buildRdbmsModel().build();
        registerRdbmsNameMappingMetamodel(rdbmsModel.getResourceSet());
        registerRdbmsDataTypesMetamodel(rdbmsModel.getResourceSet());
        registerRdbmsTableMappingRulesMetamodel(rdbmsModel.getResourceSet());
        try (InputStream is = new FileInputStream(file("rdbms_" + DIALECT + ".model"))) {
            rdbmsModel.loadResource(rdbmsLoadArgumentsBuilder().inputStream(is));
        }

        Asm2RdbmsTransformationTrace loaded;
        try (InputStream is = new FileInputStream(file("asm2rdbms_" + DIALECT + ".model"))) {
            loaded = Asm2RdbmsTransformationTrace.fromModelsAndTrace(MODEL, asmModel, rdbmsModel, is);
        }

        assertFalse(expectedRdbmsTrace.isEmpty(), "Northwind demo must produce an asm2rdbms trace");
        assertEquals(expectedRdbmsTrace, byFragment(loaded.getTransformationTrace()));
    }

    @Test
    void asm2KeycloakZetaTraceLoadsLikeTheInMemoryTrace() throws Exception {
        AsmModel asmModel = loadAsm();
        KeycloakModel keycloakModel;
        try (InputStream is = new FileInputStream(file("keycloak.model"))) {
            keycloakModel = loadKeycloakModel(keycloakLoadArgumentsBuilder().name(MODEL).inputStream(is));
        }

        Asm2KeycloakTransformationTrace loaded;
        try (InputStream is = new FileInputStream(file("asm2keycloak.model"))) {
            loaded = Asm2KeycloakTransformationTrace.fromModelsAndTrace(MODEL, asmModel, keycloakModel, is);
        }

        assertEquals(expectedKeycloakTrace, byFragment(loaded.getTransformationTrace()));
    }

    /** A non-empty Zeta JSON trace: element ids must resolve against models reloaded from their files. */
    @Test
    void zetaJsonTraceResolvesAgainstReloadedModels() throws Exception {
        PsmModel psmModel;
        try (InputStream is = new FileInputStream(file("psm.model"))) {
            psmModel = loadPsmModel(psmLoadArgumentsBuilder().inputStream(is));
        }
        AsmModel asmModel = loadAsm();
        Map<EObject, List<EObject>> loaded;
        try (BufferedInputStream is = ZetaJsonTraceSupport.markable(new FileInputStream(file("psm2asm.model")))) {
            assertTrue(ZetaJsonTraceSupport.isJson(is));
            loaded = ZetaJsonTraceSupport.load(is, psmModel.getResourceSet(), asmModel.getResourceSet());
        }
        assertTrue(expectedPsm2AsmTrace.size() > 50, "psm2asm trace size=" + expectedPsm2AsmTrace.size());
        assertEquals(expectedPsm2AsmTrace, byFragment(loaded));
    }

    private static AsmModel loadAsm() throws Exception {
        try (InputStream is = new FileInputStream(file("asm.model"))) {
            return loadAsmModel(asmLoadArgumentsBuilder().inputStream(is));
        }
    }

    private static File file(String suffix) {
        return new File(dir, MODEL + "-" + suffix);
    }

    private static int firstNonBlank(InputStream is) throws Exception {
        int c;
        do {
            c = is.read();
        } while (c == 0xEF || c == 0xBB || c == 0xBF || Character.isWhitespace(c));
        return c;
    }

    /** Model-independent form: source fragment -> target fragments (fragments survive save/load). */
    private static Map<String, TreeSet<String>> byFragment(Map<EObject, List<EObject>> trace) {
        Map<String, TreeSet<String>> result = new TreeMap<>();
        trace.forEach((source, targets) -> {
            TreeSet<String> t = result.computeIfAbsent(fragment(source), k -> new TreeSet<>());
            targets.forEach(target -> t.add(fragment(target)));
        });
        result.values().removeIf(TreeSet::isEmpty);
        return result;
    }

    private static String fragment(EObject eObject) {
        return eObject.eClass().getName() + ":" + eObject.eResource().getURIFragment(eObject);
    }
}
