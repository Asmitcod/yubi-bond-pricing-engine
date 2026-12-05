package com.asmitcod.yubi.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BondPricingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void servesCalculatorAtHomePage() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Know what your")));
    }

    @Test
    void reportsHealthyStatus() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void returnsPriceForValidRequest() throws Exception {
        BondPriceRequest request = new BondPriceRequest(
                new java.math.BigDecimal("1000"),
                new java.math.BigDecimal("0.05"),
                new java.math.BigDecimal("0.05"),
                java.time.LocalDate.parse("2025-01-01"),
                java.time.LocalDate.parse("2025-01-01"),
                java.time.LocalDate.parse("2027-01-01"),
                1,
                com.asmitcod.yubi.pricing.DayCountConvention.ACT_365F);

        mockMvc.perform(post("/api/v1/bonds/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cleanPrice").value(1000.0))
                .andExpect(jsonPath("$.dirtyPrice").value(1000.0))
                .andExpect(jsonPath("$.accruedInterest").value(0.0));
    }

    @Test
    void rejectsInvalidFrequency() throws Exception {
        String request = """
                {
                  "faceValue": 1000,
                  "annualCouponRate": 0.05,
                  "annualYield": 0.05,
                  "issueDate": "2025-01-01",
                  "settlementDate": "2025-01-01",
                  "maturityDate": "2027-01-01",
                  "couponFrequency": 3,
                  "dayCountConvention": "ACT_365F"
                }
                """;

        mockMvc.perform(post("/api/v1/bonds/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsDemandSensitivityForConstantElasticityScenario() throws Exception {
        String request = """
                {
                  "basePrice": 1000,
                  "priceChangePercent": 1,
                  "priceElasticity": -1.2
                }
                """;

        mockMvc.perform(post("/api/v1/bonds/demand-sensitivity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shockedPrice").value(1010.0))
                .andExpect(jsonPath("$.estimatedDemandChangePercent").value(-1.1869393368));
    }
}
