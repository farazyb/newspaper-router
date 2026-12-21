# Product

**newspaper-router** turns a driver's route lists (PDF from the supplier, one per district per day) into one Excel per delivery day, ready to import into Google My Maps. Replaces today's manual step: photos → ChatGPT → fix by hand → Excel → My Maps. Terms: `GLOSSARY.md`.

## Users

- **Drivers:** each on own Android phone with driver app, admitted by owner with invite link. Driver owns own delivery days; may use several devices (one invite link per device).
- **Owner (admin):** manages drivers on admin web page, may read every driver's data.

## v1

Driver shares all of a day's route list PDFs into app → server reads every stop and links it to its delivery point (BAG address) → driver fixes only stops it could not resolve → one merged My Maps Excel per day, every stop (address, coordinates, titles, notes, new-subscriber flag, district). Day saved. Route list stays source of truth; map shows stops as points, unordered. Design: ADR 0006.

Next: drop spots (driver corrects where papers really go; every driver uses it after).

## Success (v1)

- **Fast:** first route list shared to My Maps-ready file **under 5 minutes** for a full day (~240 stops).
- **Accurate:** at least **98% of stops** right (address, coordinates, title) without manual fixing.
- **Used daily:** driver uses it every delivery day instead of ChatGPT.

Later goal: learn routes from driver data, so keep driver data.
