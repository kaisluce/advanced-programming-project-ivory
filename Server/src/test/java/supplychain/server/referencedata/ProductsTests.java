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

    @Test
    void returnsProductsForAnAuthenticatedUser() throws Exception {
        productsRepository.save(new Product("9990000000104", "Paracetamol 500mg"));
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get("/products");

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("Paracetamol 500mg");
    }

    @Test
    void return404ErrorForUnexistingProductId() throws Exception {
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get("/products/9999999");

        assertThat(response.getStatus()).isEqualTo(404);
    }

    @Test
    void returnExistingProductById() throws Exception {
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get("/products/1");

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("Paracetamol 500mg");
    }

    @Test
    void returnExistingProductByCode() throws Exception {
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get("/products/code/9990000000104");

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("Paracetamol 500mg");
    }

    @Test
    void return404UnexistingProductByCode() throws Exception {
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get("/products/?officialCode=1234");

        assertThat(response.getStatus()).isEqualTo(404);
    }

    @Test
    void rejectsAnonymousAccess() throws Exception {
        Browser browser = newBrowser();

        assertUnauthorized(browser.get("/products"));
    }

    @Test
    void returnsTheProductMatchingTheId() throws Exception {
        Product product = productsRepository.save(new Product("9990000000201", "Ibuprofen 400mg"));
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get("/products/" + product.getId());

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("9990000000201", "Ibuprofen 400mg");
    }

    @Test
    void returns400WhenTheIdIsNotANumber() throws Exception {
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get("/products/abc");

        assertThat(response.getStatus()).isEqualTo(400);
    }

    @Test
    void returns404WhenNoProductHasTheOfficialCode() throws Exception {
        Browser browser = signedIn(createActiveUser());

        MockHttpServletResponse response = browser.get("/products/code/0000000000000");

        assertThat(response.getStatus()).isEqualTo(404);
    }

    @Test
    void refusesTwoProductsWithTheSameOfficialCode() {
        productsRepository.saveAndFlush(new Product("9990000000202", "Amoxicillin 1g"));
        Product duplicate = new Product("9990000000202", "Another product");

        assertThatThrownBy(() -> productsRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void refusesAProductWithoutName() {
        Product product = new Product("9990000000203", null);

        assertThatThrownBy(() -> productsRepository.saveAndFlush(product))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void refusesAProductWithoutOfficialCode() {
        Product product = new Product(null, "Product without code");

        assertThatThrownBy(() -> productsRepository.saveAndFlush(product))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void updateChangesTheName() {
        Product product = productsRepository.save(new Product("9990000000204", "Old name"));
        Product changes = new Product("9990000000204", "New name");
        changes.setId(product.getId());

        productsService.update(product.getId(), changes);

        Product reloaded = productsRepository.findById(product.getId()).orElseThrow();
        assertThat(reloaded.getName()).isEqualTo("New name");
    }

    /** EF-REF-01: products are deactivated; a referenced one must never be physically deleted. */
    @Test
    void deleteDeactivatesTheProductInsteadOfRemovingIt() {
        Product product = productsRepository.save(new Product("9990000000205", "Product to deactivate"));

        productsService.delete(product.getId());

        assertThat(productsRepository.findById(product.getId()))
                .hasValueSatisfying(found -> assertThat(found.getActive()).isFalse());
    }
}
