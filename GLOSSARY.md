# Glossary

Domain terms. Use these words in code, issues, tests and specs; avoid the listed synonyms.

## Access

| Term | Meaning | Avoid |
|---|---|---|
| **Owner** | Person running the app. Acts as admin. | — |
| **Admin** | Role that manages drivers and may read every driver's data. One admin, password only. Has no delivery days. | superuser, root |
| **Driver** | Person delivering newspapers. Identified by driver code, not name. Owns delivery days and data. | user (too broad), courier |
| **Driver code** | Unique, system-made, sequential id of a driver, e.g. `D001`. Shown in admin page. | driver id (internal DB key), username |
| **Driver name** | Label for a driver. May repeat. | — |
| **Invite link** | One-time link `https://<app>/join#<code>` that lets one device join as a driver. Expires after 7 days unused. | login link, magic link |
| **New link** | Admin action: kills driver's unused invite link, makes a fresh one. Driver's devices stay active. | reset, re-invite |
| **Device** | One install of the driver app, or one browser, that joined through an invite link. Holds a device session. Reinstalling the app = new device. | phone (a phone can hold more than one device: app + browser) |
| **Device session** | Long-lived session tying a device to its driver. | token, login |
| **Admin session** | Cookie from admin login. | — |
| **Revoke device** | Admin action: that one device loses access at once (`401`) and leaves device list. Driver's other devices keep working. | delete device, ban |
| **Delete driver** | Admin action, after confirm step: every device of driver gets `401` at once, unused invite link dies, driver leaves driver list. Final, no restore. Row kept marked deleted (column `drivers.revoked`), so driver code never reused. Readmit = new driver. | revoke driver, ban |
| **Rename** | Admin action: new driver name. Driver code stays. | — |
| **Current user** | Who is calling the API: driver (with driver code) or admin. Every route gets it from `current_user()`. | principal, account |

## Delivery

| Term | Meaning | Avoid |
|---|---|---|
| **Route list** | One PDF from the supplier for one **district** and one delivery day. | wijklijst, looplijst, sheet |
| **District** | Area one **route list** covers, e.g. `1315 900 Almere Poort`. | wijk, area |
| **Stop** | One **delivery point** on one day's **route list**, with that day's **titles** and notes. | line, row, address |
| **Title** | Newspaper on a **route list**, by its code, e.g. `TEL`, `NRC`, `AD`. | paper code, paper, krant |
| **Delivery point** | Lasting identity of one address (one BAG address). Same address always gives same delivery point. Shared by all drivers. | point (alone), anchor, location |
| **Line mapping** | Remembered link from one printed **route list** line (municipality + street as printed + number + addition) to its **delivery point**. Known line skips PDOK. | cache, alias |
| **Unresolved stop** | **Stop** whose line matched no BAG address exactly; has no **delivery point** yet. | unknown address, failed stop |
| **Check address** | **Driver** picking the **delivery point** of an **unresolved stop** from BAG addresses; saved as the **line mapping** for every driver. | fix, correct, match |
| **Drop spot** | Confirmed place where papers go, e.g. a mailbox. One or more **delivery points** share one. Shared by all drivers. | mailbox location, pin |
| **Mutation** | Line in top section of a **route list**. `AF` = reminder of a new subscriber, so drivers who know the route by heart don't miss it. | change, new stop |
