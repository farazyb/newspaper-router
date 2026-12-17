# Product

**newspaper-router** turns a driver's photos of printed delivery lists (*looplijsten*) into one Excel per delivery day, ready to import into Google My Maps. Replaces today's manual step: photos → ChatGPT → fix by hand → Excel → My Maps.

## Users

- **Drivers:** each on own Android phone with driver app, admitted by owner with invite link. Driver owns own delivery days; may use several devices (one invite link per device).
- **Owner (admin):** manages drivers on admin web page, may read every driver's data.

## v1

Driver photographs all of a day's sheets in app → app reads every stop and finds its coordinates → driver fixes or confirms only doubtful rows → one My Maps Excel per day, every stop (address, coordinates, paper codes, note, new-subscriber and complaint flags, district). Day saved. Paper sheets stay source of truth; map shows stops as points, unordered.

## Success (v1)

- **Fast:** first photo to My Maps-ready file **under 5 minutes** for a full day (~240 stops).
- **Accurate:** at least **98% of stops** right (address, coordinates, paper code) without manual fixing.
- **Used daily:** driver uses it every delivery day instead of ChatGPT.

Later goal: learn routes from driver data, so keep driver data.
