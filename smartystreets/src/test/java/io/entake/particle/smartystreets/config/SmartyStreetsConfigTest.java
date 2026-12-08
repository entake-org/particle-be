package io.entake.particle.smartystreets.config;

import com.smartystreets.api.us_street.Client;
import junit.framework.TestCase;
import org.springframework.core.env.Environment;

import java.lang.reflect.Field;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class SmartyStreetsConfigTest extends TestCase {

    public void testBuildsClientUsingConfiguredCredentials() throws Exception {
        Environment environment = mock(Environment.class);
        when(environment.getProperty("smartystreets.auth.id")).thenReturn("auth-id");
        when(environment.getProperty("smartystreets.auth.token")).thenReturn("auth-token");
        SmartyStreetsConfig configuration = new SmartyStreetsConfig();
        Field environmentField = SmartyStreetsConfig.class.getDeclaredField("environment");
        environmentField.setAccessible(true);
        environmentField.set(configuration, environment);

        Client client = configuration.smartyStreetsClient();

        assertNotNull(client);
    }
}