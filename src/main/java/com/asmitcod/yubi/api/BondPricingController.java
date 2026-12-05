package com.asmitcod.yubi.api;

import com.asmitcod.yubi.pricing.BondPricingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bonds")
public class BondPricingController {

    private final BondPricingService pricingService;

    public BondPricingController(BondPricingService pricingService) {
        this.pricingService = pricingService;
    }

    @PostMapping("/price")
    public BondPriceResponse price(@Valid @RequestBody BondPriceRequest request) {
        return pricingService.price(request);
    }
}
