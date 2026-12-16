# API Security

**As a platform administrator, I want the shipping API secured with API key authentication so that only authorised clients can access the service.**

## Rules and Examples

### Rule: Must reject any request without a valid API key with 401

A key is valid only if it matches the key configured for the USER or ADMIN role. A blank key counts as no key. Every path outside the public documentation requires a key, including paths that don't exist. The 401 response carries a JSON error body of this shape:

```json
{ "error": "Unauthorized", "message": "A valid API key is required" }
```

| Key sent | Path | Outcome |
|---|---|---|
| none | calculate shipping | 401, JSON error body |
| `not-a-real-key` | calculate shipping | 401, JSON error body |
| blank | calculate shipping | 401, JSON error body |
| none | a path that doesn't exist | 401, JSON error body |

---

### Rule: Must grant access according to the role attached to the presented key

Every key is bound to exactly one role. **ADMIN inherits USER access**: an ADMIN key may call everything a USER may, plus admin-only endpoints. The admin rates response is the full rate table: weight-tier base rates, zone multipliers (domestic ×1.0, European ×1.5, international ×2.5) and the £75.00 free-shipping threshold.

```json
{
  "weightTiers": { "UNDER_1KG": 2.99, "FROM_1KG": 4.99, "FROM_5KG": 8.99 },
  "zoneMultipliers": { "DOMESTIC": 1.0, "EUROPEAN": 1.5, "INTERNATIONAL": 2.5 },
  "freeShippingThreshold": 75.00
}
```

| API Key | Role | Endpoint | Outcome |
|---|---|---|---|
| valid | USER | POST /api/shipping/calculate | 200 allowed |
| valid | ADMIN | POST /api/shipping/calculate | 200 allowed |
| valid | ADMIN | GET /api/admin/rates | 200 allowed |
| valid | USER | GET /api/admin/rates | 403 forbidden, JSON error body |

The USER-on-admin row is the boundary: an authenticated key with insufficient role gets **403 Forbidden**, distinct from the unauthenticated **401** above. The 403 response carries a JSON error body of this shape:

```json
{ "error": "Forbidden", "message": "This API key does not have access to this resource" }
```

---

### Rule: Should keep API documentation public without a key

The Swagger UI page, its assets and the OpenAPI JSON need no key.

- **Example:** The one where the Swagger UI entry page (`/swagger-ui.html`) is requested with no key and is redirected (302) to the UI page, which loads with 200, and the OpenAPI JSON also gets 200.
- **Counter-example:** The one where the calculate endpoint is requested with no key and still gets 401. Only the documentation is exempt.

---

### Rule: Must take the USER and ADMIN keys from configuration

There is exactly one key per role, listed under `api.keys` in `application.properties` and supplied by the `API_USER_KEY` and `API_ADMIN_KEY` environment variables.

- **Example:** The one where the key configured for USER authenticates as USER and the key configured for ADMIN authenticates as ADMIN.
- **Counter-example:** The one where a key that is no longer in configuration gets 401.

---

### Rule: Must accept no key when none is supplied

The application ships with no usable credentials. With `API_USER_KEY` or `API_ADMIN_KEY` unset, that key is blank: the application starts, and nothing authenticates for that role.

- **Example:** The one where neither variable is set, and a blank key or a former default such as `dev-admin-key` gets 401.

---

### Rule: Must refuse to start when both roles share a key

- **Example:** The one where USER and ADMIN are given the same key, so the application does not start: `api.keys entries must not share a key`. The message never includes the key.

---

## Resolved decisions (for implementation)

- **Rates content:** The admin rates endpoint returns the full rate table (weight tiers, zone multipliers, free-shipping threshold).
- **Public paths:** `/swagger-ui.html`, `/swagger-ui/**` and `/v3/api-docs/**`.
- **Keys:** One key per role, supplied by environment variables with blank defaults, bound by `ApiKeyProperties`. `ApiKeyService` decides which role a key has.
- **Unknown paths:** An unauthenticated request gets 401, not 404.
- **Out of scope:** Key rotation, per-client keys, rate limiting and key hashing.
