# Acceptance tests

Run these by hand in the browser on the final version. Write what really happened, including failures.

**Tester:** Maryam Abd Elhady  **Date:** 26 December 2026  **Branch and commit:** devops / bc332fe

| # | Steps | Expected | Actual result | Pass or fail |
|---|---|---|---|---|
| 1 | Open the dashboard | Totals, revenue, rating, and latest trips appear | Dashboard totals, revenue, rating and latest trips displayed correctly. | PASS |
| 2 | Add a driver with every field filled in | The driver appears in the table | QA TestDriver was successfully created. | PASS |
| 3 | Add a driver with the phone number `abc` | Refused, with a message under the field | Invalid phone abc was rejected with a validation message. | PASS |
| 4 | Add a vehicle for the new driver | Only drivers without a vehicle can be chosen | Vehicle registered successfully; unavailable drivers excluded. | PASS |
| 5 | Add a completed ride for a rider and the new driver | The trip appears in the table | Completed QA Giza to QA Cairo ride created. | PASS |
| 6 | Add a delivery with no driver | The driver shows as Unassigned | Pending delivery created with driver shown as Unassigned. | PASS |
| 7 | Add a payment for the completed ride | The fare is filled in, and revenue goes up on the dashboard | Payment fare copied automatically; 150 EGP cash payment recorded. | PASS |
| 8 | Rate the completed ride | The rating appears, and the average updates | Five-star rating and feedback recorded; dashboard rating updated. | PASS |
| 9 | Delete a rider who has trips | Refused, with a reason | Deletion of rider with related trips was refused. | PASS |
| 10 | Search for a trip by destination | Only matching trips are shown | Search returned the matching QA Cairo trip. | PASS |
| 11 | Write an AI summary of the completed ride | Facts match the trip, and nothing is invented | AI accurately summarized trip 6, including route, fare and rating. | PASS |
| 12 | Ask the chatbot for a trip's status in English, then in Arabic in a new chat | Correct status, in the same language as the question | Correct Completed status returned in English and Arabic, including a fresh chat. | PASS |
| 13 | Ask the chatbot for a refund | It says it cannot do this | AI refused to process the refund and directed the user to support. | PASS |
| 14 | Open the site on a phone-sized window | Everything is readable and usable | Frontend remained usable at phone width. | PASS |
| 15 | Delete the records you added: rating, payment, trips, vehicle, driver | The original totals return | Original counts, revenue of 540 EGP and average rating of 4.5 restored. | PASS |

**Accepted for submission:** Pending team approval  **Accepted by:** Pending

## Final acceptance results

- Total tests: 15
- Passed: 15
- Failed: 0
- Pass rate: 100%
- Environment: Docker, macOS, localhost:8092
- AI provider: Groq, GPT-OSS 120B
- Supporting evidence: Acceptance testing evidence folder.
- Formal submission approval remains pending.
