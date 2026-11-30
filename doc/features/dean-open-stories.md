# Campsite reviews and administration

The changes cover the November 24 assignment scope. Admin actions verify the refreshed Firebase `admin` claim. The production backend also needs to enforce those permissions.

| Story | App behavior | Acceptance boundary |
| --- | --- | --- |
| [#142](https://github.com/CMPUT301F26-symbol/symbol-cyber/issues/142) · US 01.13.02 | Entrants can submit one text review per completed stay. Campsite details and Admin → Campsites → Reviews read the same saved submissions. Removing a review clears its content and preserves a marker for the stay. | Verify the identity binding, review-write rule, and admin moderation rule on a test Firebase project. |
| [#82](https://github.com/CMPUT301F26-symbol/symbol-cyber/issues/82) · US 03.02.01 | Confirmed removal replaces the selected profile with an inactive record containing the document identifier and removal time. It is excluded from the profiles list. The former device cannot recreate that profile through normal sign-in. | The inactive marker must be protected from client updates. Removal does not revoke the underlying Firebase Auth session or erase historical records. |
| [#83](https://github.com/CMPUT301F26-symbol/symbol-cyber/issues/83) · US 03.03.01 | Admin → Images confirms removal of a campsite image link. A transaction refuses to clear a different image uploaded after selection. | The app stores image URLs. Removing a reference does not delete media on the external host or retroactively clear other references to that URL. |
| [#87](https://github.com/CMPUT301F26-symbol/symbol-cyber/issues/87) · US 03.07.01 | Admin → Profiles can revoke campsite-owner access. The live profile subscription removes Owner mode on the affected device after Firestore confirms the change. Other roles and historical records are retained. | The server must reject owner-only writes from profiles without the role. Test with an owner session that was already open. |
| [#88](https://github.com/CMPUT301F26-symbol/symbol-cyber/issues/88) · US 03.08.01 | Admin → Logs → Notifications reads persisted notification records, with sender, recipient, content, time and lottery context. Includes empty, denied and retry states. | Server-side list access must be restricted to administrators. The log reflects recorded deliveries and does not fabricate records for opt-outs. |
| [#90](https://github.com/CMPUT301F26-symbol/symbol-cyber/issues/90) · US 03.12.01 | Admin → Logs → Reservation messages reads owner-to-entrant records with owner, entrant and reservation identifiers. | Verify that the deployed Firestore rules permit the global query for administrators and keep participant reads scoped to their own reservations. |

## Reservation message log

The admin log reads the `messages/{messageId}` documents written by [#80](https://github.com/CMPUT301F26-symbol/symbol-cyber/issues/80), filtered by `fromOwner == true`. The message sender and the admin log use the same stored records.

| Field | Meaning |
| --- | --- |
| `reservationId` | ID from `reservations/{reservationId}` |
| `senderId`, `recipientId` | Owner and entrant device IDs for owner-sent records |
| `campsiteName` | Display snapshot from the reservation |
| `fromOwner` | Boolean identifying owner-to-entrant messages |
| `text` | Message body |
| `sentAt` | Time sent, in epoch milliseconds |

To verify with a test project, send a message from an owner to an entrant and send a reply. In Admin → Logs → Reservation messages, confirm the owner message appears with both participant IDs and the reservation ID. In a project with zero owner messages, confirm the empty state.

## Backend integration

No production rules are changed by this branch. The repository has no copy of the deployed Firestore rules. The existing Android device ID is a record key, so taking it from a user-supplied write is insufficient to prove identity. Use a trusted Firebase Auth mapping to associate the request with the correct device profile. The scoped example in [firestore-story-rules.example](../firestore-story-rules.example) uses server-provisioned `deviceId` and `admin` claims to illustrate the checks. The team can use an equivalent trusted binding.

Apply the authorization conditions to the project's existing rules after reviewing their overlapping grants. Owner-only write paths include campsite registration, editing, lottery publication and reservation rejection. Keep authorized draw and entrant operations separate. If a catch-all grant still permits the same write, a narrower rule does not restrict it. Do not allow ordinary clients to set profile roles or change the removal markers. Reservation writes also need to validate the lottery, entrant and booking period so a fabricated stay cannot grant review eligibility.

Before deploying, use a test project with a verified admin, an owner and two entrants. Confirm that regular users cannot read global logs or moderate records. Confirm that a revoked owner is rejected on owner-only writes, an inactive profile cannot be recreated, and review writes reject another entrant's reservation, a mismatched campsite, a future or rejected stay, and a second review for the same reservation. Verify that ordinary notification reads still show only the intended recipient's records.

AI assistance: Codex (OpenAI) assisted with the November 24 implementation, validation and documentation.
