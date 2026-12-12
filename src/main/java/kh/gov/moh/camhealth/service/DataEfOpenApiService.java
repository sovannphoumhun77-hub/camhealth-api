package kh.gov.moh.camhealth.service;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DataEfOpenApiService {

    private static final String BASE = "https://data.mef.gov.kh/api/v1";
    private static final long CACHE_TTL_MS = 10 * 60 * 1000L; // 10 minutes (stays well under 24 req/min limit)

    private final RestTemplate restTemplate;
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public DataEfOpenApiService() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.restTemplate = new RestTemplate(factory);
    }

    private static class CacheEntry {
        final Object value;
        final long expiresAt;

        CacheEntry(Object value, long expiresAt) {
            this.value = value;
            this.expiresAt = expiresAt;
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fetchJson(String key, String url) {
        long now = System.currentTimeMillis();
        CacheEntry existing = cache.get(key);
        if (existing != null && existing.expiresAt > now) {
            return (Map<String, Object>) existing.value;
        }
        try {
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            if (response != null) {
                cache.put(key, new CacheEntry(response, now + CACHE_TTL_MS));
                return response;
            }
        } catch (Exception ignored) {
            if (existing != null) {
                return (Map<String, Object>) existing.value;
            }
        }
        return Collections.emptyMap();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getEnvironmentSummary(String province) {
        String target = (province == null || province.trim().isEmpty()) ? "Phnom Penh" : province.trim();

        Map<String, Object> aqiResp = fetchJson("aqi", BASE + "/realtime-api/aqi");
        Map<String, Object> weatherResp = fetchJson("weather", BASE + "/realtime-api/weather");
        Map<String, Object> uvResp = fetchJson("uv", BASE + "/realtime-api/uv");

        Map<String, Object> aqiRow = findProvinceRow((List<Map<String, Object>>) aqiResp.get("data"), target);
        Map<String, Object> weatherRow = findProvinceRow((List<Map<String, Object>>) weatherResp.get("data"), target);
        Map<String, Object> uvRow = findProvinceRow((List<Map<String, Object>>) uvResp.get("data"), target);

        double pm25 = toDouble(aqiRow.get("pm2_5"), 25.0);
        int epa = (int) toDouble(aqiRow.get("us_epa_index"), 2);
        double tempC = toDouble(weatherRow.get("temp_c"), 31.0);
        double feelsLikeC = toDouble(weatherRow.get("feelslike_c"), 34.0);
        int humidity = (int) toDouble(weatherRow.get("humidity"), 65);
        String condition = "Sunny";
        if (weatherRow.get("condition") instanceof Map) {
            Object txt = ((Map<?, ?>) weatherRow.get("condition")).get("text");
            if (txt != null) condition = String.valueOf(txt);
        }
        double uv = toDouble(uvRow.get("uv"), 7.0);

        String aqiStatus = epa <= 1 ? "Good" : epa == 2 ? "Moderate" : "Sensitive Alert";
        String advisory;
        if (uv >= 8.0) {
            advisory = "High UV (" + uv + ") & " + tempC + "°C in " + target + ". Seniors & children should stay hydrated and avoid midday sun.";
        } else if (epa >= 3 || pm25 > 35.0) {
            advisory = "PM2.5 is " + pm25 + " µg/m³ (" + aqiStatus + "). Wear a mask outdoors if you have asthma or heart conditions.";
        } else {
            advisory = condition + " (" + tempC + "°C) • Air quality is " + aqiStatus + " (PM2.5: " + pm25 + "). Safe for outdoor walks.";
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("source", "data.mef.gov.kh (Official MEF Real-Time API)");
        out.put("province", target);
        out.put("tempC", tempC);
        out.put("feelsLikeC", feelsLikeC);
        out.put("humidity", humidity);
        out.put("condition", condition);
        out.put("uvIndex", uv);
        out.put("pm25", pm25);
        out.put("epaIndex", epa);
        out.put("aqiStatus", aqiStatus);
        out.put("advisory", advisory);
        out.put("live", !aqiRow.isEmpty() || !weatherRow.isEmpty());
        return out;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getUsdExchangeRate() {
        Map<String, Object> fxResp = fetchJson("exchange-rate", BASE + "/realtime-api/exchange-rate");
        List<Map<String, Object>> rows = (List<Map<String, Object>>) fxResp.get("data");
        double usdKhr = 4073.0;
        String validDate = "Latest";
        boolean live = false;
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                if ("USD".equalsIgnoreCase(String.valueOf(row.get("currency_id")))) {
                    usdKhr = toDouble(row.get("average"), 4073.0);
                    if (row.get("valid_date") != null) validDate = String.valueOf(row.get("valid_date"));
                    live = true;
                    break;
                }
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("source", "data.mef.gov.kh (NBC Exchange Rate API)");
        out.put("currency", "USD/KHR");
        out.put("rate", usdKhr);
        out.put("validDate", validDate);
        out.put("live", live);
        return out;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getNationalHealthOpenData() {
        Map<String, Object> hospResp = fetchJson(
                "public-hospitals-2022",
                BASE + "/public-datasets/pd_6768d9b031140500019758c4/json?page=1&page_size=30"
        );
        Map<String, Object> nssfResp = fetchJson(
                "nssf-members",
                BASE + "/public-datasets/pd_67a585fc66a35300013bf9bf/json?page=1&page_size=10"
        );

        List<Map<String, Object>> hospitalStats = new ArrayList<>();
        Object hospItems = hospResp.get("items");
        if (hospItems instanceof List) {
            for (Map<String, Object> row : (List<Map<String, Object>>) hospItems) {
                Map<String, Object> clean = new LinkedHashMap<>();
                clean.put("province", row.get("province"));
                clean.put("publicService", row.get("public service"));
                clean.put("referrals", row.get("number of referrals"));
                clean.put("totalPatients", row.get("total number of patients"));
                clean.put("hospitalizedDays", row.get("number of days the patient is hospitalized"));
                hospitalStats.add(clean);
            }
        }

        List<Map<String, Object>> nssfStats = new ArrayList<>();
        Object nssfItems = nssfResp.get("items");
        if (nssfItems instanceof List) {
            for (Map<String, Object> row : (List<Map<String, Object>>) nssfItems) {
                Map<String, Object> clean = new LinkedHashMap<>();
                clean.put("description", row.get("description"));
                clean.put("total", row.get("total"));
                clean.put("headOffices", row.get("head offices"));
                clean.put("provincialBranches", row.get("provincial branches"));
                nssfStats.add(clean);
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("source", "data.mef.gov.kh (MoH & NSSF Public Datasets)");
        out.put("hospitalDatasetId", "pd_6768d9b031140500019758c4");
        out.put("nssfDatasetId", "pd_67a585fc66a35300013bf9bf");
        out.put("provincialHospitals", hospitalStats);
        out.put("nssfStats", nssfStats);
        out.put("environment", getEnvironmentSummary("Phnom Penh"));
        out.put("exchangeRate", getUsdExchangeRate());
        return out;
    }

    public String formatKhrToUsd(String khrAmount, double usdRate) {
        if (khrAmount == null) return "";
        String digits = khrAmount.replaceAll("[^0-9]", "");
        if (digits.isEmpty() || usdRate <= 0) return "";
        try {
            long khr = Long.parseLong(digits);
            if (khr == 0) return "$0.00 USD";
            double usd = khr / usdRate;
            return String.format(Locale.US, "$%.2f USD", usd);
        } catch (NumberFormatException e) {
            return "";
        }
    }

    private Map<String, Object> findProvinceRow(List<Map<String, Object>> rows, String province) {
        if (rows == null || rows.isEmpty()) return Collections.emptyMap();
        for (Map<String, Object> r : rows) {
            Object name = r.get("name");
            if (name != null && province.equalsIgnoreCase(String.valueOf(name))) {
                return r;
            }
        }
        return rows.get(0);
    }

    private double toDouble(Object val, double fallback) {
        if (val instanceof Number) return ((Number) val).doubleValue();
        if (val != null) {
            try {
                return Double.parseDouble(String.valueOf(val));
            } catch (NumberFormatException ignored) {
            }
        }
        return fallback;
    }
}
