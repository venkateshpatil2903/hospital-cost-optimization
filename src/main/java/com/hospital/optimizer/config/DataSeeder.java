package com.hospital.optimizer.config;

import com.hospital.optimizer.entity.*;
import com.hospital.optimizer.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * DataSeeder
 * ------------------------------------------------------------------
 * Generates a large, realistic dataset for the app at application
 * startup — instead of hand-typing thousands of SQL rows.
 *
 * Why this exists:
 *  - data.sql only runs automatically for embedded databases unless
 *    spring.sql.init.mode=always is set, which this project never set.
 *    That is why the MySQL database was empty even though data.sql
 *    existed in the repo.
 *  - Even with that fixed, a project like this needs hundreds of
 *    hospitals and thousands of hospital/treatment/insurance
 *    combinations. Typing that by hand doesn't scale. Instead we
 *    generate it programmatically with realistic Indian hospital
 *    names, cities, treatment categories and price bands, using a
 *    fixed random seed so results are reproducible.
 *
 * Behaviour:
 *  - Runs once, only if the hospitals table is empty (safe to restart
 *    the app / redeploy without duplicating data).
 *  - Creates ~150 hospitals across 20 Indian cities, ~40 treatments
 *    across 16 medical categories, several thousand hospital-treatment
 *    price/quality records, thousands of insurance-provider links, and
 *    two login accounts (admin + demo user) so the app is usable
 *    immediately after startup.
 * ------------------------------------------------------------------
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final HospitalRepository hospitalRepository;
    private final TreatmentRepository treatmentRepository;
    private final HospitalTreatmentRepository hospitalTreatmentRepository;
    private final InsuranceProviderRepository insuranceProviderRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private final Random random = new Random(42L); // fixed seed -> reproducible dataset

    // ---------------------------------------------------------------
    // Reference data pools
    // ---------------------------------------------------------------

    private static final String[] CITIES = {
            "Mumbai", "Delhi", "Bangalore", "Chennai", "Hyderabad", "Pune",
            "Kolkata", "Ahmedabad", "Jaipur", "Lucknow", "Chandigarh", "Kochi",
            "Coimbatore", "Nagpur", "Indore", "Bhopal", "Surat", "Patna",
            "Vadodara", "Visakhapatnam"
    };

    // Chains that recur across several cities (multi-branch hospital groups)
    private static final String[] CHAINS = {
            "Apollo Hospitals", "Fortis Healthcare", "Max Healthcare", "Manipal Hospitals",
            "Narayana Health", "Aster Hospitals", "Columbia Asia Hospital", "Care Hospitals",
            "Yashoda Hospitals", "Global Hospitals", "Continental Hospitals", "KIMS Hospitals",
            "Rainbow Children's Hospital", "Sunshine Hospitals", "Wockhardt Hospitals",
            "Artemis Hospital", "Ruby Hall Clinic", "Paras Hospitals", "Sarvodaya Hospital",
            "Metro Hospitals", "Gleneagles Global Hospitals", "Medicover Hospitals",
            "Sancheti Institute", "BLK-Max Super Speciality Hospital"
    };

    // Single-location landmark institutions (fixed city, high reputation)
    private static final String[][] LANDMARKS = {
            {"AIIMS", "Delhi"}, {"Sir Ganga Ram Hospital", "Delhi"},
            {"PGIMER", "Chandigarh"}, {"Tata Memorial Hospital", "Mumbai"},
            {"Kokilaben Dhirubhai Ambani Hospital", "Mumbai"}, {"Lilavati Hospital", "Mumbai"},
            {"Hinduja Hospital", "Mumbai"}, {"Jaslok Hospital", "Mumbai"},
            {"NIMHANS", "Bangalore"}, {"Sankara Nethralaya", "Chennai"},
            {"MIOT International", "Chennai"}, {"Amrita Institute of Medical Sciences", "Kochi"},
            {"Deenanath Mangeshkar Hospital", "Pune"}, {"Medanta - The Medicity", "Chandigarh"}
    };

    private static final String[] GENERIC_SUFFIXES = {
            "General Hospital", "Multispecialty Hospital", "Institute of Medical Sciences",
            "City Care Hospital", "Health City", "Medical Center", "Super Speciality Hospital"
    };

    private static final String[] INSURANCE_POOL = {
            "Star Health", "HDFC Ergo Health", "Niva Bupa", "Care Health Insurance",
            "Bajaj Allianz", "ICICI Lombard", "Max Bupa", "Religare Health",
            "National Insurance", "New India Assurance", "Aditya Birla Health",
            "ManipalCigna", "Tata AIG Health", "SBI Health Insurance"
    };

    /** name, category, description, minCost, maxCost, minDays, maxDays */
    private static final Object[][] TREATMENTS = {
            {"Cardiac Bypass Surgery", "Cardiology", "Coronary artery bypass grafting (CABG)", 180000, 380000, 6, 10},
            {"Angioplasty", "Cardiology", "Balloon angioplasty with stenting", 120000, 280000, 2, 4},
            {"Pacemaker Implantation", "Cardiology", "Permanent cardiac pacemaker insertion", 250000, 450000, 3, 5},
            {"Heart Valve Replacement", "Cardiology", "Prosthetic heart valve replacement surgery", 300000, 550000, 7, 12},
            {"Knee Replacement", "Orthopedics", "Total knee arthroplasty", 130000, 260000, 4, 7},
            {"Hip Replacement", "Orthopedics", "Total hip arthroplasty", 150000, 300000, 5, 8},
            {"Spinal Fusion", "Orthopedics", "Lumbar spinal fusion surgery", 200000, 420000, 5, 9},
            {"Arthroscopy", "Orthopedics", "Minimally invasive joint surgery", 60000, 140000, 1, 3},
            {"Cancer Chemotherapy", "Oncology", "IV chemotherapy protocol (per cycle)", 60000, 180000, 1, 3},
            {"Radiation Therapy", "Oncology", "External beam radiation therapy course", 150000, 350000, 15, 30},
            {"Tumor Resection Surgery", "Oncology", "Surgical removal of malignant tumor", 200000, 500000, 5, 10},
            {"Bone Marrow Transplant", "Oncology", "Allogeneic/autologous BMT", 800000, 2200000, 20, 40},
            {"Cataract Surgery", "Ophthalmology", "Phacoemulsification with IOL implant", 20000, 60000, 1, 1},
            {"LASIK Eye Surgery", "Ophthalmology", "Laser vision correction", 30000, 90000, 1, 1},
            {"Retinal Detachment Surgery", "Ophthalmology", "Vitreoretinal surgery", 60000, 150000, 2, 4},
            {"Appendectomy", "General Surgery", "Laparoscopic appendix removal", 50000, 120000, 2, 4},
            {"Gallbladder Removal", "General Surgery", "Laparoscopic cholecystectomy", 60000, 140000, 2, 4},
            {"Hernia Repair", "General Surgery", "Laparoscopic hernia repair", 45000, 110000, 2, 3},
            {"Bariatric Surgery", "General Surgery", "Weight-loss (gastric sleeve/bypass) surgery", 250000, 500000, 4, 7},
            {"Kidney Transplant", "Urology", "Live donor kidney transplantation", 500000, 1000000, 10, 15},
            {"Prostate Surgery (TURP)", "Urology", "Transurethral resection of the prostate", 80000, 180000, 3, 5},
            {"Kidney Stone Removal", "Urology", "Laser lithotripsy for renal calculi", 50000, 130000, 1, 3},
            {"MRI Brain Scan", "Radiology", "High-resolution 3T MRI with contrast", 6000, 18000, 1, 1},
            {"CT Whole Body Scan", "Radiology", "Contrast-enhanced CT imaging", 8000, 22000, 1, 1},
            {"PET-CT Scan", "Radiology", "Positron emission tomography scan", 20000, 45000, 1, 1},
            {"Brain Tumor Surgery", "Neurology", "Craniotomy for tumor excision", 300000, 700000, 8, 15},
            {"Stroke Management", "Neurology", "Acute ischemic stroke thrombolysis + care", 150000, 350000, 5, 10},
            {"Epilepsy Surgery", "Neurology", "Resective epilepsy surgery", 350000, 650000, 7, 12},
            {"Endoscopy (Upper GI)", "Gastroenterology", "Diagnostic upper GI endoscopy", 8000, 20000, 1, 1},
            {"Colonoscopy", "Gastroenterology", "Diagnostic/therapeutic colonoscopy", 10000, 25000, 1, 1},
            {"Liver Transplant", "Gastroenterology", "Living/deceased donor liver transplant", 1500000, 3000000, 15, 25},
            {"Tonsillectomy", "ENT", "Surgical removal of tonsils", 40000, 90000, 1, 3},
            {"Cochlear Implant Surgery", "ENT", "Cochlear implantation for hearing loss", 600000, 1100000, 3, 6},
            {"Sinus Surgery (FESS)", "ENT", "Functional endoscopic sinus surgery", 50000, 110000, 1, 3},
            {"Normal Delivery", "Gynecology", "Assisted vaginal delivery with maternity care", 40000, 100000, 2, 4},
            {"Cesarean Section", "Gynecology", "C-section delivery with maternity care", 70000, 160000, 3, 6},
            {"Hysterectomy", "Gynecology", "Laparoscopic uterus removal", 90000, 200000, 3, 6},
            {"Pediatric Cardiac Surgery", "Pediatrics", "Congenital heart defect correction", 250000, 550000, 7, 14},
            {"Neonatal Intensive Care", "Pediatrics", "NICU stay and care (per admission)", 100000, 300000, 5, 15},
            {"Dialysis (per session)", "Nephrology", "Hemodialysis session", 1500, 4000, 1, 1},
            {"Nephrectomy", "Nephrology", "Surgical kidney removal", 150000, 320000, 5, 9},
            {"Lung Function & Bronchoscopy", "Pulmonology", "Diagnostic bronchoscopy with biopsy", 25000, 60000, 1, 2},
            {"Tuberculosis Treatment Program", "Pulmonology", "Full-course anti-TB therapy & monitoring", 15000, 45000, 30, 180},
            {"Skin Grafting", "Dermatology", "Reconstructive skin graft surgery", 60000, 150000, 3, 7},
            {"Dental Implant", "Dental", "Single-tooth titanium implant with crown", 25000, 60000, 1, 3}
    };

    @Override
    @Transactional
    public void run(String... args) {
        if (hospitalRepository.count() > 0) {
            log.info("DataSeeder: hospitals table already has data — skipping seed.");
            return;
        }

        log.info("DataSeeder: empty database detected — generating dataset...");

        List<Treatment> treatments = seedTreatments();
        List<Hospital> hospitals = seedHospitals();
        long htCount = seedHospitalTreatments(hospitals, treatments);
        long insCount = seedInsuranceProviders(hospitals);
        seedUsers();

        log.info("DataSeeder: done. {} hospitals, {} treatments, {} hospital-treatment records, {} insurance links.",
                hospitals.size(), treatments.size(), htCount, insCount);
    }

    // ---------------------------------------------------------------
    // Treatments
    // ---------------------------------------------------------------
    private List<Treatment> seedTreatments() {
        List<Treatment> list = new ArrayList<>();
        for (Object[] t : TREATMENTS) {
            list.add(Treatment.builder()
                    .name((String) t[0])
                    .category((String) t[1])
                    .description((String) t[2])
                    .build());
        }
        return treatmentRepository.saveAll(list);
    }

    // ---------------------------------------------------------------
    // Hospitals
    // ---------------------------------------------------------------
    private List<Hospital> seedHospitals() {
        List<Hospital> hospitals = new ArrayList<>();
        Set<String> usedNames = new HashSet<>();

        // 1) Landmark single-location institutions
        for (String[] lm : LANDMARKS) {
            hospitals.add(buildHospital(lm[0], lm[1], 4.5 + random.nextDouble() * 0.5));
            usedNames.add(lm[0] + "|" + lm[1]);
        }

        // 2) Chain branches: each chain gets 3-7 random city branches
        for (String chain : CHAINS) {
            int branches = 3 + random.nextInt(5);
            List<String> shuffledCities = new ArrayList<>(Arrays.asList(CITIES));
            Collections.shuffle(shuffledCities, random);
            int added = 0;
            for (String city : shuffledCities) {
                if (added >= branches) break;
                String key = chain + "|" + city;
                if (usedNames.contains(key)) continue;
                usedNames.add(key);
                hospitals.add(buildHospital(chain, city, 3.6 + random.nextDouble() * 1.3));
                added++;
            }
        }

        // 3) Generic local hospitals: fill every city with 2-4 more options
        for (String city : CITIES) {
            int extras = 2 + random.nextInt(3);
            for (int i = 0; i < extras; i++) {
                String suffix = GENERIC_SUFFIXES[random.nextInt(GENERIC_SUFFIXES.length)];
                String name = city + " " + suffix;
                String key = name + "|" + city;
                if (usedNames.contains(key)) continue;
                usedNames.add(key);
                hospitals.add(buildHospital(name, city, 3.2 + random.nextDouble() * 1.4));
            }
        }

        return hospitalRepository.saveAll(hospitals);
    }

    private Hospital buildHospital(String name, String city, double rating) {
        rating = Math.round(Math.min(rating, 5.0) * 10.0) / 10.0;
        int bedCount = 80 + random.nextInt(1200);
        int establishedYear = 1950 + random.nextInt(74);
        return Hospital.builder()
                .name(name)
                .city(city)
                .address(streetNumber() + ", " + areaName() + ", " + city)
                .qualityRating(rating)
                .contactNumber(randomPhoneNumber(city))
                .isActive(true)
                .bedCount(bedCount)
                .establishedYear(establishedYear)
                .build();
    }

    private String streetNumber() {
        return (1 + random.nextInt(300)) + "";
    }

    private String areaName() {
        String[] areas = {"Ring Road", "MG Road", "Sector 12", "Civil Lines", "Park Street",
                "Station Road", "Airport Road", "Hill View", "Lake Town", "New Colony"};
        return areas[random.nextInt(areas.length)];
    }

    private String randomPhoneNumber(String city) {
        return "0" + (100 + random.nextInt(900)) + "-" + (10000000 + random.nextInt(90000000));
    }

    // ---------------------------------------------------------------
    // Hospital <-> Treatment pricing/quality records
    // ---------------------------------------------------------------
    private long seedHospitalTreatments(List<Hospital> hospitals, List<Treatment> treatments) {
        List<HospitalTreatment> batch = new ArrayList<>();
        for (Hospital hospital : hospitals) {
            // quality factor: 0.7 (budget) .. 1.3 (premium), correlated with rating
            double qualityFactor = 0.7 + ((hospital.getQualityRating() - 3.0) / 2.0) * 0.6
                    + (random.nextDouble() - 0.5) * 0.2;

            // Each hospital offers a random subset of the treatment catalogue
            List<Treatment> pool = new ArrayList<>(treatments);
            Collections.shuffle(pool, random);
            int offerCount = 10 + random.nextInt(pool.size() - 9);
            for (int i = 0; i < offerCount; i++) {
                Treatment t = pool.get(i);
                Object[] def = findTreatmentDef(t.getName());
                int minCost = (int) def[3];
                int maxCost = (int) def[4];
                int minDays = (int) def[5];
                int maxDays = (int) def[6];

                double base = minCost + random.nextDouble() * (maxCost - minCost);
                BigDecimal cost = BigDecimal.valueOf(Math.max(500, base * qualityFactor))
                        .setScale(2, RoundingMode.HALF_UP);

                double successBase = 78 + (hospital.getQualityRating() - 3.0) * 6
                        + (random.nextDouble() - 0.5) * 8;
                double successRate = Math.max(60.0, Math.min(99.5, successBase));

                int duration = minDays + random.nextInt(Math.max(1, maxDays - minDays + 1));
                int availableSlots = random.nextInt(20);

                batch.add(HospitalTreatment.builder()
                        .hospital(hospital)
                        .treatment(t)
                        .cost(cost)
                        .successRate(Math.round(successRate * 10.0) / 10.0)
                        .avgDurationDays(duration)
                        .availableSlots(availableSlots)
                        .build());
            }
        }
        return hospitalTreatmentRepository.saveAll(batch).size();
    }

    private Object[] findTreatmentDef(String name) {
        for (Object[] t : TREATMENTS) {
            if (t[0].equals(name)) return t;
        }
        throw new IllegalStateException("Unknown treatment: " + name);
    }

    // ---------------------------------------------------------------
    // Insurance providers per hospital
    // ---------------------------------------------------------------
    private long seedInsuranceProviders(List<Hospital> hospitals) {
        List<InsuranceProvider> batch = new ArrayList<>();
        for (Hospital hospital : hospitals) {
            boolean government = hospital.getName().contains("AIIMS") || hospital.getName().contains("PGIMER");

            if (government) {
                batch.add(InsuranceProvider.builder()
                        .hospital(hospital).providerName("CGHS").coveragePercent(100.0).isActive(true).build());
                batch.add(InsuranceProvider.builder()
                        .hospital(hospital).providerName("Star Health").coveragePercent(50.0).isActive(true).build());
                continue;
            }

            List<String> pool = new ArrayList<>(Arrays.asList(INSURANCE_POOL));
            Collections.shuffle(pool, random);
            int count = 4 + random.nextInt(5);
            double ratingFactor = (hospital.getQualityRating() - 3.0) / 2.0;
            for (int i = 0; i < count && i < pool.size(); i++) {
                double coverage = 55 + ratingFactor * 20 + random.nextDouble() * 15;
                coverage = Math.max(45.0, Math.min(95.0, coverage));
                batch.add(InsuranceProvider.builder()
                        .hospital(hospital)
                        .providerName(pool.get(i))
                        .coveragePercent(Math.round(coverage * 10.0) / 10.0)
                        .isActive(true)
                        .build());
            }
        }
        return insuranceProviderRepository.saveAll(batch).size();
    }

    // ---------------------------------------------------------------
    // Bootstrap login accounts (so the app is usable right away)
    // ---------------------------------------------------------------
    private void seedUsers() {
        if (userRepository.count() > 0) return;

        userRepository.save(User.builder()
                .username("admin")
                .email("admin@hospitaloptimizer.com")
                .password(passwordEncoder.encode("Admin@123"))
                .role(User.Role.ROLE_ADMIN)
                .enabled(true)
                .build());

        userRepository.save(User.builder()
                .username("demo")
                .email("demo@hospitaloptimizer.com")
                .password(passwordEncoder.encode("Demo@123"))
                .role(User.Role.ROLE_USER)
                .enabled(true)
                .build());

        log.info("DataSeeder: created default accounts admin/Admin@123 and demo/Demo@123 — change these before deploying.");
    }
}
