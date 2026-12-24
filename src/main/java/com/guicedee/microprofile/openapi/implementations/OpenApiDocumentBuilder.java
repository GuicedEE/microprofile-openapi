// SPDX-License-Identifier: Apache-2.0
package com.guicedee.microprofile.openapi.implementations;

import com.guicedee.microprofile.config.MicroProfileConfigContext;
import io.smallrye.openapi.api.SmallRyeOpenAPI;
import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;

/**
 * Builds the OpenAPI document of the running application.
 *
 * <p>The annotated classes come from {@link OpenApiIndexer}, which asks the Guiced discovery SPIs. The static
 * {@code META-INF/openapi.(yaml|yml|json)} file, {@code mp.openapi.model.reader}, {@code mp.openapi.filter} and the
 * {@code mp.openapi.scan.*}, {@code mp.openapi.servers.*} and {@code mp.openapi.schema.*} settings are resolved by
 * SmallRye OpenAPI from the configuration of the Guiced MicroProfile Config module.</p>
 */
public final class OpenApiDocumentBuilder {
    private OpenApiDocumentBuilder() {}

    /**
     * Generates the document for the current application class loader.
     *
     * @return the generated document
     */
    public static SmallRyeOpenAPI build() {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader == null) {
            loader = OpenApiDocumentBuilder.class.getClassLoader();
        }
        return SmallRyeOpenAPI.builder()
                .withConfig(config(loader))
                .withApplicationClassLoader(loader)
                .withScannerClassLoader(loader)
                .withIndex(OpenApiIndexer.index())
                .enableAnnotationScan(true)
                .build();
    }

    private static Config config(ClassLoader loader) {
        Config shared = MicroProfileConfigContext.getConfig();
        return shared != null ? shared : ConfigProvider.getConfig(loader);
    }
}
