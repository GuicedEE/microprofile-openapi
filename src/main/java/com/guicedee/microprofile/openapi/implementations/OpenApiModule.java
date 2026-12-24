// SPDX-License-Identifier: Apache-2.0
package com.guicedee.microprofile.openapi.implementations;

import com.google.inject.AbstractModule;
import com.guicedee.client.services.lifecycle.IGuiceModule;
import com.guicedee.microprofile.openapi.MicroProfileOpenApi;
import org.eclipse.microprofile.openapi.models.OpenAPI;

/**
 * Binds the generated MicroProfile OpenAPI model, so it can be injected wherever the document is needed.
 */
public class OpenApiModule extends AbstractModule implements IGuiceModule<OpenApiModule> {
    @Override
    protected void configure() {
        com.google.inject.Provider<OpenAPI> provider = MicroProfileOpenApi::model;
        bind(OpenAPI.class).toProvider(provider);
    }
}
