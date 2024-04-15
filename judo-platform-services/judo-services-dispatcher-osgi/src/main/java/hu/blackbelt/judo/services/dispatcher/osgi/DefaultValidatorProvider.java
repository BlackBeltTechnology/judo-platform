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

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.runtime.core.validator.ValidatorProvider;
import hu.blackbelt.judo.runtime.core.validator.Validator;
import lombok.NonNull;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.BundleContext;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;

import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Slf4j
public class DefaultValidatorProvider implements ValidatorProvider {

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @NonNull
    AsmModel asmModel;

    private AsmUtils asmUtils;
    public ValidatorTracker validatorTracker;

    private final Collection<Validator> validators = new CopyOnWriteArrayList<>();

    private BundleContext context;

    @Activate
    @SneakyThrows
    protected void activate(ComponentContext componentContext) {
        this.context = componentContext.getBundleContext();
        asmUtils = new AsmUtils(asmModel.getResourceSet());

        validatorTracker = new ValidatorTracker(
                v -> addValidator(v),
                v -> removeValidator(v),
                context,
                asmUtils.getModel().map(m -> m.getName()).orElse(null));
        validatorTracker.open(true);
    }

    @Deactivate
    protected void deactivate() {
        validators.clear();
        if (validatorTracker != null) {
            validatorTracker.close();
            validatorTracker = null;
        }
        asmUtils = null;
    }

    @Override
    public void addValidator(Validator validator) {
        validators.add(validator);
    }

    @Override
    public void removeValidator(Validator validator) {
        validators.remove(validator);
    }

    @Override
    public void removeValidatorType(Class<? extends Validator> validatorType) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void replaceValidator(Validator validator) {
        throw new UnsupportedOperationException();
    }

    @Override
    public <T extends Validator> Optional<Validator> getInstance(Class<T> clazz) {
        return validators.stream().filter(v -> clazz.isAssignableFrom(v.getClass())).findFirst();
    }

    @Override
    public Collection<Validator> getValidators() {
        return validators;
    }
}
