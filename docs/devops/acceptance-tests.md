# Acceptance tests

Run these by hand in the browser on the final version. Write what really happened, including failures.

**Tester:** ____________  **Date:** ____________  **Branch and commit:** ____________

| # | Steps | Expected | Actual result | Pass or fail |
|---|---|---|---|---|
| 1 | Open the dashboard | Totals, revenue, rating, and latest trips appear | | |
| 2 | Add a driver with every field filled in | The driver appears in the table | | |
| 3 | Add a driver with the phone number `abc` | Refused, with a message under the field | | |
| 4 | Add a vehicle for the new driver | Only drivers without a vehicle can be chosen | | |
| 5 | Add a completed ride for a rider and the new driver | The trip appears in the table | | |
| 6 | Add a delivery with no driver | The driver shows as Unassigned | | |
| 7 | Add a payment for the completed ride | The fare is filled in, and revenue goes up on the dashboard | | |
| 8 | Rate the completed ride | The rating appears, and the average updates | | |
| 9 | Delete a rider who has trips | Refused, with a reason | | |
| 10 | Search for a trip by destination | Only matching trips are shown | | |
| 11 | Write an AI summary of the completed ride | Facts match the trip, and nothing is invented | | |
| 12 | Ask the chatbot for a trip's status in English, then in Arabic in a new chat | Correct status, in the same language as the question | | |
| 13 | Ask the chatbot for a refund | It says it cannot do this | | |
| 14 | Open the site on a phone-sized window | Everything is readable and usable | | |
| 15 | Delete the records you added: rating, payment, trips, vehicle, driver | The original totals return | | |

**Accepted for submission:** yes / no  **Accepted by:** ____________
