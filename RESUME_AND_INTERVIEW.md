# Phase 9 — Resume Description & Interview Guide
## AI-Powered Hospital Treatment Cost Optimizer

---

## RESUME BULLET POINTS

**Developed an AI-Powered Hospital Treatment Cost Optimizer** using Java 17, Spring Boot 3.2, Spring
Security, Spring Data JPA/Hibernate, and MySQL, featuring a custom multi-factor recommendation
algorithm that ranks hospitals by weighted scoring across 4 dimensions.

**Designed and implemented a recommendation engine** using a normalized weighted-score formula
(40% Success Rate + 30% Cost Efficiency + 20% Quality Rating + 10% Insurance Coverage) that
processes hospital-treatment data to surface top-5 ranked hospitals from a pool of candidates.

**Built full-stack web application** with Thymeleaf templating, Bootstrap 5, and Chart.js dashboards
providing real-time score visualization, cost comparison, and insurance analysis across 12+ hospitals
and 10 treatment types.

**Implemented Spring Security** with BCrypt password hashing, session management, CSRF protection,
and role-based access control (USER / ADMIN), including form login, remember-me, and custom
authentication flow.

**Architected 7-table normalized MySQL schema** (User, Hospital, Treatment, HospitalTreatment,
InsuranceProvider, PatientDetails, RecommendationHistory) with JPA relationships, JPQL custom
queries, and Hibernate ORM.

**Built RESTful APIs** (/api/v1/recommend, /api/v1/hospitals, /api/v1/compare) for frontend
integration, hospital comparison, and recommendation history retrieval with proper HTTP semantics.

**Wrote comprehensive test suite** using JUnit 5, Mockito, and Spring's MockMvc covering unit tests
for the ranking algorithm, service-layer mocking, controller tests with @WebMvcTest, and integration
tests with @SpringBootTest.

---

## INTERVIEW EXPLANATION

### "Walk me through your project"

"I built a hospital recommendation system where patients enter their treatment needs, city, insurance
provider, and budget, and the system recommends the top 5 hospitals ranked by a weighted scoring
algorithm. The core innovation is the recommendation engine: I normalize four factors — success rate,
treatment cost, quality rating, and insurance coverage — each to a 0–100 scale, then apply weights:
40% success, 30% cost efficiency, 20% quality, 10% insurance. The hospital with the highest
composite score ranks first."

### "Explain the recommendation algorithm"

"The key insight is that raw numbers aren't comparable — a cost of ₹200,000 and a success rate of
95% are on completely different scales. So I normalize first:

- **Success score**: Direct — the raw percentage IS the score (0–100).
- **Cost score**: Inverse min-max. score = 100 × (maxCost - thisCost) / (maxCost - minCost).
  The cheapest hospital gets 100, the most expensive gets 0.
- **Quality score**: Rating is 1–5, so I map it: score = (rating - 1) / 4 × 100.
- **Insurance score**: Tiered — 70%+ coverage = 100 points, 30–70% = 50 points, below 30% = 0.

Then I apply: Overall = 0.4×success + 0.3×cost + 0.2×quality + 0.1×insurance.
Sort descending, take top 5, assign ranks."

### "Why did you choose these specific weights?"

"The 40-30-20-10 split reflects medical decision-making priorities. Success rate is paramount — a
patient chooses a hospital first by clinical outcomes. Cost is second because healthcare affordability
is a major barrier in India. Quality rating captures infrastructure and experience. Insurance is last
not because it's unimportant, but because it's more of a filter than a primary differentiator. The
weights are configurable — in a production system they'd be tunable per use case."

### "How does Spring Security work in your application?"

"The security config defines a filter chain. All requests to /auth/** are public. Everything else
requires authentication. I use form-based login at /auth/login, which Spring Security intercepts at
POST /auth/login, calls my UserDetailsService.loadUserByUsername() to load the user, then BCrypt
compares the hashed password. On success, the session is created and the user is redirected to
/dashboard. I also configured Remember-Me with a 7-day token."

### "How did you design the database?"

"I have 7 tables. The key design decision was separating Hospital from HospitalTreatment — this is
a junction table with extra data (cost, success rate, duration) since the same treatment costs
different amounts at different hospitals and has different success rates. InsuranceProvider is a
many-to-many between Hospital and insurance companies. RecommendationHistory stores every session's
output so users can review past queries."

### "What was the hardest technical challenge?"

"The normalization edge cases in the algorithm. When all hospitals charge the same cost, my inverse
min-max formula divides by zero (maxCost - minCost = 0). I handle this explicitly: if the range is
zero, everyone gets 100 (cost is not a differentiating factor). Similarly, if no insurance provider
is specified, I assign a neutral 50 rather than penalizing — otherwise users without insurance
would systematically get lower recommendations."

### "How would you scale this to production?"

"Four areas: First, caching — hospital data changes infrequently, so I'd add Redis with @Cacheable
on the scoring queries. Second, the recommendation engine is stateless and pure Java, so it's trivially
parallelizable with parallel streams for large candidate sets. Third, I'd add an async history-saving
step using @Async so the patient doesn't wait for DB writes. Fourth, for a microservices architecture,
the recommendation engine could be extracted as its own service with a REST API, allowing different
frontends (web, mobile, third-party) to consume it."

---

## KEY TECHNOLOGIES TO MENTION

| Technology | What you used it for |
|---|---|
| Java 17 | Records, sealed classes, text blocks, pattern matching |
| Spring Boot 3.2 | Auto-configuration, embedded Tomcat, starter packs |
| Spring Security 6 | Authentication, authorization, CSRF, session management |
| Spring Data JPA | Repository abstraction, JPQL queries, pagination |
| Hibernate 6 | ORM, lazy/eager loading, cascade types |
| MySQL 8 | Relational schema, joins, indexes on cost/city columns |
| Thymeleaf 3 | Server-side rendering, form binding, Spring Security extras |
| Bootstrap 5 | Responsive layout, cards, progress bars, modals |
| Chart.js 4 | Bar charts for score comparison, dashboard analytics |
| Maven | Dependency management, build lifecycle |
| JUnit 5 + Mockito | Unit and integration tests |
| Lombok | @Data, @Builder, @RequiredArgsConstructor to reduce boilerplate |
