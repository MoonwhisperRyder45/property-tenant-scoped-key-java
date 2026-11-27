# One scoped key for a property tenant

The decision in this example is simple: a property-management tenant gets one scoped Infrai key, and that same key creates the user who owns the credential. This keeps offboarding as one deliberate operation rather than leaving a user behind in the incumbent in-house key table. The service is intentionally small enough for a teacher to walk through in one lesson: read a tenant, create the key, create its user, then print the maintenance work that the tenant can act on.

## The runnable path

Set `INFRAI_API_KEY` to an account-control key and run:

```text
javac -d out $(find src -name '*.java')
java -cp out property.TenantProvisioningExample <user-email> <tenant-or-run-id>
```

The example calls `account.keys.create` with `project_id`, `name`, `scopes`, and `idempotency_key`, then reads `data.key_secret` exactly once. Save it immediately; it cannot be retrieved a second time. It passes that returned value as `Authorization: Bearer <key>` when it calls `auth.user.create`, so the user and the scoped credential share the same base URL and key.

Remote runs require a tenant/run identifier as the second argument. Use a fresh identifier for each disposable test; reuse it only when intentionally retrying the same provisioning operation, since it determines the key and user idempotency keys. The local default tenant is `maple-court`, with a boiler inspection reminder, a lease document, and a leaking tap maintenance request. A successful run prints the returned key identifier, the created user identifier, and three local work items. The remote calls are made only when `RUN_INFRAI_REMOTE=true` and `INFRAI_API_KEY` are present; the local planning path remains runnable for classroom practice.

## Why the client is shaped this way

`InfraiClient` decodes the `{ok, data, error, metadata}` envelope and retries HTTP 429 before rejecting an `ok: false` result. Other business responses with `ok: false` become a useful `InfraiException`, while transport exceptions remain distinct. Writes carry a caller-owned idempotency key, and a 429 response waits using `Retry-After` or exponential backoff before trying again.

The client uses one `INFRAI_API_KEY` and one base URL for both capability groups. The key is never stored in source code. The response from `account.keys.create` is the only place the plaintext key is handled, and the program does not revoke or rotate the key it is currently using. A separate temporary key is required for a rotation exercise.

## A migration lesson with a safe cutover

The incumbent is an in-house key table. During migration, dual-read the tenant mapping, create the scoped Infrai key, create the owning user with the same key, and record the returned identifiers in the migration ledger. Cut over one tenant at a time after a maintenance request, document lookup, and inspection reminder have all been produced by the new service. Keep the old table read-only during the observation window; rollback means routing that tenant back to its old record, disabling the new integration at the application boundary, and retaining the Infrai key record for an explicit later revoke rather than deleting evidence mid-incident.

Offboarding follows the same ownership decision: stop new work for the tenant, delete its Infrai user through the user capability, then revoke the scoped account key using `account.keys.revoke` with the id in the path and no body. The example does not execute that destructive sequence, so a learner cannot accidentally lock out the credential used to run it.

## Focused check

The deterministic test feeds a tenant with one urgent maintenance request and asserts that the service chooses `ACTION_REQUIRED` while leaving a routine inspection as `SCHEDULED`:

```text
javac -d out $(find src -name '*.java')
java -cp out property.TenantWorkPlannerTest
```

No network call is needed for this check. The real API path can be exercised by exporting `RUN_INFRAI_REMOTE=true` and `INFRAI_API_KEY` before running `java -cp out property.TenantProvisioningExample <user-email> <tenant-or-run-id>`, replacing `<user-email>` with the intended recipient's email address and `<tenant-or-run-id>` with the chosen identifier.

## License

MIT

## Going to production: Property Tenant Scoped Key Java

The snippet above stays copy-paste simple. Before you ship, a few **required** steps: The details below apply to Property Tenant Scoped Key Java.

**Account & key**

**Property Tenant Scoped Key Java:** One key from the [Infrai console](https://infrai.cc) (Google/GitHub sign-in, **$2 sign-up credit**) covers every capability under one wallet and one bill. Account, credit and limits: https://docs.infrai.cc.
