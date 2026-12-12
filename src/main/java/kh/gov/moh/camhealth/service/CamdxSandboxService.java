package kh.gov.moh.camhealth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CamdxSandboxService {

    private static final long CACHE_TTL_MS = 10 * 60 * 1000L;

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String token;
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    private static class CacheEntry {
        final Object value;
        final long expiresAt;

        CacheEntry(Object value, long expiresAt) {
            this.value = value;
            this.expiresAt = expiresAt;
        }
    }

    public CamdxSandboxService(
            @Value("${camdx.sandbox.base-url:https://sbh-api.tsc.gov.kh}") String baseUrl,
            @Value("${camdx.sandbox.token:}") String token
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(4000);
        factory.setReadTimeout(6000);
        this.restTemplate = new RestTemplate(factory);
        this.baseUrl = baseUrl.replaceAll("/$", "");
        this.token = token == null ? "" : token.trim();
    }

    public boolean isConfigured() {
        return !token.isEmpty();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getObject(String path) {
        if (!isConfigured()) return Collections.emptyMap();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(token);
            headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
            ResponseEntity<Map> resp = restTemplate.exchange(
                    baseUrl + path,
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    Map.class
            );
            return resp.getBody() != null ? (Map<String, Object>) resp.getBody() : Collections.emptyMap();
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getItems(String path) {
        Map<String, Object> body = getObject(path);
        Object items = body.get("items");
        if (items instanceof List) {
            return (List<Map<String, Object>>) items;
        }
        return Collections.emptyList();
    }

    public List<Map<String, Object>> fetchFacilities(int limit) {
        return getItems("/moh/open-api/v1/facilities?limit=" + limit);
    }

    public List<Map<String, Object>> fetchPractitioners(int limit) {
        return getItems("/moh/open-api/v1/practitioners?limit=" + limit);
    }

    public Map<String, Object> fetchPerson(String personId) {
        return getObject("/moi/open-api/v1/people/" + personId);
    }

    public List<Map<String, Object>> fetchPersonCoverages(String personId) {
        return getItems("/moi/open-api/v1/people/" + personId + "/coverages");
    }

    public List<Map<String, Object>> fetchPersonClinicalSummaries(String personId) {
        return getItems("/moi/open-api/v1/people/" + personId + "/clinical-summaries");
    }

    public List<Map<String, Object>> fetchPersonAppointments(String personId) {
        return getItems("/moi/open-api/v1/people/" + personId + "/appointments");
    }

    public List<Map<String, Object>> fetchPersonReferrals(String personId) {
        return getItems("/moi/open-api/v1/people/" + personId + "/referrals");
    }

    public List<Map<String, Object>> fetchPersonHouseholds(String personId) {
        return getItems("/moi/open-api/v1/people/" + personId + "/households");
    }

    public List<Map<String, Object>> fetchPersonBirthNotices(String personId) {
        return getItems("/moi/open-api/v1/people/" + personId + "/birth-notices");
    }

    public List<Map<String, Object>> fetchPersonIdentityDocs(String personId) {
        return getItems("/moi/open-api/v1/people/" + personId + "/identity-documents");
    }

    public List<Map<String, Object>> fetchAppointments(int limit) {
        return getItems("/moh/open-api/v1/appointments?limit=" + limit);
    }

    public List<Map<String, Object>> fetchReferrals(int limit) {
        return getItems("/moh/open-api/v1/referrals?limit=" + limit);
    }

    public List<Map<String, Object>> fetchSignatureChecks(int limit) {
        return getItems("/verify/open-api/v1/signature-checks?limit=" + limit);
    }

    public List<Map<String, Object>> fetchHouseholdCoverages(String householdId) {
        return getItems("/moi/open-api/v1/households/" + householdId + "/coverages");
    }

    public List<Map<String, Object>> fetchPersonPaymentStatuses(String personId) {
        return getItems("/moi/open-api/v1/people/" + personId + "/payment-statuses");
    }

    public List<Map<String, Object>> fetchMopCoverages(int limit) {
        return getItems("/mop/open-api/v1/coverages?limit=" + limit);
    }

    public List<Map<String, Object>> fetchMopGeoAreas(int limit) {
        return getItems("/mop/open-api/v1/geo-areas?limit=" + limit);
    }

    public List<Map<String, Object>> fetchMlvtCoverages(int limit) {
        return getItems("/mlvt/open-api/v1/coverages?limit=" + limit);
    }

    public List<Map<String, Object>> fetchMlvtPaymentStatuses(int limit) {
        return getItems("/mlvt/open-api/v1/payment-statuses?limit=" + limit);
    }

    public List<Map<String, Object>> fetchMohLicenses(int limit) {
        return getItems("/moh/open-api/v1/licenses?limit=" + limit);
    }

    public List<Map<String, Object>> fetchMohEventNotifications(int limit) {
        return getItems("/moh/open-api/v1/event-notifications?limit=" + limit);
    }

    /**
     * Resolves a citizen's combined NSSF (MLVT), IDPoor (MOP/Household), and HEF (MOH) social protection eligibility.
     */
    public Map<String, Object> fetchCrossMinistryCoverage(String personId) {
        List<Map<String, Object>> personalCovs = fetchPersonCoverages(personId);
        List<Map<String, Object>> households = fetchPersonHouseholds(personId);
        List<Map<String, Object>> householdCovs = new ArrayList<>();
        if (!households.isEmpty()) {
            Object hid = households.get(0).get("household_id") != null
                    ? households.get(0).get("household_id")
                    : households.get(0).get("id");
            if (hid != null) {
                householdCovs = fetchHouseholdCoverages(String.valueOf(hid));
            }
        }
        List<Map<String, Object>> payments = fetchPersonPaymentStatuses(personId);

        List<String> tags = new ArrayList<>();
        Set<String> seenProgs = new LinkedHashSet<>();
        String nssfRef = "N/A";
        String idPoorRef = "N/A";
        boolean nssfEligible = false;
        boolean idPoorEligible = false;
        boolean hefEligible = false;

        List<Map<String, Object>> combined = new ArrayList<>(personalCovs);
        combined.addAll(householdCovs);
        for (Map<String, Object> c : combined) {
            String prog = String.valueOf(c.getOrDefault("programme_code", ""));
            String status = String.valueOf(c.getOrDefault("status", ""));
            String ref = String.valueOf(c.getOrDefault("program_record_ref", ""));
            if (!prog.isEmpty() && seenProgs.add(prog + ":" + status)) {
                tags.add(prog + " (" + status + ")");
            }
            if ("NSSF".equalsIgnoreCase(prog)) {
                if (!ref.isEmpty()) nssfRef = ref;
                if ("ELIGIBLE".equalsIgnoreCase(status)) nssfEligible = true;
            } else if ("IDPOOR".equalsIgnoreCase(prog)) {
                if (!ref.isEmpty()) idPoorRef = ref;
                if ("ELIGIBLE".equalsIgnoreCase(status)) idPoorEligible = true;
            } else if ("HEF".equalsIgnoreCase(prog)) {
                if ("ELIGIBLE".equalsIgnoreCase(status)) hefEligible = true;
            }
        }

        String paymentStatusText = "No MLVT record";
        if (!payments.isEmpty()) {
            Map<String, Object> pay = payments.get(0);
            paymentStatusText = pay.getOrDefault("program", "NSSF") + " "
                    + pay.getOrDefault("status", "PENDING") + " ("
                    + pay.getOrDefault("amount", "0") + " " + pay.getOrDefault("currency", "KHR") + ")";
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("source", "CamDX Cross-Ministry (MLVT NSSF • MOP IDPoor • MOH HEF)");
        out.put("personId", personId);
        out.put("personalCoverages", personalCovs);
        out.put("householdCoverages", householdCovs);
        out.put("paymentStatuses", payments);
        out.put("nssfRef", nssfRef);
        out.put("idPoorRef", idPoorRef);
        out.put("nssfEligible", nssfEligible);
        out.put("idPoorEligible", idPoorEligible);
        out.put("hefEligible", hefEligible);
        out.put("nssfPaymentStatus", paymentStatusText);
        out.put("coverageLabel", tags.isEmpty() ? "Standard Citizen" : String.join(" • ", tags));
        return out;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getNationalSocialProtectionSummary() {
        long now = System.currentTimeMillis();
        CacheEntry cached = cache.get("socialProtection");
        if (cached != null && cached.expiresAt > now) {
            return (Map<String, Object>) cached.value;
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("source", "CamDX Sandbox API (sbh-api.tsc.gov.kh: MOP • MLVT • MOH)");
        out.put("idPoorCoverages", slice(fetchMopCoverages(15), 8));
        out.put("geoAreas", slice(fetchMopGeoAreas(15), 10));
        out.put("nssfCoverages", slice(fetchMlvtCoverages(15), 8));
        out.put("nssfPaymentStatuses", slice(fetchMlvtPaymentStatuses(15), 8));
        out.put("mohLicenses", slice(fetchMohLicenses(15), 8));
        out.put("mohEvents", slice(fetchMohEventNotifications(10), 5));
        cache.put("socialProtection", new CacheEntry(out, now + CACHE_TTL_MS));
        return out;
    }

    private List<Map<String, Object>> slice(List<Map<String, Object>> list, int max) {
        if (list == null || list.isEmpty()) return Collections.emptyList();
        return new ArrayList<>(list.subList(0, Math.min(max, list.size())));
    }

    public Map<String, Object> verifyCitizenIdentity(String personId) {
        Map<String, Object> person = fetchPerson(personId);
        Map<String, Object> social = fetchCrossMinistryCoverage(personId);
        List<Map<String, Object>> idVerifications = getItems("/moi/open-api/v1/people/" + personId + "/identity-verifications");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("source", "CamDX Sandbox API (sbh-api.tsc.gov.kh)");
        out.put("person", person);
        out.put("coverages", social.get("personalCoverages"));
        out.put("householdCoverages", social.get("householdCoverages"));
        out.put("paymentStatuses", social.get("paymentStatuses"));
        out.put("nssfEligible", social.get("nssfEligible"));
        out.put("idPoorEligible", social.get("idPoorEligible"));
        out.put("hefEligible", social.get("hefEligible"));
        out.put("nssfPaymentStatus", social.get("nssfPaymentStatus"));
        out.put("identityVerifications", idVerifications);
        out.put("live", !person.isEmpty());
        return out;
    }
}
