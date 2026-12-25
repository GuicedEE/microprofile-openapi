// SPDX-License-Identifier: Apache-2.0
import com.guicedee.client.services.lifecycle.IGuiceConfigurator;
import com.guicedee.client.services.lifecycle.IGuiceModule;
import com.guicedee.client.services.lifecycle.IGuicePostStartup;
import com.guicedee.client.services.lifecycle.IGuicePreDestroy;
import com.guicedee.microprofile.openapi.implementations.*;

/**
 * MicroProfile OpenAPI for Guiced.
 *
 * <p>Registers the {@code org.eclipse.microprofile.openapi.annotations} types with the Guiced core discovery SPIs,
 * resolves the annotated application classes through {@code com.guicedee.client.utils.Discovery} (no second
 * classpath scanner) and generates the OpenAPI document with SmallRye OpenAPI, configured from the Guiced
 * MicroProfile Config module.</p>
 *
 * <p>SmallRye OpenAPI comes as the Guiced named-module wrappers {@code io.smallrye.openapi.core}, {@code .model}
 * and {@code .jaxrs} from the Services repository. They read and write with Jackson 3; Jackson 2 is never part of
 * this module graph. Jandex is the Guiced {@code jandex} module. See the README for the decision and its
 * dependency impact.</p>
 */
module com.guicedee.microprofile.openapi {
    requires transitive com.guicedee.guicedinjection;
    requires transitive com.guicedee.microprofile.config;
    requires transitive org.eclipse.microprofile.openapi;
    requires jandex;
    requires io.github.classgraph;
    requires io.smallrye.openapi.core;
    requires io.smallrye.openapi.model;
    requires io.smallrye.openapi.jaxrs;

    exports com.guicedee.microprofile.openapi;
    exports com.guicedee.microprofile.openapi.implementations;

    opens com.guicedee.microprofile.openapi to
            com.google.guice,
            com.guicedee.client,
            com.guicedee.guicedinjection;
    opens com.guicedee.microprofile.openapi.implementations to
            com.google.guice,
            com.guicedee.client,
            com.guicedee.guicedinjection;

    provides IGuiceConfigurator with
            OpenApiScanConfig;
    provides IGuiceModule with
            OpenApiModule;
    provides IGuicePostStartup with
            OpenApiLifecycle;
    provides IGuicePreDestroy with
            OpenApiLifecycle;
    // OASFactoryResolver is provided by io.smallrye.openapi.core. A second provider here would make
    // OASFactoryResolver.instance() fail with "Multiple ... found".
}
