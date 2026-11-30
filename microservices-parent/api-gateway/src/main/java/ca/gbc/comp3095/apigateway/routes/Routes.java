package ca.gbc.comp3095.apigateway.routes;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.server.mvc.common.MvcUtils;
import org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.HandlerFunction;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import java.net.URI;

import static org.springframework.web.servlet.function.RouterFunctions.route;

@Configuration
@Slf4j
public class Routes {

    @Value("${services.product-url}")
    private String productServiceUrl;

    @Value("${services.order-url}")
    private String orderServiceUrl;


    @Bean
    public RouterFunction<ServerResponse> productServiceRoute(){

        log.info("Initializing product-service route with URL: {}", productServiceUrl);

        return GatewayRouterFunctions.route("product_service")
          .route(
                // Match the collection path and any sub-path (e.g. /api/product/{id}),
                // otherwise single-resource GET/PUT/DELETE never reach product-service
                RequestPredicates.path("/api/product")
                        .or(RequestPredicates.path("/api/product/**")),
                  request -> {
                      log.info("Received request for product service {}", request.uri());
                      try{
                          //set the upstream URI to product-service
                          MvcUtils.setRequestUrl(request, URI.create(productServiceUrl));

                          //Forward the request to product-service and obtain the response
                          ServerResponse response = HandlerFunctions.http().handle(request);

                          //Log status of the response
                          log.info("Response status: {}", response.statusCode());

                          return response;
                      }catch(Exception e){
                          log.error("Error occurred while processing request for product service", e);
                          return  ServerResponse.status(500).body("A routing error occurred to product-service");
                      }

                  }
        ).build();

    }

    @Bean
    public RouterFunction<ServerResponse> orderServiceRoute(){

        log.info("Initializing order-service route with URL: {}", orderServiceUrl);

        return GatewayRouterFunctions.route("order_service")
                .route(
                        // Match the collection path and any sub-path (e.g. /api/order/{id})
                        RequestPredicates.path("/api/order")
                                .or(RequestPredicates.path("/api/order/**")),
                        request -> {
                            log.info("Received request for order service {}", request.uri());
                            try{
                                //set the upstream URI to order-service
                                MvcUtils.setRequestUrl(request, URI.create(orderServiceUrl));

                                //Forward the request to order-service and obtain the response
                                ServerResponse response = HandlerFunctions.http().handle(request);

                                //Log status of the response
                                log.info("Response status: {}", response.statusCode());

                                return response;
                            }catch(Exception e){
                                log.error("Error occurred while processing request for order service", e);
                                return  ServerResponse.status(500).body("A routing error occurred to order-service");
                            }

                        }
                ).build();

    }




}
