# QA Training App – Defect Report (API release)

| Item | Details |
|---|---|
| Application | `qa-training-app.jar` (APIs + Swagger UI only; the Admin/Client UI is not in this release) |
| Reference documents | QA_Training_App_SRS_v2.1, Swagger / OpenAPI (`/v3/api-docs/0-all`) |
| Environment | Java 21, MySQL 8.0, `http://localhost:8080`, default `application.yml` (only DB settings changed) |
| Test date | 2026-11-21 |
| Method | Black-box API testing: about 300 requests covering every endpoint in Swagger and every rule in SRS sections 3 to 7 |

## 1. Summary

The API release behaves according to the SRS in almost every area tested. The tests found **3 defects (all Low severity)** and **3 observations** (SRS gaps or debatable behaviour the team should decide on). The tests did **not** find 15 defects in this API release.

Planted defects are most likely in the **Admin App / Client App UI**, which has not shipped yet (Task 1 instructions, section 4.2). The UI test cases in `TestCaseDocument_GroupXX_v0.1.xlsx` are written to catch them when the UI arrives. Some time-dependent rules could not be verified yet (see section 5).

| ID | Title | Module | Severity | Priority |
|---|---|---|---|---|
| DEF-01 | Whole-number fields beyond integer range return "Malformed request body" instead of a field error | Plants, Sales, Purchases | Low | Medium |
| DEF-02 | Numeric JSON values are accepted for text fields (category name, plant name) | Categories, Plants | Low | Low |
| DEF-03 | Valid-looking e-mail of 100 characters or fewer is rejected when the part before "@" is over 64 characters | Registration | Low | Low |
| OBS-01 | Only one error is returned when several fields have the wrong type | General API rules | – | – |
| OBS-02 | `sortDir` accepts upper-case values (`DESC`) | Lists | – | – |
| OBS-03 | Error messages for invalid filter values are not defined in the SRS | Lists | – | – |

---

## 2. Defect details

### DEF-01 – Whole-number fields beyond integer range return "Malformed request body" instead of a field error

