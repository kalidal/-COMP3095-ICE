package ca.gbc.comp3095.orderservice.stubs;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock.*;

import static com.github.tomakehurst.wiremock.client.WireMock.*;


public class InventoryClientStub {


    private InventoryClientStub() { }   // static helpers only


    public static void stubInStock(WireMockServer inventory, String skuCode, int quantity) {
        stubAnswer(inventory, skuCode, quantity, true);
    }

    public static void stubOutOfStock(WireMockServer inventory, String skuCode, int quantity) {
        stubAnswer(inventory, skuCode, quantity, false);
    }

    private static void stubAnswer(WireMockServer inventory, String skuCode, int quantity, boolean inStock) {
        inventory.stubFor(get(urlPathEqualTo("/api/inventory"))
                .withQueryParam("skuCode", equalTo(skuCode))
                .withQueryParam("quantity", equalTo(String.valueOf(quantity)))
                .willReturn(okJson(String.valueOf(inStock))));
    }



}
