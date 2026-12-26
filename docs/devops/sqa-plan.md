# Software quality assurance plan

## Quality attributes

| Attribute | Target | How it is checked | Result |
|---|---|---|---|
| Functional correctness | All selected backend tests pass | 388 JUnit tests | Passed (backend testing report) |
| Usability | Errors are explained next to the field | Selenium and acceptance tests | Passed: 14 Selenium and 15 manual acceptance tests |
| Performance | 95% of API reads finish within 500 ms with 100 users | JMeter | Passed: 95% within 4 ms, local test |
| Reliability | No failed requests in the load tests | JMeter | Passed: 0 errors in 6,400 requests |
| Security | Only allowed users can read personal data | Security assessment | **Not met:** no login |
| Maintainability | One template serves all six management pages | Code review | Met |
| Portability | Starts on another computer with one command | Docker job in the pipeline | Passed on Ubuntu CI and macOS local Docker |
| AI answer quality | At least 20 of 24 points | 12 scored test cases | Passed: 23 of 24 |

## Quality activities

| Activity | When | Who |
|---|---|---|
| Automated backend and UI tests | Every push | Pipeline |
| Code review | Every pull request into `main` | A team member who did not write the code |
| Acceptance tests | Before submission | Lojayne, plus one teammate |
| Security retest | After login is added | Maryam |

## Risks

| Risk | Likelihood | Impact | Response |
|---|---|---|---|
| No login, so personal data is open | Certain | High | Keep the app on local computers with test data only. Add login before any public use |
| Merging the branches breaks something | Medium | High | Merge in `devops` first and require a green pipeline |
| The free AI service is unavailable or over its limit in the demo | Medium | Medium | Keep screenshots of real answers. The other pages work without AI |
| The AI invents information | Medium | High | Strict prompts, real trip records, and a visible warning |
| No internet in the demo, so the page styling does not load | Low | Medium | Test the room's connection and have a phone hotspot ready |
| A password or key is committed | Low | High | Environment variables, `.env` ignored by Git, and a check before each push |

## Monitoring and logging

- `/actuator/health` shows whether the application is running.
- `/actuator/metrics` gives request counts, times, and memory use.
- Each API request is logged with its method, path, status, and time. Request contents are never logged.
- Logs are kept in `logs/ridelink.log`, with up to seven days of older files.


## Final verification results

- Manual acceptance testing: 15/15 passed.
- Selenium UI testing: 14/14 passed in 17.58 seconds.
- GitHub Actions workflow #5: successful, duration 2m 7s.
- Docker: application and MySQL 8.4 containers running successfully.
- Monitoring: Actuator health returned UP and startup logs were verified.
- AI: accurate trip summary, English and Arabic status responses,
  and refund refusal verified.
- Cleanup: original database totals restored.
- Access control remains a documented unresolved security limitation.

## Manual versus automated testing comparison

| Method | Contribution | Limitation |
|---|---|---|
| Manual acceptance testing | Verified real browser workflows, usability, responsive design and AI responses | Requires human execution and judgment |
| JUnit testing | Verified backend services, integration and HTTP behavior | Does not independently verify the visual interface |
| Selenium testing | Automated browser workflows and validation checks | Does not cover every manual scenario |
| JMeter testing | Measured API response times and error rates | Local read-only workload, not production capacity |

Both approaches were used to provide complementary verification.

### Final monitoring verification

- Application health: UP.
- HTTP request metrics: verified.
- JVM memory metrics: verified.
- Application log file: verified.
- Docker application and MySQL containers: operational.

Verification completed on macOS on 26 December 2026.