| Field | Value |
|---|---|
| Module / Endpoints | `POST /api/admin/plants`, `PUT /api/admin/plants/{id}`, `POST /api/admin/sales`, `POST /api/client/purchases` |
| SRS reference | 4.3 ("All validation rules … must also be enforced by the API"), 4.5 (`errors`: one message per invalid field), 4.7 (wrong type → only that field's error is returned) |
| Severity / Priority | Low / Medium |
| Precondition | Admin token (plants, sales) or Client token (purchases); a sub-category and an in-stock plant exist |

**Steps to reproduce**
```http
POST /api/admin/plants
Authorization: Bearer <admin token>
Content-Type: application/json

{"name":"Huge Qty","categoryId":4,"price":5,"quantity":99999999999}
```
The same happens with `{"plantId":4,"quantity":99999999999}` on `POST /api/admin/sales` and `POST /api/client/purchases`.

**Expected result**
`400` with `message="Validation failed"` and a field error on `quantity`, for example `errors.quantity="Quantity must be a whole number"` (plants) or `"Only {X} items available in stock"` (sales and purchases). The field must be named so the UI can show the message below the Quantity field (SRS 8).

**Actual result**
`400 {"success":false,"message":"Malformed request body"}`. There is no `errors` object, so the client cannot tell which field is wrong.

**Explanation**
The value is a valid whole number in JSON, but it does not fit the server's 32-bit integer type. The request is rejected while the body is being parsed, before validation runs, so the general "malformed body" handler answers instead of the field validator. Values such as 2.5 or "abc" are handled correctly, so the problem only appears for very large numbers.

---

### DEF-02 – Numeric JSON values are accepted for text fields

| Field | Value |
|---|---|
| Module / Endpoints | `POST/PUT /api/admin/categories`, `POST/PUT /api/admin/plants` (the same applies to other string fields) |
| SRS reference | 4.7 ("If a field has the wrong type … only that field's error is returned"), 4.3 |
| Severity / Priority | Low / Low |
| Precondition | Admin token; sub-category id 4 exists |

**Steps to reproduce**
```http
POST /api/admin/categories
{"name":12345,"parentId":null}

POST /api/admin/plants
{"name":123,"categoryId":4,"price":5,"quantity":1}
```

**Expected result**
`400` with a field error on `name`, because a number was sent where text is expected.

**Actual result**
`201 Created`. The category is saved as `"12345"` and the plant as `"123"`.

**Explanation**
The server silently converts the number to text. The SRS allows the opposite conversion ("Numbers sent as text are accepted", 4.7) but does not allow numbers for text fields, and it treats a wrong type as a validation error. A client sending the wrong data type therefore gets no feedback. If the team agrees that this conversion is acceptable, downgrade this to an observation.

---

### DEF-03 – Valid-looking e-mail of 100 characters or fewer is rejected

| Field | Value |
|---|---|
| Module / Endpoint | Registration – `POST /api/client/public/auth/register` |
| SRS reference | 7.2: Email maximum 100 characters; valid format `name@domain.tld` (top-level domain of at least 2 letters) |
| Severity / Priority | Low / Low |
| Precondition | None (public endpoint) |

**Steps to reproduce**
```http
POST /api/client/public/auth/register
{"fullName":"Bob Test",
 "email":"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa@bbbbbbbbbbbbbbbbbbbbbbbbbbbbbb.com",
 "username":"len_100c","password":"Passw0rd","confirmPassword":"Passw0rd"}
```
The e-mail is exactly 100 characters: 65 before the "@" and `bbbb…bbb.com` after it.

**Expected result (per SRS)**
`201 Created`. The address follows `name@domain.tld`, the top-level domain has 3 letters, and the total length is 100 characters or fewer.

**Actual result**
`400`, `errors.email="Please enter a valid email address"`. The same address with 64 characters before the "@" is accepted.

**Explanation**
The server applies an extra rule that the SRS doesn't mention: at most 64 characters before the "@". That limit comes from the e-mail standard (RFC 5321), so the behaviour is technically reasonable. Still, the requirement and the implementation disagree, and the user gets the generic format message instead of a message about length. Fix either the SRS (document the 64-character limit) or the code.

---

## 3. Observations (not counted as defects; need a team or SRS-owner decision)

| ID | Observation | Example | Note |
|---|---|---|---|
| OBS-01 | When several fields have the wrong type, only one wrong-type error is returned, and not in the order of the validation tables. | `POST /api/admin/plants {"name":"Ab","categoryId":"x","price":"y","quantity":"z"}` → only `errors.categoryId` | SRS 4.7 allows "only that field's error". It is unclear whether *all* wrong-type fields should be reported at once. |
| OBS-02 | `sortDir=DESC` (upper case) is accepted. | `GET /api/admin/plants?sortDir=DESC` → 200 | SRS 4.8 lists `asc` or `desc`. Being lenient is harmless, but it isn't specified. |
| OBS-03 | Invalid enum or date filter values return `"Invalid value for parameter '<name>'"`. | `GET /api/admin/users?status=BLOCKED`, `GET /api/admin/sales?soldFrom=2026-02-30` | The status (400) is correct; the SRS does not define the message text. |

---

## 4. Areas tested with no defect found

| Area (SRS) | What was verified |
|---|---|
| Authentication (3.4, 4.2, 5) | Admin and Client login; username trimmed and not case-sensitive; password case-sensitive and not trimmed; required fields; 401/403 messages; cross-app rejection messages; logout invalidates the token; 405 and 415; forged tokens (`alg:none`, changed role) rejected; invalid token on public APIs treated as Guest |
| Dashboard (6.2) | Every count matches the list pages, including low stock (quantity 0 counted), revenue, sales of both types, and Clients only |
| Categories (6.3) | Name length 3–10 with trimming; uniqueness within the same parent (case-insensitive); same name under different parents; all parent rules and messages; delete messages (singular and plural); sort by parent (main categories first in ascending, last in descending); search, filter, paging, sortBy/sortDir/page/size errors; excludeId |
| Plants (6.4) | Name 3–25 characters, trimmed, unique; price above 0 and up to 10000.00, at most 2 decimals, trailing zeros, numbers as text; quantity whole and not negative; category rules; main-category filter includes sub-categories; sorting with ties ordered by ID; low-stock flag; delete with or without sales |
| Sales (6.5) | Customer "Admin" or the username; unit price kept after a price change; stock reduced and restored on delete; quantity rules and messages; out-of-stock 409; in-stock list sorted with labels; search ("admin"), customer-type filter, date range (From after To rejected); default sort; parallel sales cannot make stock negative |
| Users (6.6) | Clients only; search, filter, sort; activate/deactivate messages and 409s; Admin returns "User not found"; deactivation invalidates tokens; inactive login messages (403 for correct credentials, 401 for a wrong password); old token stays invalid after reactivation |
| Registration (7.2, 4.3) | Every field rule and boundary (2/50, 4/20, 8/20, e-mail 100), composition and match rules, trimming, case-insensitive uniqueness, usernames and e-mails of inactive and Admin accounts stay reserved, an extra `role` field is ignored |
| Client catalog, details, buy, purchases (7.3–7.6) | 12 per page; stock status OUT/LOW/IN with exact quantity only for 1–4; "Parent > Sub" path; categories with sub-categories sorted by name; buy-info shows the exact stock; purchase reduces stock and appears in Admin Sales; quantity above stock rejected with no deduction; 20 parallel purchases against stock 5 result in exactly 5 successes; My Purchases shows only the Client's own records |

## 5. Not verified in this release

| Item | Reason |
|---|---|
| All UI behaviour (redirects, red field messages, badges and colours, confirmation prompts, "Continue as Guest", password masking, live Total Price) | The UI is not included in this release; it is covered by the UI test cases |
| Token expiry after 8 hours (4.4) | Needs an 8-hour wait. `expiresAt` in the login response is correctly login time + 8 h |
| Sold-date filter across UTC day boundaries (4.9, 6.5.1) | All test sales were created on the same UTC day |

## 6. Notes

- The test data created during this run (categories such as `Indoor`, `Ferns`; plants; users `john_01`, `amal_01`, etc.) is still in the database. To start clean before executing the test case document, reset the database (Deployment Guide, section 5).
- Each defect is linked to a failed test case in every feature it affects in `TestCaseDocument_GroupXX_v0.1.xlsx`:
  - DEF-01 ↔ TC_PLT_API_016 (Plant_Management), TC_SAL_API_016 (Sales_Management), TC_CLI_API_016 (Client_App)
  - DEF-02 ↔ TC_PLT_API_017 (Plant_Management), TC_CAT_API_016 (Dashboard_Category)
  - DEF-03 ↔ TC_USR_API_016 (User_Registration)
  
  All three are listed in the Defect_Log sheet, and the Summary sheet shows a Defects count per feature.
