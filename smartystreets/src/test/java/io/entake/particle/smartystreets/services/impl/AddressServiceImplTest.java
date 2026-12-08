package io.entake.particle.smartystreets.services.impl;

import com.smartystreets.api.us_street.Client;
import com.smartystreets.api.us_street.Lookup;
import io.entake.particle.smartystreets.model.AddressInputDTO;
import junit.framework.TestCase;

public class AddressServiceImplTest extends TestCase {

    public void testCheckAddressPassesUrbanizationToLookup() throws Exception {
        CapturingClient client = new CapturingClient();
        AddressServiceImpl service = new AddressServiceImpl(client);
        AddressInputDTO input = new AddressInputDTO();
        input.setUrbanization("San Juan");

        service.checkAddress(input);

        assertNotNull(client.lookup);
        assertEquals("San Juan", client.lookup.getUrbanization());
    }

    private static class CapturingClient extends Client {
        private Lookup lookup;

        private CapturingClient() {
            super(null, null);
        }

        @Override
        public void send(Lookup lookup) {
            this.lookup = lookup;
        }
    }
}