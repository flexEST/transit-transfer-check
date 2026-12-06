# Transit Transfer Check

Check planned transfers across scheduled transit legs before publishing an itinerary, maintaining a timetable spreadsheet, or sharing a group travel plan. The checker reports arrival-to-departure time, walking time, required boarding buffer, and minutes remaining. A missing walking link is reported explicitly, rather than treated as a zero-minute transfer.

## Run the example

Requires Java 21 or later; no build tool, external packages, or network calls.

```sh
java TransferCheck.java examples/legs.tsv examples/walks.tsv 3
```

The overnight transfer has 3 minutes of slack, the rush transfer is 1 minute short, and the final trip lacks a directed walking link. The sample intentionally exits 1. Use `sh tests/cli.sh` to verify the output.

## Inputs and output

- **Legs TSV:** `trip, leg, route, from, to, depart, arrive` (tab-delimited, exact header). Trips are evaluated by name. Leg numbers are contiguous from 1; file order does not matter. Identifiers contain letters, digits, underscores, periods, or hyphens. A one-leg trip has no transfers.
- **Walks TSV:** `from, to, minutes`. Walking links are directed, with no implied opposite direction or chaining. The same stop has an implicit zero-minute walk. Supply only the header if no links are needed.
- **Minimum buffer:** Integer minutes in addition to walking time, 0 through 1440.
- **Times:** An explicit day offset and 24-hour local time, such as `D0@23:57` and `D1@00:11`. The day is relative to a common starting date. Enter every time on one already-normalized, uniform timeline; no time-zone or daylight-saving conversion is performed.

Output is TSV. `OK` includes exactly zero slack; `MISSED` means negative slack; `NO_WALK` means separate stops lack a direct link (walking/slack columns are blank). Exit codes: 0 all transfers pass, 1 at least one transfer is missed or has no walk, 2 malformed input or I/O failure.

The inputs are synthetic. This compares a fixed itinerary, not real-time disruptions, transit routing, platform accessibility, or minimum-transfer rules from a transit agency.
