package hu.blackbelt.judo.services.karaf.model.deployer;

/*-
 * #%L
 * JUDO Services Karaf Model Deployer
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

import com.google.common.collect.Maps;
import com.google.common.hash.HashCode;
import com.google.common.hash.Hashing;
import com.google.common.io.Files;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.support.EsmModelResourceSupport;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.psm.support.PsmModelResourceSupport;
import lombok.extern.slf4j.Slf4j;
import org.apache.felix.fileinstall.ArtifactInstaller;
import org.apache.felix.fileinstall.ArtifactListener;
import org.eclipse.emf.common.util.URI;
import org.osgi.framework.ServiceRegistration;
import org.osgi.framework.Version;
import org.osgi.framework.VersionRange;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferencePolicyOption;
import org.osgi.service.event.Event;
import org.osgi.service.event.EventAdmin;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;

import static com.google.common.base.Preconditions.checkState;

@Component(immediate = true, service = {ArtifactInstaller.class, ArtifactListener.class})
@Slf4j
public class ModelDeployer implements ArtifactInstaller {

    public static final String PSM = "psm";
    public static final String PSM_MODEL = "psm.model";
    public static final String ESM = "esm";
    public static final String ESM_MODEL = "esm.model";

    Map<String, HashCode> hashCodes = Maps.newConcurrentMap();
    Map<String, ServiceRegistration> modelRegistrations = Maps.newConcurrentMap();
    Map<String, String> modelNames = Maps.newConcurrentMap();

    ComponentContext componentContext;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    EventAdmin eventAdmin;

    String defaultAcceptedVersionRange = new VersionRange(
            VersionRange.LEFT_OPEN,
            new Version(1, 0, 0),
            new Version(99, 0, 0),
            VersionRange.RIGHT_CLOSED).toString();

    @Activate
    public void activate(ComponentContext componentContext) {
        this.componentContext = componentContext;
    }

    @Override
    public void install(File file) throws Exception {
        HashCode hc = Files.asByteSource(file).hash(Hashing.sha1());
        hashCodes.put(file.getAbsolutePath(), hc);

        if (file.getAbsolutePath().endsWith(PSM) || file.getAbsolutePath().endsWith(PSM_MODEL)) {
            log.info("Installing PSM Model: " + file.getAbsolutePath());
            if (modelRegistrations.containsKey(file.getAbsolutePath())) {
                log.warn("Some error occured, there is model registration for file: " + file.getAbsolutePath());
            }
            loadPsmModel(file);
        } else if (file.getAbsolutePath().endsWith(ESM) || file.getAbsolutePath().endsWith(ESM_MODEL)) {
            log.info("Installing ESM Model: " + file.getAbsolutePath());
            if (modelRegistrations.containsKey(file.getAbsolutePath())) {
                log.warn("Some error occured, there is model registration for file: " + file.getAbsolutePath());
            }
            loadEsmModel(file);
        }
    }

    @Override
    public void update(File file) throws Exception {
        if (hashCodes.containsKey(file.getAbsolutePath())) {
            HashCode hc = Files.asByteSource(file).hash(Hashing.sha1());
            if (!hc.equals(hashCodes.get(file.getAbsolutePath()))) {
                uninstall(file);
                install(file);
            } else {
                log.info("No hash changed for file: " + file.getAbsolutePath());
            }
        } else {
            log.warn("Some error occured, no hash for file: " + file.getAbsolutePath());
        }
    }

    @Override
    public void uninstall(File file) throws Exception {
        if (file.getAbsolutePath().endsWith(PSM) || file.getAbsolutePath().endsWith(PSM_MODEL) ||
                file.getAbsolutePath().endsWith(ESM) || file.getAbsolutePath().endsWith(ESM_MODEL)) {
            log.info("Uninstall ESM/PSM Model: " + file.getAbsolutePath());
            if (hashCodes.containsKey(file.getAbsolutePath())) {
                hashCodes.remove(file.getAbsolutePath());
            } else {
                log.warn("Some error occured, no hash for file: " + file.getAbsolutePath());
            }
            if (modelRegistrations.containsKey(file.getAbsolutePath())) {
                try {
                    modelRegistrations.get(file.getAbsolutePath()).unregister();
                } catch (IllegalStateException e) {
                    if (!e.getMessage().startsWith("Service already unregistered")) {
                        throw e;
                    }
                }
                modelRegistrations.remove(file.getAbsolutePath());
            } else {
                log.warn("Some error occured, no model registration for file: " + file.getAbsolutePath());
            }

            String modelName = modelNames.get(file.getAbsolutePath());
            eventAdmin.postEvent(createEvent(modelName, null, "UNDEPLOY"));
        }
    }

    @Override
    public boolean canHandle(File file) {
        if (file.getAbsolutePath().endsWith(PSM) || file.getAbsolutePath().endsWith(PSM_MODEL) ||
                file.getAbsolutePath().endsWith(ESM) || file.getAbsolutePath().endsWith(ESM_MODEL)) {
            return true;
        }
        return false;
    }

    void loadPsmModel(File file) throws IOException {
        log.info("Loading PSM Model file: " + file.getAbsoluteFile());

        try {
            PsmModelResourceSupport psmModelResourceSupport = PsmModelResourceSupport
                    .loadPsm(PsmModelResourceSupport.LoadArguments.psmLoadArgumentsBuilder()
                            .uri(URI.createFileURI(file.getAbsolutePath()))
                            .validateModel(true)
                            .build());

            checkState(psmModelResourceSupport.getStreamOfPsmNamespaceModel().count() < 2, "Multiple model nodes are presented in file - " + file.getAbsolutePath());
            checkState(psmModelResourceSupport.getStreamOfPsmNamespaceModel().count() == 1, "No model nodes are presented in file - " + file.getAbsolutePath());

            String modelName = psmModelResourceSupport.getStreamOfPsmNamespaceModel().findFirst().get().getName();
            modelNames.put(file.getAbsolutePath(), modelName);
            eventAdmin.postEvent(createEvent(modelName, "PSM", "DEPLOY"));

            PsmModel psmModel = PsmModel.buildPsmModel().psmModelResourceSupport(psmModelResourceSupport).build();

            log.info("Registering model: " + psmModel);

            ServiceRegistration<PsmModel> modelServiceRegistration =
                    componentContext.getBundleContext().registerService(PsmModel.class, psmModel, psmModel.toDictionary());
            modelRegistrations.put(file.getAbsolutePath(), modelServiceRegistration);
        } catch (PsmModelResourceSupport.PsmValidationException ex) {
            throw new IOException("Unable to load PSM model", ex);
        }
    }

    void loadEsmModel(File file) throws IOException {
        log.info("Loading ESM Model file: " + file.getAbsoluteFile());

        try {
            EsmModelResourceSupport esmModelResourceSupport = EsmModelResourceSupport
                    .loadEsm(EsmModelResourceSupport.LoadArguments.esmLoadArgumentsBuilder()
                            .uri(URI.createFileURI(file.getAbsolutePath()))
                            .validateModel(true)
                            .build());

            checkState(esmModelResourceSupport.getStreamOfEsmNamespaceModel().count() < 2, "Multiple model nodes are presented in file - " + file.getAbsolutePath());
            checkState(esmModelResourceSupport.getStreamOfEsmNamespaceModel().count() == 1, "No model nodes are presented in file - " + file.getAbsolutePath());

            String modelName = esmModelResourceSupport.getStreamOfEsmNamespaceModel().findFirst().get().getName();
            modelNames.put(file.getAbsolutePath(), modelName);
            eventAdmin.postEvent(createEvent(modelName, "ESM", "DEPLOY"));

            EsmModel esmModel = EsmModel.buildEsmModel().esmModelResourceSupport(esmModelResourceSupport).build();

            log.info("Registering model: " + esmModel);

            ServiceRegistration<EsmModel> modelServiceRegistration =
                    componentContext.getBundleContext().registerService(EsmModel.class, esmModel, esmModel.toDictionary());
            modelRegistrations.put(file.getAbsolutePath(), modelServiceRegistration);
        } catch (EsmModelResourceSupport.EsmValidationException ex) {
            throw new IOException("Unable to load ESM model", ex);
        }
    }

    private Version createVersionFromTime() {
        return new Version(1, 0, 0, Long.toString(System.currentTimeMillis()));
    }

    private Event createEvent(String modelName, String sourceModelType, String eventType) {
        final Map<String, Object> props = new TreeMap<>();
        props.put("modelName", modelName);
        props.put("eventType", eventType);
        if (sourceModelType != null) {
            props.put("sourceModelType", sourceModelType);
        }

        return new Event("hu/blackbelt/judo/Event/MODEL_CHANGED", props);
    }
}
