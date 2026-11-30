package dev.alexp953.projectsearch;

import com.intellij.ide.plugins.PluginManagerCore;
import com.intellij.openapi.extensions.PluginId;
import com.intellij.openapi.util.BuildNumber;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

public final class PluginCompatibilityTest extends BasePlatformTestCase {
    public void testRequestedWebStormBuildAcceptsPlugin() {
        assertCompatibleWith("WS-262.7307.346");
    }

    public void testPreviouslySupportedWebStormBuildStillAcceptsPlugin() {
        assertCompatibleWith("WS-262.12573.63");
    }

    private static void assertCompatibleWith(String build) {
        var descriptor = PluginManagerCore.getPlugin(PluginId.getId("dev.alexp953.projectsearch"));
        assertNotNull(descriptor);
        var incompatibility = PluginManagerCore.checkBuildNumberCompatibility(descriptor, BuildNumber.fromString(build));
        assertNull(build, incompatibility);
    }
}
