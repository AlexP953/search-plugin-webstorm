package dev.alexp953.projectsearch;

import com.intellij.openapi.util.BuildNumber;
import junit.framework.TestCase;
import org.w3c.dom.Element;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Path;
import java.util.jar.JarInputStream;
import java.util.zip.ZipFile;

public final class PluginCompatibilityTest extends TestCase {
    public void testPackagedDescriptorCoversSupportedWebStormRange() throws Exception {
        var descriptor = readPackagedDescriptor();
        assertEquals("dev.alexp953.projectsearch", descriptor.getElementsByTagName("id").item(0).getTextContent());
        var version = (Element) descriptor.getElementsByTagName("idea-version").item(0);
        assertNotNull("The packaged plugin must declare its build range", version);
        var since = BuildNumber.fromString(version.getAttribute("since-build"));
        var until = BuildNumber.fromString(version.getAttribute("until-build"));
        assertNotNull("Missing or invalid since-build", since);
        assertNotNull("Missing or invalid until-build", until);

        assertEquals("The range must start at the first supported WebStorm 2026.1 build",
                0, since.compareTo(BuildNumber.fromString("WS-261.22158.274")));
        assertTrue("The original lower bound must stay supported",
                since.compareTo(BuildNumber.fromString("WS-262.7307.346")) <= 0);
        assertTrue("The original upper bound must stay supported",
                until.compareTo(BuildNumber.fromString("WS-262.12573.63")) >= 0);
        assertEquals("The range must end at the requested build",
                0, until.compareTo(BuildNumber.fromString("WS-263.7307.348")));
        assertTrue("Branch 264 must stay outside the supported range",
                until.compareTo(BuildNumber.fromString("WS-264.0")) < 0);
    }

    private static Element readPackagedDescriptor() throws Exception {
        var archive = Path.of(System.getProperty("projectSearch.pluginZip"));
        var jarName = archive.getFileName().toString().replaceFirst("\\.zip$", ".jar");
        try (var zip = new ZipFile(archive.toFile())) {
            var jarEntry = zip.getEntry("webstorm-search-sidebar/lib/" + jarName);
            assertNotNull("The ZIP must contain the plugin JAR", jarEntry);
            try (var jar = new JarInputStream(zip.getInputStream(jarEntry))) {
                for (var entry = jar.getNextJarEntry(); entry != null; entry = jar.getNextJarEntry()) {
                    if ("META-INF/plugin.xml".equals(entry.getName())) {
                        var factory = DocumentBuilderFactory.newDefaultInstance();
                        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
                        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
                        return factory.newDocumentBuilder().parse(jar).getDocumentElement();
                    }
                }
            }
        }
        throw new AssertionError("The plugin JAR must contain META-INF/plugin.xml");
    }
}
