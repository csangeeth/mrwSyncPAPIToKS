import com.creditdatamw.zerocell.Reader;

import io.restassured.response.Response;
import model.DOI;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;

public class Example {
    private static final String AUTH_TOKEN = "";

    private static final String PRODUCT_API_URL = "http://ctpm-product-api-prod.aws.wiley.com:8080/v1/products";
    private static final String ENRICHMENT_API_URL = "http://ces-enrichment-entrypoint-service-prod.aws.wiley.com:8080/enrich";

    public static void main(String[] args) {


        String file = System.getProperty("user.dir") + "\\src\\main\\resources\\XMLMetadataReport.xlsx";
        String logFilePath = System.getProperty("user.dir") + "\\error.log";

        try (FileWriter logWriter = new FileWriter(logFilePath, true)) {

            List<DOI> doiList = Reader.of(DOI.class)
                    .from(new File(file))
                    .sheet("XML Metadata Report")
                    .skipHeaderRow(true)
                    .list();


            int count = 1;

            for (DOI doi : doiList) {
                System.out.println("Processing DOI: " + doi.getDoi());

                // Step 1: Get the content ID from Product API
                String id = given()
                        .baseUri(PRODUCT_API_URL)
                        .queryParam("modelType", "ReferenceArticleProduct")
                        .queryParam("doi", doi.getDoi())
                        .header("Content-Type", "application/json")
                        .header("X-WPP-AUTH-TOKEN", AUTH_TOKEN)
                        .log().all()
                        .when()
                        .get()
                        .then()
                        .statusCode(200)
                        .log().all()
                        .extract()
                        .path("content[0].id");

                System.out.println("Extracted ID: " + id);

                if (id != null) {
                    String contentUrl = String.format(
                            "http://dcm-content-api-prod.aws.wiley.com:8080/api/v1/renditions?doi=%s&publicationType=ReferenceWorkArticle&format.mnemonic=application/xml",
                            doi.getDoi()
                    );

                    Map<String, Object> requestBody = new HashMap<>();
                    requestBody.put("contentId", id);
                    requestBody.put("contentIdType", "ksId");
                    requestBody.put("components", Arrays.asList("MRW"));
                    requestBody.put("ignoreContentHashFromPreviousEnrichment", "true");
                    requestBody.put("skipDeletionOfPreviousEnrichmentResults", "false");
                    requestBody.put("updateProductInKSFromProductAPI", "true");
                    requestBody.put("contentUrl", contentUrl);

                    Response responseEnrich = given()
                            .baseUri(ENRICHMENT_API_URL)
                            .header("Content-Type", "application/json")
                            .cookie("WPP_AUTH_TOKEN", AUTH_TOKEN)
                            .body(requestBody)
                            .log().all()
                            .when()
                            .post()
                            .then()
                            .log().all()
                            .extract()
                            .response();

                    System.out.println("Enrichment Status Code: " + responseEnrich.getStatusCode());
                } else {
                    System.out.println("Skipping enrichment - ID is null for DOI: " + doi.getDoi());
                }

                System.out.println("----------------+" + count++ + "+-------------------");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}