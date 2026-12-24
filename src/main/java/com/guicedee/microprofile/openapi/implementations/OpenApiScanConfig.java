// SPDX-License-Identifier: Apache-2.0
package com.guicedee.microprofile.openapi.implementations;

import com.guicedee.client.services.IGuiceConfig;
import com.guicedee.client.services.lifecycle.IGuiceConfigurator;
import com.guicedee.client.utils.Discovery;

/**
 * Enables the class, annotation and member information of the Guiced scan that the MicroProfile OpenAPI annotation
 * queries need. Nothing is enabled in SPI discovery mode, where the registered classes are used as they are.
 */
public class OpenApiScanConfig implements IGuiceConfigurator<OpenApiScanConfig> {
    @Override
    public IGuiceConfig<?> configure(IGuiceConfig<?> config) {
        if (Discovery.isSpiOnly()) {
            return config;
        }
        config.setClasspathScanning(true)
                .setAnnotationScanning(true)
                .setFieldScanning(true)
                .setFieldInfo(true)
                .setMethodInfo(true)
                .setIgnoreClassVisibility(true)
                .setIgnoreFieldVisibility(true)
                .setIgnoreMethodVisibility(true);
        return config;
    }
}
