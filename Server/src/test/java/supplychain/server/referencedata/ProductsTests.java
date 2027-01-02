package supplychain.server.referencedata;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockHttpServletResponse;
import supplychain.server.referencedata.domain.Product;
import supplychain.server.referencedata.repository.ProductsRepository;
import supplychain.server.referencedata.service.ProductsService;
import supplychain.server.support.ApiTest;
import supplychain.server.support.Browser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ProductsTests extends ApiTest {

    @Autowired
    private ProductsRepository productsRepository;
    @Autowired
    private ProductsService productsService;

    final String ALL_PRODUCT_ENDPOINT = "/products";
    final String PRODUCT_ID_ENDPOINT = "/products/%s";
    final String PRODUCT_CODE_ENDPOINT = "/products/code/%s";

    /**
     * Scenario: trying to get the list of every product while authentified.
     * Called endpoint: /products
     * Expected results: status 200, created product repository items
     */
    @Test
    void returnsProductsForAnAuthenticatedUser() throws Exception {
        productsRepository.save(new Product("9990000000104", "Paracetamol 500mg"));
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get(ALL_PRODUCT_ENDPOINT);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("Paracetamol 500mg");
    }

    /**
     * Scenario: trying to get a product with an id that does not exist while authenticated.
     * Called endpoint: /products/{id}
     * Expected results: status 404
     */
    @Test
    void return404ErrorForUnexistingProductId() throws Exception {
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get(PRODUCT_ID_ENDPOINT.formatted("9999999"));

        assertThat(response.getStatus()).isEqualTo(404);
    }

    /**
     * Scenario: trying to get an existing product by its id while authenticated.
     * Called endpoint: /products/{id}
     * Expected results: status 200, product with id 1 (Paracetamol 500mg)
     */
    @Test
    void returnExistingProductById() throws Exception {
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get(PRODUCT_ID_ENDPOINT.formatted("1"));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("Paracetamol 500mg");
    }

    /**
     * Scenario: trying to get an existing product by its official code while authenticated.
     * Called endpoint: /products/code/{officialCode}
     * Expected results: status 200, product with this official code (Paracetamol 500mg)
     */
    @Test
    void returnExistingProductByCode() throws Exception {
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get(PRODUCT_CODE_ENDPOINT.formatted("9990000000104"));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("Paracetamol 500mg");
    }

    /**
     * Scenario: trying to get a product with an official code that does not exist, given as a query parameter, while authenticated.
     * Called endpoint: /products/code/234
     * Expected results: status 404
     */
    @Test
    void return404UnexistingProductByCode() throws Exception {
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get(PRODUCT_CODE_ENDPOINT.formatted("1234"));

        assertThat(response.getStatus()).isEqualTo(404);
    }

    /**
     * Scenario: trying to get the list of every product without being authenticated.
     * Called endpoint: /products
     * Expected results: status 401, authentication failed error
     */
    @Test
    void rejectsAnonymousAccess() throws Exception {
        Browser browser = newBrowser();

        assertUnauthorized(browser.get(ALL_PRODUCT_ENDPOINT));
    }

    /**
     * Scenario: trying to get a product that was just created by its id while authenticated.
     * Called endpoint: /products/{id}
     * Expected results: status 200, official code and name of the created product
     */
    @Test
    void returnsTheProductMatchingTheId() throws Exception {
        Product product = productsRepository.save(new Product("9990000000201", "Ibuprofen 400mg"));
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get(PRODUCT_ID_ENDPOINT.formatted(product.getId()));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("9990000000201", "Ibuprofen 400mg");
    }

    /**
     * Scenario: trying to get a product with an id that is not a number while authenticated.
     * Called endpoint: /products/{id}
     * Expected results: status 400
     */
    @Test
    void returns400WhenTheIdIsNotANumber() throws Exception {
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get(PRODUCT_ID_ENDPOINT.formatted("abc"));

        assertThat(response.getStatus()).isEqualTo(400);
    }

    /**
     * Scenario: trying to get a product with an official code that does not exist while authenticated.
     * Called endpoint: /products/code/{officialCode}
     * Expected results: status 404
     */
    @Test
    void returns404WhenNoProductHasTheOfficialCode() throws Exception {
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get(PRODUCT_CODE_ENDPOINT.formatted("0000000000000"));

        assertThat(response.getStatus()).isEqualTo(404);
    }

    /**
     * Scenario: trying to save two products with the same official code.
     * Called method: productsRepository.saveAndFlush
     * Expected results: DataIntegrityViolationException on the second product
     */
    @Test
    void refusesTwoProductsWithTheSameOfficialCode() {
        productsRepository.saveAndFlush(new Product("9990000000202", "Amoxicillin 1g"));
        Product duplicate = new Product("9990000000202", "Another product");

        assertThatThrownBy(() -> productsRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    /**
     * Scenario: trying to save a product without a name.
     * Called method: productsRepository.saveAndFlush
     * Expected results: DataIntegrityViolationException
     */
    @Test
    void refusesAProductWithoutName() {
        Product product = new Product("9990000000203", null);

        assertThatThrownBy(() -> productsRepository.saveAndFlush(product))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    /**
     * Scenario: trying to save a product without an official code.
     * Called method: productsRepository.saveAndFlush
     * Expected results: DataIntegrityViolationException
     */
    @Test
    void refusesAProductWithoutOfficialCode() {
        Product product = new Product(null, "Product without code");

        assertThatThrownBy(() -> productsRepository.saveAndFlush(product))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    /**
     * Scenario: trying to change the name of an existing product.
     * Called method: productsService.update
     * Expected results: product saved with the new name
     */
    @Test
    void updateChangesTheName() {
        Product product = productsRepository.save(new Product("9990000000204", "Old name"));
        Product changes = new Product("9990000000204", "New name");
        changes.setId(product.getId());

        productsService.update(product.getId(), changes);

        Product reloaded = productsRepository.findById(product.getId()).orElseThrow();
        assertThat(reloaded.getName()).isEqualTo("New name");
    }

    /**
     * EF-REF-01: products are deactivated; a referenced one must never be physically deleted.
     * Scenario: trying to delete an existing product.
     * Called method: productsService.delete
     * Expected results: product still in the repository, but inactive
     */
    @Test
    void deleteDeactivatesTheProductInsteadOfRemovingIt() {
        Product product = productsRepository.save(new Product("9990000000205", "Product to deactivate"));

        productsService.delete(product.getId());

        assertThat(productsRepository.findById(product.getId()))
                .hasValueSatisfying(found -> assertThat(found.getActive()).isFalse());
    }

    /**
     * EF-STK-01: Being able to get the stock from any site per batch as an admin
     * Scenario: trying to get the stock of a site
     * Called method:
     */
}
