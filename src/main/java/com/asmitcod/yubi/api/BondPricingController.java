package com.asmitcod.yubi.api;

import com.asmitcod.yubi.pricing.BondPricingService;
import com.asmitcod.yubi.pricing.DemandSensitivityService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bonds")
public class BondPricingController {

    private final BondPricingService pricingService;
    private final DemandSensitivityService demandSensitivityService;

    public BondPricingController(
            BondPricingService pricingService,
            DemandSensitivityService demandSensitivityService) {
        this.pricingService = pricingService;
        this.demandSensitivityService = demandSensitivityService;
    }

    @PostMapping("/price")
    public BondPriceResponse price(@Valid @RequestBody BondPriceRequest request) {
        return pricingService.price(request);
    }

    @PostMapping("/demand-sensitivity")
    public DemandSensitivityResponse demandSensitivity(@Valid @RequestBody DemandSensitivityRequest request) {
        return demandSensitivityService.project(request);
    }
}
