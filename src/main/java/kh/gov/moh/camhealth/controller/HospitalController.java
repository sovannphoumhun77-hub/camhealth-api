package kh.gov.moh.camhealth.controller;

import kh.gov.moh.camhealth.model.Hospital;
import kh.gov.moh.camhealth.repository.HospitalRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/hospitals")
public class HospitalController {

    private final HospitalRepository hospitalRepo;

    public HospitalController(HospitalRepository hospitalRepo) {
        this.hospitalRepo = hospitalRepo;
    }

    @GetMapping
    public List<Hospital> listHospitals(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean erOnly,
            @RequestParam(required = false) Boolean nssfOnly,
            @RequestParam(required = false) String q
    ) {
        return hospitalRepo.findAll().stream()
                .filter(h -> category == null || category.equalsIgnoreCase("All") || h.getCategory().equalsIgnoreCase(category))
                .filter(h -> erOnly == null || !erOnly || h.isHasEr())
                .filter(h -> nssfOnly == null || !nssfOnly || h.isNssfFree())
                .filter(h -> {
                    if (q == null || q.trim().isEmpty()) return true;
                    String term = q.trim().toLowerCase();
                    return h.getName().toLowerCase().contains(term)
                            || h.getDoctor().toLowerCase().contains(term)
                            || h.getSpecialty().toLowerCase().contains(term);
                })
                .collect(Collectors.toList());
    }
}
