# Blueprint: React front end

The rules for a new front end. [frontend/](../../frontend) is the example: each rule names the file to copy. For the services behind it, see the [Java blueprint](java.md).

## 1. Stack

| Part | Choice | Why |
|---|---|---|
| Language | TypeScript, strict | Mistakes show while typing |
| Library | React 19 | |
| Build | Vite | Fast, and nearly no configuration |
| Pages | React Router | |
| HTTP | `fetch`, in one file | No library needed |
| State | React state and one context for the session | Add a library only when this stops working |
| Forms | HTML forms and their validation | The browser does most of the work |
| Styles | One plain CSS file with variables | No UI library to learn or update |
| Unit tests | Vitest, Testing Library | |
| Browser tests | Playwright | |
| Lint | oxlint | |
| Server | nginx in Docker | Serves the files and sends `/api` to the gateway |

Take the latest stable versions when the project starts. Add a dependency only when writing it yourself would be more than about 50 lines.

## 2. Folders

```
frontend/
  e2e/               browser tests
  src/
    api/             one file per service, plus client.ts and types.ts
    components/      reusable parts. They know nothing about a page
    hooks/           reusable behaviour: load, submit, filter
    pages/           one file per page. Joins the parts together
    session/         who is logged in, and protected routes
    test/            test helpers
    App.tsx          the routes, and who may open them
    constants.ts     fixed values
    format.ts        dates and names
    styles.css
```

Imports go one way: `pages` use `components` and `hooks`, and those use `api`. A component never imports a page.

## 3. Components

- One component per file, with one job. More than about 100 lines is a sign to split it.
- **Pages load data. Components show it.** A component gets what it needs as props, so it can be tested without a server.
- When the same markup appears a second time, make a component.
- Small, typed props. When a component collects many switches, pass `children` or make two components.
- Shared behaviour goes in a hook:

| Need | Copy |
|---|---|
| Load, with loading and error | [useLoad](../../frontend/src/hooks/useLoad.ts), [Loaded](../../frontend/src/components/Loaded.tsx) |
| Submit once, and show the error | [useAction](../../frontend/src/hooks/useAction.ts), [Form](../../frontend/src/components/Form.tsx) |
| List with filters and pages | [useFilters](../../frontend/src/hooks/useFilters.ts), [PagedList](../../frontend/src/components/PagedList.tsx) |
| Choose from what the server offers | [ChoiceField](../../frontend/src/components/ChoiceField.tsx) |
| Find one among many, while typing | [DoctorSelect](../../frontend/src/components/DoctorSelect.tsx) |
| Follow work that ends later | [LoginStatus](../../frontend/src/components/LoginStatus.tsx) |
| Labelled input | [Field](../../frontend/src/components/Field.tsx) |

- Filters and the page number live in the address, so that Back, reload and a shared link work.
- `useEffect` only to talk to something outside React. Calculate everything else while rendering.
- Every screen handles four cases: loading, error, empty, and data.

## 4. Talking to the API

- All requests go through [client.ts](../../frontend/src/api/client.ts). It adds the token and turns an error into text that people can read. On 401 it renews the session once and tries again; when that fails, the session ends.
- One typed function per endpoint. No `fetch` in a component.
- The browser only calls `/api` on its own address. nginx, or Vite while developing, sends it to the gateway. This avoids CORS, and the address of the gateway is not in the code.
- Show the message of the server next to the form. Keep what the user typed.
- Values come from the API, and people choose from a list. They never type an id. Example: [ChoiceField](../../frontend/src/components/ChoiceField.tsx).
- Ignore the answer to an old request when a newer one was sent.

## 5. Security

- The server decides. Hiding a button is for comfort, not protection.
- Routes and menu items follow the role: [App.tsx](../../frontend/src/App.tsx), [Private.tsx](../../frontend/src/session/Private.tsx).
- Never `dangerouslySetInnerHTML`. React escapes everything else.
- No secret in the code or in a `VITE_` variable. Everyone can read both.
- Keep the tokens in `sessionStorage`, and revoke the refresh token on log out. A script injected in the page could read it there. When that risk is too high, use an `HttpOnly` cookie set by the server, with CSRF protection.
- Ask before deleting. Block a second click while a request runs.
- `npm audit` has no high finding.

## 6. Easy to use for everyone

- Real elements: `button`, `a`, `label`, `table`, `nav`. Not a `div` with a click.
- Every input has a label. Errors have `role="alert"`.
- Everything works with the keyboard, and the focus is visible.
- Colour is never the only sign. A status also has a word.
- Text contrast of at least 4.5 to 1. Usable at 375 px wide.

## 7. Style

- Colours, spacing and corners are CSS variables at the top of the file.
- The same look in every project: Figtree, white cards, one accent colour, few borders.
- Sentence case. A button says what it does: "Book appointment", not "Submit".
- An error says what happened and what to do next.

## 8. Tests

| Kind | What it proves |
|---|---|
| Unit: components and hooks | What the user sees and can do |
| Unit: pages | The page with a fake API: loading, error, empty, data, each role |
| Browser | The main path of each role, against the running system |

- **At least 80% coverage** of lines, branches, functions and statements. `npm run coverage` fails below that.
- Find elements the way a person does: `getByRole`, `getByLabelText`. Not by class name.
- Replace only `fetch`. Do not replace your own components or hooks.
- Test what happens, not how. A refactoring should not break a test.
- Browser tests create their own data, and can run twice in a row.

## 9. Commands every project has

| Command | What it does |
|---|---|
| `npm run dev` | Start it, and reload on save |
| `npm run build` | Check the types and build |
| `npm test` | Unit tests |
| `npm run coverage` | Unit tests with the 80% limit |
| `npm run e2e` | Browser tests against the running system |
| `npm run lint` | Lint |

## 10. Before calling it finished

- [ ] Lint, types, unit tests with coverage, and browser tests pass
- [ ] Each role was tried in a real browser, also on a phone width
- [ ] Every page shows loading, error and empty states
- [ ] Everything works with the keyboard only
- [ ] No error in the browser console
- [ ] The README has commands and new screenshots

## Where this repository differs

Nothing is known today. When a rule is broken on purpose, write it here with the reason.
