package hu.blackbelt.judo.services.dispatcher.osgi;

/*-
 * #%L
 * JUDO Services Dispatcher (for OSGi runtime)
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

import com.google.common.collect.ImmutableMap;
import hu.blackbelt.judo.dao.api.IdentifierProvider;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.runtime.core.DataTypeManager;
import hu.blackbelt.judo.runtime.core.dispatcher.sequence.InMemorySequence;
import hu.blackbelt.judo.runtime.core.validator.ValidatorProvider;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentConfigurator;
import hu.blackbelt.judo.services.dispatcher.osgi.component.*;
import lombok.extern.slf4j.Slf4j;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.util.*;

import static com.google.common.base.Preconditions.checkArgument;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE, property = {
        TrackerBasedComponentActivator.SOURCE_TYPE_PROPERTY_KEY + "=hu.blackbelt.judo.meta.asm.runtime.AsmModel"
})
@Slf4j
public class DispatcherServiceActivator implements TrackerBasedComponentConfigurator<AsmModel> {
    private static final String FILESTORE_TYPE = "filestore";
    private static final String FILESTORE_TYPE_FILESYSTEM = "filesystem";
    private static final String FILESTORE_TYPE_RDBMS = "rdbms";
    private static final String FILESTORE_TYPE_S3 = "s3";

    private static final String DEFAULT_KEY_PROVIDER = "hu.blackbelt.osgi.filestore.security.DefaultKeyProvider";
    private static final String DEFAULT_TOKEN_ISSUER = "hu.blackbelt.osgi.filestore.security.DefaultTokenIssuer";
    private static final String DEFAULT_TOKEN_VALIDATOR = "hu.blackbelt.osgi.filestore.security.DefaultTokenValidator";
    private static final String FILESTORE_FILESYSTEM = "hu.blackbelt.osgi.filestore.filesystem.FileSystemFileStoreService";
    private static final String FILESTORE_S3 = "hu.blackbelt.osgi.filestore.s3.S3FileStoreService";
    private static final String FILESTORE_RDBMS = "hu.blackbelt.osgi.filestore.rdbms.RdbmsFileStoreService";
    private static final String FILESTORE_RDBMS_LIQUIBASE = "hu.blackbelt.osgi.filestore.rdbms.RdbmsFileStoreLiquibaseExecutor";
    private static final String FILESTORE_DOWNLOAD = "hu.blackbelt.osgi.filestore.servlet.DownloadServlet";
    private static final String FILESTORE_UPLOAD = "hu.blackbelt.osgi.filestore.servlet.UploadServlet";

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Target model dataSource name", type = AttributeType.STRING)
        String targetDatasourceModelName() default "";

    }

    private static final Map<String, Collection<String>> PIDS = ImmutableMap.<String, Collection<String>>builder()
            .put(DefaultDispatcherComponent.class.getName(), Arrays.asList("enableDefaultValidation", "metricsReturned", "trimString", "caseInsensitiveLike"))
            .put(DefaultIdentifierSignerComponent.class.getName(), Arrays.asList("algorithm", "secret", "keys"))
            .put(DefaultActorResolverComponent.class.getName(), Arrays.asList("checkMappedActors"))
            .put(DefaultDispatcherFunctionProvider.class.getName(), Arrays.asList("skipMissingSdkOperationsCheck"))
            .put(DefaultOperationCallInterceptorProvider.class.getName(), Collections.emptySet())
            .put(DefaultMetricsCollectorComponent.class.getName(), Collections.emptySet())
            .put(InMemorySequence.class.getName(), Collections.emptySet())
            .put(DefaultVariableResolverComponent.class.getName(), Collections.emptySet())
            .put(DefaultPrincipalVariableResolverComponent.class.getName(), Collections.emptySet())
            .put(DefaultAccessTokenVariableResolverComponent.class.getName(), Collections.emptySet())
            .put(DefaultActorVariableResolverComponent.class.getName(), Collections.emptySet())
            .put(DefaultCurrentDateVariableResolverComponent.class.getName(), Arrays.asList("zoneId"))
            .put(DefaultCurrentTimeVariableResolverComponent.class.getName(), Arrays.asList("zoneId"))
            .put(DefaultCurrentTimestampVariableResolverComponent.class.getName(), Arrays.asList("zoneId"))
            .put(DefaultEnvironmentVariableVariableResolverComponent.class.getName(), Collections.emptySet())
            .put(DefaultRequestParameterVariableVariableResolverComponent.class.getName(), Collections.emptySet())
            .put(DefaultSequeceVariableResolverComponent.class.getName(), Collections.emptySet())
            .put(DefaultPayloadValidatorComponent.class.getName(), Arrays.asList("requiredStringValidatorOption"))
            .put(DefaultValidatorProvider.class.getName(), Collections.emptySet())
            .put(DefaultValidatorRegistrationComponent.class.getName(), Arrays.asList("enableMinLengthValidation", "enableMaxLengthValidation", "enablePatternValidation", "enablePrecisionValidation", "enableRangeValidation", "enableAttributeUniqueValidation"))
            .put(DEFAULT_KEY_PROVIDER, Arrays.asList("algorithm", "secret", "keys"))
            .put(DEFAULT_TOKEN_ISSUER, Arrays.asList("algorithm"))
            .put(DEFAULT_TOKEN_VALIDATOR, Arrays.asList("algorithm"))
            .put(FILESTORE_FILESYSTEM, Collections.emptySet())
            .put(FILESTORE_S3, Collections.emptySet())
            .put(FILESTORE_RDBMS, Collections.emptySet())
            .put(FILESTORE_RDBMS_LIQUIBASE, Collections.emptySet())
            .put(FILESTORE_DOWNLOAD, Collections.emptySet())
            .put(FILESTORE_UPLOAD, Collections.emptySet())
            .build();

    private Map<String, Object> props = new HashMap<>();

    Config config;

    @Activate
    void start(final Config config, final Map<String, Object> props) {
        this.props = props;
        this.config = config;
    }

    @Override
    public Collection<String> getPIDs(AsmModel instance) {
        final Set<String> pids = new HashSet<>(PIDS.keySet());
        if (FILESTORE_TYPE_FILESYSTEM.equals(props.get(FILESTORE_TYPE))) {
            pids.remove(FILESTORE_RDBMS);
            pids.remove(FILESTORE_RDBMS_LIQUIBASE);
            pids.remove(FILESTORE_S3);
        } else if (FILESTORE_TYPE_RDBMS.equals(props.get(FILESTORE_TYPE))) {
            pids.remove(FILESTORE_FILESYSTEM);
            pids.remove(FILESTORE_S3);} 
            else if (FILESTORE_TYPE_S3.equals(props.get(FILESTORE_TYPE))) {
            pids.remove(FILESTORE_FILESYSTEM);
            pids.remove(FILESTORE_RDBMS);
            pids.remove(FILESTORE_RDBMS_LIQUIBASE);
        } else {
            pids.remove(FILESTORE_FILESYSTEM);
            pids.remove(FILESTORE_RDBMS);
            pids.remove(FILESTORE_RDBMS_LIQUIBASE);
            pids.remove(FILESTORE_S3);
            pids.remove(FILESTORE_DOWNLOAD);
            pids.remove(FILESTORE_UPLOAD);
        }

        if (config.targetDatasourceModelName().equals(instance.getName())) {
            pids.removeAll(PIDS.keySet());
        }
        return pids;
    }

    @Override
    public Map<String, Object> getAdditionalProperties(final String pid, final String name, final AsmModel instance, Dictionary<String, Object> properties) {
        checkArgument(PIDS.containsKey(pid), "Unsupported PID: " + pid);
        final Map<String, Object> result = getPidProperties(props, PIDS, pid);
        result.put(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY, name);

        if (DefaultDispatcherComponent.class.getName().equals(pid)) {
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("expressionModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("dao.target", "(&(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")(type=composite))");
            result.put("identifierSigner.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("dataTypeManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("dispatcherFunctionProvider.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("operationCallInterceptorProvider.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("accessManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("openIdConfigurationProvider.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("actorResolver.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("metricsCollector.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("oAuthUrlProvider.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("context.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("payloadValidator.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("validatorProvider.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("tokenIssuer.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("tokenValidator.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("transactionManager.target",  "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + (
                    config.targetDatasourceModelName().trim().isBlank() ?
                            name :
                            config.targetDatasourceModelName().trim())+ ")");

            result.put("export.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");

        } else if (DefaultIdentifierSignerComponent.class.getName().equals(pid)) {
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("dataTypeManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultActorResolverComponent.class.getName().equals(pid)) {
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("dao.target", "(&(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")(type=composite))");
            result.put("dataTypeManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("authenticationInterceptorProvider.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultDispatcherFunctionProvider.class.getName().equals(pid)) {
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultMetricsCollectorComponent.class.getName().equals(pid)) {
            result.put("context.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("enabled", props.get("metricsEnabled"));
            result.put("verbose", props.get("metricsVerboseLog"));
        } else if (DefaultVariableResolverComponent.class.getName().equals(pid)) {
            result.put("context.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("dataTypeManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultPrincipalVariableResolverComponent.class.getName().equals(pid)) {
            result.put("context.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("dispatcher.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("variableResolverManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultAccessTokenVariableResolverComponent.class.getName().equals(pid)) {
            result.put("context.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("variableResolverManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultActorVariableResolverComponent.class.getName().equals(pid)) {
            result.put("context.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("variableResolverManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultCurrentDateVariableResolverComponent.class.getName().equals(pid)) {
            result.put("variableResolverManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultCurrentTimeVariableResolverComponent.class.getName().equals(pid)) {
            result.put("variableResolverManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultCurrentTimestampVariableResolverComponent.class.getName().equals(pid)) {
            result.put("variableResolverManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultEnvironmentVariableVariableResolverComponent.class.getName().equals(pid)) {
            result.put("variableResolverManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultRequestParameterVariableVariableResolverComponent.class.getName().equals(pid)) {
            result.put("context.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("variableResolverManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultSequeceVariableResolverComponent.class.getName().equals(pid)) {
            result.put("variableResolverManager.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("sequence.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultPayloadValidatorComponent.class.getName().equals(pid)) {
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("validatorProvider.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultValidatorProvider.class.getName().equals(pid)) {
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (DefaultValidatorRegistrationComponent.class.getName().equals(pid)) {
            result.put("context.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("dao.target", "(&(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")(type=composite))");
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (InMemorySequenceComponent.class.getName().equals(pid)) {
            result.put("start", props.get("sequenceStart"));
            result.put("increment", props.get("sequenceIncrement"));
        } else if (DEFAULT_TOKEN_ISSUER.equals(pid) || DEFAULT_TOKEN_VALIDATOR.equals(pid)) {
            result.put("issuer", name);
            result.put("audiencePrefix", name + "-");
            result.put("expirationTime", props.get("filestoreTokenExpiry"));
            result.put("keyProvider.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
        } else if (FILESTORE_FILESYSTEM.equals(pid)) {
            result.put("protocol", name + "store");
            result.put("fileSystemStoreDirectory", props.get("filestoreDirectory"));
        } else if (FILESTORE_S3.equals(pid)) {
            result.put("protocol", name + "store");
            result.put("bucketName", props.get("s3Bucket"));
            result.put("region", props.get("s3Region"));
            String accessKey = props.get("s3AccessKey");
            if (accessKey != null && !accessKey.isBlank()){
                result.put("accessKey", accessKey);
            }
            String secretKey = props.get("s3SecretKey");
            if(secretKey != null && !secretKey.isBlank()){
                result.put("secretKey", secretKey);                                                                                       
            }                                                                                                                                                                       
            String endpoint = props.get("s3Endpoint");                                                                                                                              
            if (endpoint != null && !endpoint.isBlank()) {                                                                                                                          
                result.put("endpoint", endpoint);                                                                                                                                   
            }                                                                                                                                                                       
        } else if (FILESTORE_RDBMS.equals(pid)) {
            result.put("protocol", name + "store");
            result.put("table", "STORE_" + (
                    config.targetDatasourceModelName().trim().isBlank() ?
                            name :
                            config.targetDatasourceModelName().trim()));
            result.put("dataSource.target", "(managed.datasource.name=" + (
                    config.targetDatasourceModelName().trim().isBlank() ?
                            name :
                            config.targetDatasourceModelName().trim())+ ")");
        } else if (FILESTORE_RDBMS_LIQUIBASE.equals(pid)) {
            result.put("table", "STORE_" + (
                    config.targetDatasourceModelName().trim().isBlank() ?
                            name :
                            config.targetDatasourceModelName().trim()));
            result.put("dataSource.target", "(managed.datasource.name=" + (
                    config.targetDatasourceModelName().trim().isBlank() ?
                            name :
                            config.targetDatasourceModelName().trim())+ ")");
        } else if (FILESTORE_DOWNLOAD.equals(pid)) {
            result.put("servletPath", "/" + name + "/download");
            result.put("fileStoreService.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("tokenValidator.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("tokenRequired", "true");
            result.put("cors.allowOrigin", props.get("filestore.cors.allowOrigin"));
            result.put("cors.allowCredentials", props.get("filestore.cors.allowCredentials"));
            result.put("cors.allowHeaders", props.get("filestore.cors.allowHeaders"));
            result.put("cors.exposeHeaders", props.get("filestore.cors.exposeHeaders"));
            result.put("cors.maxAge", props.get("filestore.cors.maxAge"));
            result.put("cors.prefligthErrorStatus", props.get("filestore.cors.prefligthErrorStatus"));
        } else if (FILESTORE_UPLOAD.equals(pid)) {
            result.put("servletPath", "/" + name + "/upload");
            result.put("maxSize", props.get("uploadMaxSize"));
            result.put("maxFileSize", props.get("uploadMaxSize"));
            result.put("slowUploads", props.get("slowUploadDelay"));
            result.put("noDataTimeout", props.get("uploadNoDataTimeout"));
            result.put("fileStoreService.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("tokenValidator.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("tokenIssuer.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + name + ")");
            result.put("tokenRequired", "true");
            result.put("cors.allowOrigin", props.get("filestore.cors.allowOrigin"));
            result.put("cors.allowCredentials", props.get("filestore.cors.allowCredentials"));
            result.put("cors.allowHeaders", props.get("filestore.cors.allowHeaders"));
            result.put("cors.exposeHeaders", props.get("filestore.cors.exposeHeaders"));
            result.put("cors.maxAge", props.get("filestore.cors.maxAge"));
            result.put("cors.prefligthErrorStatus", props.get("filestore.cors.prefligthErrorStatus"));
        }

        return result;
    }
}
