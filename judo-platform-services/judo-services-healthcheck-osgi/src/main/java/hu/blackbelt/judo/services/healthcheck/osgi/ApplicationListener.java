package hu.blackbelt.judo.services.healthcheck.osgi;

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

import com.google.common.collect.ImmutableList;
import hu.blackbelt.bannersnatch.Banner;
import hu.blackbelt.bannersnatch.color.Hsl;
import hu.blackbelt.judo.services.healthcheck.JudoApplicationReady;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.*;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;
import org.osgi.util.tracker.ServiceTracker;

import java.util.*;
import java.util.stream.Collectors;

import static hu.blackbelt.bannersnatch.figlet.FigFontResources.*;
import static hu.blackbelt.judo.services.healthcheck.osgi.AnsiColor.*;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = ApplicationListener.Config.class)
@Slf4j
public class ApplicationListener {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "modelName")
        String modelName();

        @AttributeDefinition(name = "fonts", description = "Coma separated names of font to be used. When not set " +
                "predifned fonts are used")
        String bannerFonts() default "";

        @AttributeDefinition(name = "hslStart", description = "HSL color in <hue>,<saturation>,<lightness> form. When not set random is used.")
        String bannerHslStart() default "";

        @AttributeDefinition(name = "hslEnd", description = "HSL color in <hue>,<saturation>,<lightness> form. When not set random is used.")
        String bannerHslEnd() default "";

        @AttributeDefinition(name = "bannerEnabled", description = "When it is set color banner is displayed")
        boolean bannerEnabled() default true;

    }

    String modelName;

    private Hsl hslStart;
    private Hsl hslEnd;

    private boolean bannerEnabled;

    private List<String> currentFonts = ImmutableList.<String>builder()
                    .add(CHUNKY).add(ROMAN).add(REV).add(POISON).add(AMC_TUBES).add(CYBERMEDIUM)
                    .add(CYBERLARGE).add(SCRIPT).add(BRACED)
                    .add(STAMPATELLO).add(SMALL_SLANT).add(WEIRD).add(LARRY_THREED_TWO)
                    .add(RECTANGLES).add(KBAN).add(SHIMROD).add(CRAZY).add(GLENYN)
                    .add(TRAIN).add(PATORJK_S_CHEESE).add(SOFT).add(SPLIFF).add(SMALL_SHADOW)
                    .add(STRAIGHT).add(THORNED).add(FUZZY).add(WHIMSY).add(AMCNEKO)
                    .add(BIG_MONEY_NE).add(AMCSLASH).add(FLOWERPOWER).add(STARWARS)
                    .add(CYBERSMALL).add(TICKS_SLANT).add(SUB_ZERO).add(NANCYJ)
                    .add(JS_STICK_LETTERS).add(RED_PHOENIX).add(OLDBANNER)
                    .add(SMPOISON).add(SMALLCAPS).add(STICK_LETTERS).add(CRAWFORDTWO)
                    .add(PEAKSSLANT).add(USAFLAG).add(BRIGHT).add(WET_LETTER)
                    .add(BULBHEAD).add(GHOST).add(SANTACLARA).add(BLOODY)
                    .add(AMC_THREE_LINE).add(MUZZLE).add(CRAWFORD).add(DOUBLE_SHORTS)
                    .add(PEAKS).add(THREE_D).add(FIRE_FONT_K).add(SWAMP_LAND)
                    .add(GEORGIAONEONE).add(IVRIT).add(PEBBLES).add(BANNERTHREE)
                    .add(DIET_COLA).add(GHOULISH).add(USA_FLAG).add(CRICKET)
                    .add(SHADOW).add(COMPUTER).add(LINUX).add(STRONGER_THAN_ALL)
                    .add(TWOPOINT).add(MERLINONE).add(ROUNDED).add(EFTIROBOT)
                    .add(TINKER_TOY).add(SWAMPLAND).add(SMSHADOW).add(COLOSSAL)
                    .add(JS_BRACKET_LETTERS).add(SMALL_SCRIPT).add(STAR_WARS)
                    .add(SPEED).add(LARRY_THREED).add(SMALL_POISON).add(GRACEFUL)
                    .add(FENDER).add(ALLIGATORTWO).add(BANNERFOUR)
                    .add(NT_GREEK).add(FUN_FACES).add(SLANT).add(JAZMINE)
                    .add(SBLOOD).add(TWISTED).add(SMALL_CAPS).add(VARSITY)
                    .add(NANCYJ_FANCY).add(CALGPHYTWO).add(THIN).add(UNIVERS)
                    .add(STACEY).add(OGRE).add(GRAFFITI).add(THREED_DIAGONAL)
                    .add(BOLGER).add(THREED_ASCII).add(TICKSSLANT).add(KEYBOARD)
                    .add(DR_PEPPER).add(BANNERTHREE_D).add(BIG_MONEY_SE).add(BELL)
                    .add(LEAN).add(BIG).add(ROWANCAP).add(STANDARD).add(STOP)
                    .add(S_BLOOD).add(STAMPATE).add(LARRYTHREED).add(SERIFCAP)
                    .add(PEAKS_SLANT).add(DOUBLE).add(BANNER).add(BLOCK)
                    .add(FIRE_FONT_S).add(COSMIKE).add(PUFFY).add(FUNFACES)
                    .add(PAWP).add(FUNFACE).add(GOTHIC).add(DRPEPPER)
                    .add(EPIC).add(LINEBLOCKS).add(WETLETTER).add(TOMBSTONE)
                    .add(BIG_CHIEF).add(SMALL).add(AMC_NEKO).add(OLD_BANNER)
                    .add(BASIC).add(DOUBLESHORTS).add(RAMMSTEIN).add(LINE_BLOCKS)
                    .add(DOOM).add(JS_CAPITAL_CURVES).add(CONTRAST).add(NIPPLES)
                    .add(JS_BLOCK_LETTERS).add(HOLLYWOOD).add(AMCAAAZEROONE)
                    .add(SMSLANT).add(FOUR_TOPS).add(AMC_AAAZEROONE)
                    .add(FLOWER_POWER).add(DECIMAL).add(CONTESSA)
                    .add(ARROWS).add(COSMIC).add(SWAN).add(TREK).add(BIGCHIEF)
                    .build();

    Collection<String> classesToMonitor = ImmutableList.<String>builder()
            .add(
                    "hu.blackbelt.judo.dispatcher.api.Dispatcher",
                    "hu.blackbelt.judo.services.healthcheck.osgi.JaxRsApplicationsReady",
                    "hu.blackbelt.judo.services.persistence.PersistenceReady",
                    "hu.blackbelt.judo.runtime.core.dispatcher.ScriptsReady",
                    "hu.blackbelt.judo.runtime.core.dispatcher.SdkOperationsReady",
                    "hu.blackbelt.judo.services.security.osgi.IdentityManagerReady",
                    "hu.blackbelt.judo.services.job.InitScriptsCompleted"
            ).build();


    ApplicationServiceTracker serviceTracker;

    @Activate
    void start(ComponentContext componentContext, final Config config) throws InvalidSyntaxException {
        this.modelName = config.modelName();

        String filter = "(|" + classesToMonitor.stream()
                .map(s -> "(&(" + Constants.OBJECTCLASS + "=" + s + ")(judo.model.name=" + modelName + "))")
                .collect(Collectors.joining()) + ")";

        Filter osgiFilter = FrameworkUtil.createFilter(filter);

        if (!config.bannerFonts().trim().isBlank()) {
            currentFonts = Arrays.stream(config.bannerFonts().split(","))
                    .map(s -> s.trim())
                    .filter(s -> currentFonts.contains(s))
                    .collect(Collectors.toList());
        }
        if (!config.bannerHslStart().trim().isBlank()) {
            hslStart = parseHsl(config.bannerHslStart());
        }
        if (!config.bannerHslEnd().trim().isBlank()) {
            hslEnd = parseHsl(config.bannerHslEnd());
        }
        this.bannerEnabled = config.bannerEnabled();

        serviceTracker = new ApplicationServiceTracker(componentContext.getBundleContext(), osgiFilter);
        serviceTracker.open(true);
    }

    private Hsl parseHsl(String hslStr) {
        String[] hslParts = hslStr.split(",");
        try {
            if (hslParts.length == 3) {
                double hue = Double.parseDouble(hslParts[0]);
                double saturation = Double.parseDouble(hslParts[1]);
                double lightness = Double.parseDouble(hslParts[2]);
                return new Hsl(hue, saturation, lightness);
            }
        } catch (Exception e) {
        }
        return null;
    }
    @Deactivate
    void stop() {
        log.info(String.format("\033[31;1mTerminating application '%s'...\033[0m", modelName));
        try {
            if (serviceTracker != null) {
                serviceTracker.shutDown();
            }
        } catch (Throwable t) {
            log.error("Could not close tracker", t);
        }

    }

    static Random random = new Random();

    void printBanner() {

        String fontNameReplacement = "Rounded.ftl";
        if (currentFonts.size() == 1 ) {
            fontNameReplacement = currentFonts.get(0);
        } else {
            fontNameReplacement = currentFonts.get(random.nextInt (currentFonts.size()- 1));
        }

        Banner figletColorRenderer = Banner.bannerBuilder()
                .fontName(fontNameReplacement).build();

        Hsl hslStart = this.hslStart;
        Hsl hslEnd = this.hslEnd;
        if (hslStart == null) {
            hslStart = new Hsl(Math.random(), Math.random(), Math.random());
        }
        if (hslEnd == null) {
            hslEnd = new Hsl(Math.random(), Math.random(), Math.random());
        }


        log.info("\n" + figletColorRenderer.drawColorRange(modelName, hslStart, hslEnd) + off() + "\n\n");
        log.info(greenBold(String.format("Application '%s' started successfully", modelName)));
        log.info(greenBold("  --> Visit ") + brightBlueBold("http://localhost:8181/api-spec/" + modelName) + greenBold(" to list and try exposed services <--  "));
        log.info(greenBold("  --> Visit ") + brightBlueBold("http://localhost:8181/apps/") + greenBold(" to navigate web applications <--  "));
    }



    public class ApplicationServiceTracker extends ServiceTracker {

        // Not the monitor of ServiceTracker, which open and close use themselves
        private final Object lock = new Object();
        private final Set<String> startedServices = new HashSet<>();
        private ServiceRegistration<?> applicationReady;
        private boolean stopped;

        private String getClassName(ServiceReference reference) {
            for (final String key : reference.getPropertyKeys()) {
                if (key.startsWith("objectClass")) {
                    String[] classNames = (String[]) reference.getProperty(key);
                    for (String className : classNames) {
                        if (classesToMonitor.contains(className)) {
                            return className;
                        }
                    }
                }
            }
            return null;
        }

        public ApplicationServiceTracker(BundleContext context, Filter filter) {
            super(context, filter, null);
        }

        @Override
        public Object addingService(ServiceReference reference) {
            try {
                added(getClassName(reference));
            } catch (RuntimeException e) {
                log.error("Could not report application '{}' as ready", modelName, e);
            }
            return super.addingService(reference);
        }

        @Override
        public void removedService(ServiceReference reference, Object service) {
            try {
                removed(getClassName(reference));
            } catch (RuntimeException e) {
                log.error("Could not withdraw the ready state of application '{}'", modelName, e);
            }
            super.removedService(reference, service);
        }

        /** Withdraws the ready state for good: a service that is just being added cannot report it any more. */
        void shutDown() {
            synchronized (lock) {
                stopped = true;
                withdraw();
            }
            close();
        }

        // Services come and go on several threads, the application is reported as ready only once
        private void added(final String className) {
            synchronized (lock) {
                if (className == null || stopped) {
                    return;
                }
                startedServices.add(className);
                if (applicationReady != null || !startedServices.containsAll(classesToMonitor)) {
                    return;
                }
                final Dictionary<String, Object> props = new Hashtable<>();
                props.put("modelName", modelName);
                applicationReady = context.registerService(JudoApplicationReady.class, new JudoApplicationReady() {}, props);
            }
            if (bannerEnabled) {
                printBanner();
            } else {
                log.info("'{}' application started successfully.", modelName);
            }
        }

        private void removed(final String className) {
            synchronized (lock) {
                if (className != null) {
                    startedServices.remove(className);
                    withdraw();
                }
            }
        }

        private void withdraw() {
            if (applicationReady != null) {
                final ServiceRegistration<?> ready = applicationReady;
                applicationReady = null;
                ready.unregister();
            }
        }
    }

}
