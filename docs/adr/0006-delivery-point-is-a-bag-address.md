# 0006: Delivery point is a BAG address, route list parsed on server

## Context

v1 input is the supplier's route list PDF (not photos). Same address must always give the same delivery point. Terraced houses are 5-6 m apart: no matching radius is safe (too small → duplicates, too large → neighbours merged). BAG gives every address, each apartment included, its own id; apartments often have their own coordinate too.

## Decision

- **Delivery point = one BAG address**, matched on BAG address id only. No coordinate or radius matching. Apartments in one block = separate delivery points; grouping comes from a shared drop spot.
- **Server parses** the PDF in memory, never stores it. One Python parser for Android and later iOS web.
- **Line mapping:** each resolved line (municipality + street as printed + number + addition) remembered → its delivery point. Known lines skip PDOK: fast, and safe from PDOK ranking or coordinate changes. Driver's fix for an unresolved line saved the same way, so asked once ever.
- **Driver's pick** (issue #84): one driver's pick counts for every driver, also for stops already saved without an address. It never replaces an address; of two different picks the first saved stays. No undo in the app, so picking takes a tap and then "Save address".
- Delivery points store the address; shared by all drivers.

## Considered Options

- **Anchor coordinate + radius or exact-coordinate match:** rejected, radius unsafe (above); apartments do not reliably share one BAG coordinate.
- **Parse on phone, no addresses on server** (for GDPR minimisation): rejected. Two parsers (Kotlin, TypeScript) could disagree; BAG id + coordinate identify the address anyway, so little privacy gained. Owner parked GDPR minimisation for now; driver data kept to learn routes later.
