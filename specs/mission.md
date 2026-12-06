# Mission

> Status: **Approved** (2026-12-06). Change only by explicit owner decision.

## Vision

**newspaper-router** learns how experienced drivers run newspaper delivery routes and turns that into better routes any driver can follow.

1. **Learn from driver.** Record how driver drives: stop order, street/district grouping, where time goes. Derive a route breakdown others reuse when they take the route over.
2. **Hear from driver.** Feedback on routes and stops keeps routes improving.

## v1: automate today's manual step

Today: paper sheets → photos → ChatGPT → Excel → Google My Maps.

v1: driver photographs sheets in app; app produces Excel **ready to import into Google My Maps**. No ChatGPT, no fixing its output. Route data and feedback come later (`roadmap.md`).

## Problem

Every delivery day driver gets printed delivery lists (*looplijsten*):

1. Photograph each sheet.
2. Send to ChatGPT, correct until Excel right.
3. Import Excel into Google My Maps.
4. Remember at each door which paper goes there.

Slow before every shift; errors at each step. Experienced driver's route knowledge stays in their head, lost when someone else drives.

## Users

- **Now:** one driver, one Android phone. No accounts, teams or dispatch.
- **Later:** drivers taking over or sharing those routes.

## Input

Photos of one day's sheets. One day = several sheets across districts, ~240 stops in samples (`specs/samples/`). Each sheet:

| Part | Example | Used for |
|---|---|---|
| Header | `di 1 dec 2026 (1/2)`, `GELDERMALSEN 11 (5419111)` | Delivery date, page, district codes |
| Product summary | `AD NL 22`, `TEL 22`, `VK 10` | Copies per paper, for loading |
| Address list | Street (`Kampsedijk`, town on first street), then rows `9 · NRC` | Stops: house number (+ letter), paper code |
| Row notes | `in huisbus (zijkant huis)`, customer names | Delivery instructions at stop |
| Mutaties | `START · Abo · TR · Oosterhof 32, METEREN` | New subscribers, flagged at stop |
| Klachten | `NIET/KRANT · ma 30 nov 2026 · Frederik Hendrikstraat 1` | Complaints, flagged at stop |

## Why an AI agent

OCR expects clean, flat, aligned documents. Real input: phone photos of paper held in hand, angled, curled or partly covered. Vision model reads these far better, straight into structured data. Same agent geocodes, so coordinates land in Excel.

## v1 scope

1. **Capture.** Driver photographs all of day's sheets in app.
2. **Extract.** Agent reads every sheet into stops: street, house number, letter, town, paper code(s), row note, new-subscriber flag (Mutaties), complaint flag (Klachten). Also product summary and sheet/district header.
3. **Geocode.** Every stop gets coordinates.
4. **Review doubtful rows.** App shows only unsure rows: unclear text, address not found, low-confidence match. Driver fixes or confirms. Rest passes through.
5. **Export.** One Excel per delivery day, every stop, ready for My Maps import. Row: address, coordinates, paper code(s), note, flags, district/sheet (map can colour/group by district). All visible when driver taps stop.
6. **Keep the day.** Stops saved, so later versions can learn from routes.

Stop order **not** in v1: points on a map, no sequence, no route optimization.

## Not in v1 (later)

- Route ordering or optimization.
- GPS tracking of actual route; automatic drop-off logging near each stop.
- Learning route breakdowns from recorded drives; sharing with other drivers.
- Driver feedback on routes and stops.
- Multiple drivers, accounts, sign-in.
- In-app map or navigation. v1 map = Google My Maps.

## Out of scope (whole project)

- Anything customer-facing; subscribers never use app.
- Subscriptions, billing, payroll, complaint handling. Paper sheets stay source of truth; app only reads them.
- Connecting to distributor's or publishers' systems.

## Success (v1)

All three hold:

- **Fast:** first photo to My Maps-ready file **under 5 minutes** for a full day (~240 stops).
- **Accurate:** at least **98% of stops** right (address, coordinates, paper code) without manual fixing.
- **Used daily:** driver uses it every delivery day instead of ChatGPT.
