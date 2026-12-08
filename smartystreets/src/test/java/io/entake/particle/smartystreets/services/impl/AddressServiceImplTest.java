package io.entake.particle.smartystreets.services.impl;

import com.smartystreets.api.us_street.Client;
import com.smartystreets.api.us_street.Analysis;
import com.smartystreets.api.us_street.Batch;
import com.smartystreets.api.us_street.Candidate;
import com.smartystreets.api.us_street.Components;
import com.smartystreets.api.us_street.Lookup;
import com.smartystreets.api.us_street.Metadata;
import io.entake.particle.smartystreets.model.AddressInputDTO;
import io.entake.particle.smartystreets.model.AddressResultDTO;
import io.entake.particle.smartystreets.model.CoordinatesDTO;
import junit.framework.TestCase;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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

    public void testCheckAddressMapsCandidateComponentsMetadataAndAnalysis() throws Exception {
        CapturingClient client = new CapturingClient();
        client.candidates = List.of(candidate());
        AddressServiceImpl service = new AddressServiceImpl(client);
        AddressInputDTO input = new AddressInputDTO();
        input.setInputId("input-1");
        input.setStreet("1 Main St");
        input.setStreet2("Building B");
        input.setSecondary("Apt 2");
        input.setCity("Springfield");
        input.setState("IL");
        input.setZipcode("62701");
        input.setUrbanization("San Juan");
        input.setAddressee("Jane Doe");

        AddressResultDTO result = service.checkAddress(input);

        assertEquals("input-1", result.getInputId());
        assertEquals("Jane Doe", result.getAddressee());
        assertEquals("1 MAIN ST", result.getLine1());
        assertEquals("APT 2", result.getLine2());
        assertEquals("123456789", result.getPostnetBarcode());
        assertEquals("Springfield", result.getCity());
        assertEquals("IL", result.getState());
        assertEquals("62701", result.getZipcode());
        assertEquals("1234", result.getZip4());
        assertEquals("San Juan", result.getUrbanization());
        assertEquals("Sangamon", result.getCountyName());
        assertEquals("17167", result.getCountyFipsCode());
        assertEquals('S', result.getAddressType());
        assertEquals(39.78, result.getCoordinates().getLatitude());
        assertEquals(-89.64, result.getCoordinates().getLongitude());
        assertTrue(result.isPerfectMatch());
        assertEquals(List.of(
                "City/state/ZIP + street are all valid.",
                "ZIP+4 matched; confirmed entire address; address is valid."), result.getMatchNotes());

        assertEquals("1 Main St", client.lookup.getStreet());
        assertEquals("Building B", client.lookup.getStreet2());
        assertEquals("Apt 2", client.lookup.getSecondary());
        assertEquals("Springfield", client.lookup.getCity());
        assertEquals("IL", client.lookup.getState());
        assertEquals("62701", client.lookup.getZipCode());
        assertNull(client.lookup.getLastline());
        assertEquals("Jane Doe", client.lookup.getAddressee());
        assertEquals("San Juan", client.lookup.getUrbanization());
        assertEquals(1, client.lookup.getMaxCandidates());
    }

    public void testLastlineInputIsPassedWithoutSplitLocationFields() throws Exception {
        CapturingClient client = new CapturingClient();
        AddressInputDTO input = new AddressInputDTO();
        input.setStreet("1 Main St");
        input.setLastline("Springfield, IL 62701");
        input.setCity("Springfield");
        input.setState("IL");
        input.setZipcode("62701");

        new AddressServiceImpl(client).checkAddress(input);

        assertEquals("Springfield, IL 62701", client.lookup.getLastline());
        assertNull(client.lookup.getCity());
        assertNull(client.lookup.getState());
        assertNull(client.lookup.getZipCode());
    }

    public void testBatchPreservesNoMatchAndMapsMatchedAddress() throws Exception {
        CapturingClient client = new CapturingClient();
        client.candidates = List.of(candidate());
        client.populateBatch = true;
        AddressServiceImpl service = new AddressServiceImpl(client);
        AddressInputDTO matched = new AddressInputDTO();
        matched.setInputId("matched");
        matched.setStreet("1 Main St");
        AddressInputDTO unmatched = new AddressInputDTO();
        unmatched.setInputId("unmatched");
        unmatched.setStreet("2 Missing St");

        List<AddressResultDTO> results = service.checkAddresses(List.of(matched, unmatched));

        assertEquals(2, results.size());
        assertEquals("matched", results.get(0).getInputId());
        assertNull(results.get(1));
        assertEquals(2, client.batch.size());
    }

    public void testDistanceBetweenCoordinatesUsesMiles() {
        AddressServiceImpl service = new AddressServiceImpl(new CapturingClient());

        assertEquals(0.0, service.distanceBetween(new CoordinatesDTO(0, 0), new CoordinatesDTO(0, 0)), 0.0001);
        double newYorkToSanFrancisco = service.distanceBetween(
                new CoordinatesDTO(40.7128, -74.0060), new CoordinatesDTO(37.7749, -122.4194));
        assertTrue(newYorkToSanFrancisco > 2500 && newYorkToSanFrancisco < 2600);
    }

    private Candidate candidate() {
        Candidate candidate = mock(Candidate.class);
        Components components = mock(Components.class);
        Metadata metadata = mock(Metadata.class);
        Analysis analysis = mock(Analysis.class);
        when(candidate.getAddressee()).thenReturn("Jane Doe");
        when(candidate.getDeliveryLine1()).thenReturn("1 MAIN ST");
        when(candidate.getDeliveryLine2()).thenReturn("APT 2");
        when(candidate.getDeliveryPointBarcode()).thenReturn("123456789");
        when(candidate.getComponents()).thenReturn(components);
        when(components.getCityName()).thenReturn("Springfield");
        when(components.getState()).thenReturn("IL");
        when(components.getZipCode()).thenReturn("62701");
        when(components.getPlus4Code()).thenReturn("1234");
        when(components.getUrbanization()).thenReturn("San Juan");
        when(candidate.getMetadata()).thenReturn(metadata);
        when(metadata.getCountyName()).thenReturn("Sangamon");
        when(metadata.getCountyFips()).thenReturn("17167");
        when(metadata.getLatitude()).thenReturn(39.78);
        when(metadata.getLongitude()).thenReturn(-89.64);
        when(metadata.getRecordType()).thenReturn("S");
        when(candidate.getAnalysis()).thenReturn(analysis);
        when(analysis.getFootnotes()).thenReturn("AA");
        when(analysis.getDpvFootnotes()).thenReturn("BB");
        when(analysis.getDpvMatchCode()).thenReturn("Y");
        return candidate;
    }

    private static class CapturingClient extends Client {
        private Lookup lookup;
        private Batch batch;
        private List<Candidate> candidates = List.of();
        private boolean populateBatch;

        private CapturingClient() {
            super(null, null);
        }

        @Override
        public void send(Lookup lookup) {
            this.lookup = lookup;
            lookup.setResult(candidates);
        }

        @Override
        public void send(Batch batch) {
            this.batch = batch;
            if (populateBatch) {
                for (Lookup lookup : batch.getAllLookups()) {
                    lookup.setResult("matched".equals(lookup.getInputId()) ? candidates : new ArrayList<>());
                }
            }
        }
    }
}