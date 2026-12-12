package kh.gov.moh.camhealth.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import kh.gov.moh.camhealth.service.CamdxSandboxService;
import kh.gov.moh.camhealth.service.DataEfOpenApiService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/open-data")
@Tag(name = "Cambodia Open APIs (CamDX + DataEF)", description = "Live integration with sbh-api.tsc.gov.kh (MOI/MOH/MOP IDPoor/MLVT NSSF/Verify) and data.mef.gov.kh")
public class OpenDataController {

    private final DataEfOpenApiService dataEfService;
    private final CamdxSandboxService camdxService;

    public OpenDataController(DataEfOpenApiService dataEfService, CamdxSandboxService camdxService) {
        this.dataEfService = dataEfService;
        this.camdxService = camdxService;
    }

    @GetMapping("/environment")
    public Map<String, Object> getEnvironment(@RequestParam(defaultValue = "Phnom Penh") String province) {
        return dataEfService.getEnvironmentSummary(province);
    }

    @GetMapping("/exchange-rate")
    public Map<String, Object> getExchangeRate() {
        return dataEfService.getUsdExchangeRate();
    }

    @GetMapping("/national-health")
    public Map<String, Object> getNationalHealth() {
        return dataEfService.getNationalHealthOpenData();
    }

    @GetMapping("/verify-signatures")
    public List<Map<String, Object>> getSignatureChecks() {
        return camdxService.fetchSignatureChecks(10);
    }

    @GetMapping("/social-protection")
    public Map<String, Object> getNationalSocialProtection() {
        return camdxService.getNationalSocialProtectionSummary();
    }

    @GetMapping("/social-protection/{personId}")
    public Map<String, Object> getCitizenSocialProtection(@PathVariable String personId) {
        return camdxService.fetchCrossMinistryCoverage(personId);
    }
}
