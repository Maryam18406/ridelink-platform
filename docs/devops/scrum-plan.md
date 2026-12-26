# Scrum plan and record

> The completed work below is reconstructed from the Git history. It records what was done and when, not formal sprint meetings. Team: add any meetings that really took place.

## Team

| Member | Work |
|---|---|
| Maryam | Database, backend, backend testing, security assessment |
| Lojayne | Frontend, AI features, DevOps, quality assurance |
| Ibrahim | Big Data analytics (RideLink Analytics: Trip Demand Big Data) |

## Completed work

| Date (2026) | Result | Evidence |
|---|---|---|
| Dec 22 | Repository, first Docker and CI setup | Pull request #1 |
| Dec 23 | Requirements, project overview, relational schema | `docs/` |
| Dec 24 | Database, SQL queries, data exports | `database/` |
| Dec 25 | Spring Boot backend, API documentation, unit tests | `backend/` |
| Dec 26 | Integration tests, JMeter tests, ERD | `backend-testing` branch |
| Dec 26 | Dashboard, management pages, AI assistant, prompt evaluation | `frontend` branch |
| Dec 26 | Java Docker setup, CI pipeline, monitoring, Selenium tests | `devops` branch |

## Final sprint

**Goal:** one tested version on `main`, with every deliverable ready to submit.

| Task | Owner | Done when |
|---|---|---|
| Get the pipeline passing | Lojayne | Both jobs are green |
| Run the acceptance tests | Lojayne, plus one teammate | Every row in `acceptance-tests.md` has a result |
| Decide on registration and login | Whole team | It is built, or listed as out of scope |
| Review and merge into `main` | Maryam reviews | The pull request is approved and green |
| Finish the final report | Whole team | No placeholder notes remain |
| Practice the demo | Whole team | One full run without errors |

## Backlog against the requirements

| Requirement | Status | Note |
|---|---|---|
| FR1, FR2 Register and log in | Not done | No accounts or passwords exist |
| FR3 to FR7 User, driver, and vehicle information | Done | Through the management pages |
| FR8, FR9 Request a ride or delivery | Partly done | Entered in the Trips page, not by a logged-in rider |
| FR10 Check driver availability | Partly done | Shown when choosing a driver, but not enforced |
| FR11 Assign a driver | Done | Assigned by hand |
| FR12 Accept or reject requests | Not done | Needs driver accounts |
| FR13 Cancel a trip | Partly done | Status can be changed, but there are no cancellation rules |
| FR14 Track trip status | Done | Updated by hand |
| FR15 Record trip details | Partly done | Distance is not stored |
| FR16 Calculate the fare | Not done | The fare is typed in |
| FR17, FR20 Record and manage payments | Done | Simulated payments only |
| FR18 View trip history | Partly done | All trips are listed and searchable |
| FR19 Rate a driver | Done | Completed trips only, in the page |
| FR21 Reports | Partly done | Dashboard totals and SQL queries |
| FR22, FR23 AI summaries and chatbot | Done | GPT-OSS 120B through Groq |
| FR24, FR25 Manage users and trips | Done | No administrator login |
| FR26 Driver availability | Partly done | Changed by staff, not by the driver |
| FR27 Notifications | Not done | |

## Branching and merging strategy

| Branch | Purpose |
|---|---|
| `main` | The version to submit |
| `frontend` | Pages and AI features |
| `backend-testing` | Backend tests, performance tests, ERD |
| `devops` | Combines the branches and adds the pipeline |
| `develop`, `feature/project-setup` | The first Python setup, no longer used |

1. Work on a branch, not directly on `main`.
2. Push the branch. The pipeline runs by itself.
3. Open a pull request into `main`.
4. Another team member reviews it.
5. Merge only when the pipeline is green and the review is approved.
6. Never force-push a shared branch.

Only pull request #1 followed this process so far. The merge of `devops` into `main` should follow it too.


## Final sprint verification record

Maryam continued the final verification following Lojayne's
frontend, AI and DevOps implementation.

| Task | Status |
|---|---|
| Local Docker deployment | Completed |
| CI/CD pipeline verification | Completed |
| Selenium verification | 14/14 passed |
| Manual acceptance testing | 15/15 passed |
| AI assistant verification | Completed |
| Health monitoring and startup logging | Verified |
| Database cleanup | Completed |
| Registration and login scope decision | Pending team decision |
| Pull request and merge | Pending |
| Final report and demo | Pending |

This records actual verification activities rather than claiming
additional formal Scrum meetings.
