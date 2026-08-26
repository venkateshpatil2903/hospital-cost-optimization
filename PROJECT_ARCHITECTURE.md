# AI-Powered Hospital Treatment Cost Optimizer
## Complete Project Architecture & Implementation Guide

---

## PHASE 1 — System Architecture

### High-Level Design (HLD)

```
┌─────────────────────────────────────────────────────┐
│                  PRESENTATION LAYER                  │
│  Thymeleaf Templates │ REST APIs │ Bootstrap UI      │
└──────────────────────────┬──────────────────────────┘
                           │ HTTP/HTTPS
┌──────────────────────────▼──────────────────────────┐
│              SPRING SECURITY FILTER CHAIN            │
│  JWT / Session Auth │ Role-based Access Control      │
└──────────────────────────┬──────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────┐
│                  APPLICATION LAYER                   │
│  Controllers │ Services │ DTOs │ Recommendation Algo │
└──────────────────────────┬──────────────────────────┘
                           │ JPA / Hibernate
┌──────────────────────────▼──────────────────────────┐
│                    DATA LAYER                        │
│  MySQL │ Spring Data JPA Repositories               │
└─────────────────────────────────────────────────────┘
```

### Recommendation Formula
```
Overall Score = (0.40 × Success Rate Score)
              + (0.30 × Cost Score)
              + (0.20 × Quality Score)
              + (0.10 × Insurance Score)
```

Each sub-score is normalized to 0–100 before weighting.
- **Cost Score**: Inverse — lower cost = higher score
- **Success Rate Score**: Direct — higher rate = higher score
- **Quality Score**: Direct — higher rating = higher score
- **Insurance Score**: Binary/tiered — covered = 100, partial = 50, none = 0

---

## PHASE 2 — Project Structure

```
hospital-optimizer/
├── pom.xml
├── src/main/
│   ├── java/com/hospital/optimizer/
│   │   ├── HospitalOptimizerApplication.java
│   │   ├── config/
│   │   │   ├── SecurityConfig.java
│   │   │   └── WebMvcConfig.java
│   │   ├── controller/
│   │   │   ├── AuthController.java
│   │   │   ├── DashboardController.java
│   │   │   ├── PatientController.java
│   │   │   ├── RecommendationController.java
│   │   │   └── HospitalApiController.java
│   │   ├── dto/
│   │   │   ├── PatientRequestDTO.java
│   │   │   ├── HospitalScoreDTO.java
│   │   │   └── RecommendationResponseDTO.java
│   │   ├── entity/
│   │   │   ├── User.java
│   │   │   ├── Hospital.java
│   │   │   ├── Treatment.java
│   │   │   ├── HospitalTreatment.java
│   │   │   ├── InsuranceProvider.java
│   │   │   ├── PatientDetails.java
│   │   │   └── RecommendationHistory.java
│   │   ├── repository/
│   │   │   ├── UserRepository.java
│   │   │   ├── HospitalRepository.java
│   │   │   ├── TreatmentRepository.java
│   │   │   ├── HospitalTreatmentRepository.java
│   │   │   ├── InsuranceProviderRepository.java
│   │   │   ├── PatientDetailsRepository.java
│   │   │   └── RecommendationHistoryRepository.java
│   │   ├── service/
│   │   │   ├── RecommendationService.java
│   │   │   ├── HospitalService.java
│   │   │   ├── PatientService.java
│   │   │   ├── UserService.java
│   │   │   └── impl/
│   │   │       ├── RecommendationServiceImpl.java
│   │   │       ├── HospitalServiceImpl.java
│   │   │       ├── PatientServiceImpl.java
│   │   │       └── UserServiceImpl.java
│   │   └── algorithm/
│   │       ├── RecommendationEngine.java
│   │       └── ScoreNormalizer.java
│   └── resources/
│       ├── application.properties
│       ├── data.sql
│       └── templates/
│           ├── auth/login.html
│           ├── auth/register.html
│           ├── dashboard/index.html
│           ├── patient/form.html
│           ├── hospital/compare.html
│           └── recommendation/results.html
```
