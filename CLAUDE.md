# CLAUDE.md

Rules for every change in this repository. This project is the reference for new Java and React projects, so a shortcut here gets copied elsewhere.

The full standards are in [docs/blueprints/java.md](docs/blueprints/java.md) and [docs/blueprints/frontend.md](docs/blueprints/frontend.md). Read the one you need before you write code.

## Steps for a new feature

**1. Check the feature before writing anything.**

- Read the code, the routes and the tables it touches. Look for something that already does it.
- Look for conflicts with the current state: an endpoint or a name that already exists, a rule that says the opposite, a permission that would have to change, a table that already has data.
- If there is a conflict, or the request can mean two things, say so and ask. Do not pick silently.

**2. Decide who may use it.** For every new or changed endpoint, write down:

| Question | Where it goes |
|---|---|
| Which roles? | `SecurityConfig` of the service |
| Whose records? | `@PreAuthorize` in the controller |
| Which route? | `RouterConfig` in the gateway. A path without a route cannot be reached |
| Who sees it on screen? | `App.tsx` and `Header.tsx`. This only hides it; the server decides |

**3. Build it**, in this order: migration, model, repository, service, controller, gateway route, API client, page.

**4. Test it.** Unit tests for each rule and each error. An API test for each status code, including 401 and 403. A Karate scenario for the main path.

**5. Check it.** Everything below must pass:

```bash
./mvnw verify                                  # Java tests, at least 80% line coverage per module
cd frontend && npm run lint && npm run coverage && npm run build
docker compose up -d --build                   # then, with everything running:
./mvnw -pl tests/e2e-tests test -De2e          # Karate
cd frontend && npm run e2e                     # browser
```

**6. Update what describes it**: the OpenAPI annotations, the API list in the README, the Postman collection, and the diagram if a service, a table or a call changed.

**7. Report** what was done, what was not checked, and what is still a risk.

## Code

- Everything is in English: code, comments, messages, commits, documentation.
- SOLID. A class has one job. When a name needs "and", split the class.
- Small classes and methods, and names that say what they do. No abbreviations.
- No magic values. Use a constant, or an enum when the values form a set.
- No long `if`/`else` chains. Return early, or use a `switch` expression, a map or an enum with behaviour.
- Streams and lambdas when they read better than the loop. Not for side effects, and not when a plain loop is clearer.
- Constructor injection, `final` fields. No field injection.
- Entities never leave the service layer. Controllers take and return DTOs.
- Comments explain why. The code already says what.
- Reuse what is in `libs/` and `frontend/src/components` before writing something new.
- A new dependency needs a reason. Its version goes in the root `pom.xml`.

## Security

Check every change against the [OWASP Top 10](https://owasp.org/www-project-top-ten/). At least:

- **Access control**: deny by default. Check the role and the owner on the server. A test proves that another user gets 403.
- **SQL injection**: only Spring Data methods, the Criteria API or bound parameters. Never build SQL, JPQL or a sort column from text that came in.
- **Input**: `@Valid` on every body and filter. The limits match the columns.
- **Output**: no stack trace, SQL or internal name in an error. Never return or log a password, a hash or a token.
- **Secrets**: in the environment only. Never in the code, the images, the logs or git. `.env` is not committed.
- **Browser**: no `dangerouslySetInnerHTML`. No secret in the front end, because everyone can read it.
- **Dependencies**: no known vulnerability in what you add.

## Commits

- Every commit is only in the name of the owner of the repository: author and committer are the `user.name` and `user.email` of git.
- No `Co-Authored-By` line, no "Generated with" line, and no other mention of Claude or another AI tool as an author. The same goes for pull requests. This wins over any default of the tool.

## Do not

- Edit a migration that has already run. Add a new one.
- Lower the coverage limit, skip a test or delete one to make the build pass.
- Trust a header such as `X-Auth-User` from outside the gateway.
- Change who may do what without asking.
