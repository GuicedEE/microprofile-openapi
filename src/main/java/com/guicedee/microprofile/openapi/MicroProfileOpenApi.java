// SPDX-License-Identifier: Apache-2.0
package com.guicedee.microprofile.openapi;

import com.guicedee.microprofile.openapi.implementations.OpenApiDocumentBuilder;
import io.smallrye.openapi.api.SmallRyeOpenAPI;
import org.eclipse.microprofile.openapi.models.OpenAPI;

/**
 * The OpenAPI document of the running Guiced application.
 *
 * <p>The document is generated once per Guiced lifecycle from the MicroProfile OpenAPI annotations that the Guiced
 * discovery SPIs find, the static {@code META-INF/openapi.(yaml|yml|json)} file, any {@code OASModelReader} and
 * {@code OASFilter}, and the {@code mp.openapi.*} configuration. The post-startup hook builds it eagerly and the
 * pre-destroy hook discards it, so a second deployment in the same process never sees the first deployment's model.</p>
 */
public final class MicroProfileOpenApi {
    private static SmallRyeOpenAPI current;

    private MicroProfileOpenApi() {}

    /**
     * Returns the generated document, building it on first use.
     *
     * @return the generated document
     */
    public static synchronized SmallRyeOpenAPI document() {
        if (current == null) {
            current = OpenApiDocumentBuilder.build();
        }
        return current;
    }

    /**
     * Returns the generated model.
     *
     * @return the MicroProfile OpenAPI model
     */
    public static OpenAPI model() {
        return document().model();
    }

    /**
     * Returns the document as YAML.
     *
     * @return YAML text
     */
    public static String yaml() {
        return document().toYAML();
    }

    /**
     * Returns the document as JSON.
     *
     * @return JSON text
     */
    public static String json() {
        return document().toJSON();
    }

    /**
     * Discards the cached document so that the next call regenerates it.
     */
    public static synchronized void reset() {
        current = null;
    }
}
