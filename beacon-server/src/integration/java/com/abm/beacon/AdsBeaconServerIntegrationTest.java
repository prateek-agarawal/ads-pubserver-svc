package com.abm.beacon;

import com.abm.beacon.bootstrap.AdsBeaconServerModule;
import com.king.pflight.test.ApplicationTest;
import com.king.pflight.http.bootstrap.ExternalHttpServerAndClientTestModule;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

@ApplicationTest(
    modules = AdsBeaconServerModule.class,
    testModules = ExternalHttpServerAndClientTestModule.class
)
public class AdsBeaconServerIntegrationTest {

//    @Test
    void test() {
        // TODO read more about integration tests
        // https://github.int.midasplayer.com/pages/king-shared/pFlight/asciidoc/html5/pflight.html#integration-tests
        assertTrue(true);
    }

}
