# block-writer — ok

LinkProperties tests covering defaults, copy/clear, DNS/domains/MTU, link addresses, routes, equality/identity, comparisons, toString and parcel round-trips.

### questions
- Should LinkProperties.equals compare domains and MTU (Android 10 does)? Two tests currently expect it to.
