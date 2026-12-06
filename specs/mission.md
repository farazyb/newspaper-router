# Mission

> Status: **Approved** (2026-12-06). Change only by explicit owner decision.

## Vision

**newspaper-router** learns how experienced drivers really run newspaper delivery routes, turns that into better routes any driver can follow.

End goal, two sides:

1. **Learn from driver.** Record how driver actually drives route: stop order, street/district grouping, where time goes. Derive a reliable route breakdown other drivers can reuse when they take it over.
2. **Hear from driver.** Drivers give feedback on routes and stops, so routes keep improving.

## Where we start (v1)

v1 does neither yet. It automates today's manual step:

> Paper sheets → photos → ChatGPT → Excel → import into Google My Maps.

v1: driver photographs sheets in app, app produces Excel **ready to import into Google My Maps**. No ChatGPT, no back-and-forth fixing its output. Route data and driver feedback come later (see `roadmap.md`).

## The problem

Every delivery day driver gets printed delivery lists (Dutch *looplijsten*). Turning them into something navigable is manual and slow:

1. Photograph each sheet.
2. Send photos to ChatGPT, keep correcting until Excel output right.
3. Import Excel into Google My Maps to plot stops.
4. Remember at each door which paper goes there.

Costs time before every shift; errors creep in at each step. Experienced driver's knowledge of running route efficiently stays in their head and is lost when someone else drives it.

## Who it is for

- **Now:** one delivery driver, one Android phone. No accounts, teams or dispatch.
- **Later:** other drivers who take over or share those routes, using route knowledge collected from first driver.

## What goes in

Photos of one day's delivery sheets, taken with phone camera. One day = several sheets across districts, ~240 stops in samples (`specs/samples/`). Each sheet contains:

| Part | Example | Used for |
|---|---|---|
| Header | `di 1 dec 2026 (1/2)`, `GELDERMALSEN 11 (5419111)` | Delivery date, page, district codes |
| Product summary | `AD NL 22`, `TEL 22`, `VK 10` | Copies per paper, for loading |
| Address list | Street (`Kampsedijk`, town on first street), then rows `9 · NRC` | Stops: house number (+ letter), paper code |
| Row notes | `in huisbus (zijkant huis)`, customer names | Delivery instructions shown at stop |
| Mutaties | `START · Abo · TR · Oosterhof 32, METEREN` | New subscribers, flagged at stop |
| Klachten | `NIET/KRANT · ma 30 nov 2026 · Frederik Hendrikstraat 1` | Complaints, flagged at stop |

## What comes out

**v1:** one Excel per delivery day, importable into Google My Maps. One row per stop: full address, coordinates, paper code(s), delivery notes, new-subscriber flag, complaint flag. All visible in My Maps when driver taps stop.

**Later:**
- Driver's actual route recorded with GPS; drop-offs logged automatically when driver comes close to stop.
- Route knowledge built from those records, shared with other drivers.
- Driver feedback on routes and stops.
- Result: better routes.

## Why an AI agent

Traditional OCR expects clean, flat, aligned documents. Real input: phone photos of paper held in hand, often angled, curled or partly covered. Vision AI model reads these far better, straight into structured data (street, number, letter, paper code, note, flags). Same agent geocodes addresses, so coordinates land in Excel.

## v1 scope

v1, start to finish:

1. **Capture.** Driver photographs all of day's sheets with Android phone camera, in app.
2. **Extract.** AI agent reads every sheet into structured stops: street, house number, letter, town, paper code(s), row note, flags for new subscribers (Mutaties) and complaints (Klachten). Also reads product summary and sheet/district header.
3. **Geocode.** Every stop gets coordinates.
4. **Review doubtful rows.** App shows only rows it is unsure about: unclear text, or address not found / low-confidence match. Driver fixes or confirms. Rest passes straight through.
5. **Export.** One Excel per delivery day, every stop from every sheet, ready for Google My Maps import. Each row: address, coordinates, paper code(s), note, flags, district/sheet column (map can color/group by district).
6. **Keep the day.** Each day's extracted stops saved, so data exists when later versions learn from routes.

Stop order **not** in v1. Export = set of points on map, no sequence number, no route optimization.

## Not in v1 (planned for later)

- Route ordering or optimization.
- GPS tracking of driver's actual route; automatic drop-off logging near each stop.
- Learning route breakdowns from recorded drives; sharing them with other drivers.
- Driver feedback on routes and stops.
- Multiple drivers, accounts, sign-in.
- In-app map or navigation. v1: Google My Maps is the map.

## Out of scope for the whole project

- Anything customer-facing (subscribers never use app).
- Managing subscriptions, billing, payroll, complaint handling. Paper sheets stay source of truth; app only reads them.
- Connecting to distributor's or publishers' own systems.

## Success (v1)

v1 works when all three hold:

- **Fast:** first photo to My Maps-ready file in **under 5 minutes** for full delivery day (~240 stops).
- **Accurate:** at least **98% of stops** right (address, coordinates, paper code) without manual fixing.
- **Used daily:** driver uses it every delivery day instead of ChatGPT.
