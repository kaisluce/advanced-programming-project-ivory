package supplychain.server.stock;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.jdbc.Sql;
import supplychain.server.support.ApiTest;
import supplychain.server.support.Browser;
import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.UserStatus;

import static org.assertj.core.api.Assertions.assertThat;

@Sql("/data/stock-test-data.sql")
public class StockTests extends ApiTest {

    final String STOCK_SITE_BY_ID_ENDPOINT = "/sites/%s/stock";

    /**
     * EF-STK-01: an admin can view the stock of any site, batch by batch.
     * Scenario: trying to get the stock of an existing site while authenticated as an admin.
     * Called endpoint: /sites/{siteId}/stock
     * Expected results: status 200, one line per batch (product, batch number, expiry date, physical, reserved and
     * available quantities, status according to RG-03), sorted by expiry date, earliest first (FEFO), and a summary
     * (batches, available units, batches expiring soon, expired batches, batches below the threshold)
     */
    @Test
    void getSiteStockById() throws Exception {

        Browser admin = signedIn(createUser(Role.ADMIN, UserStatus.ACTIVE));

        MockHttpServletResponse response = admin.get(STOCK_SITE_BY_ID_ENDPOINT.formatted("900001"));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("\"availableQuantity\":40");
    }

}
