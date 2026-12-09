# block-writer — ok

~80 RouteInfo tests: construction, host routes, hasGateway, default/host flags, toString, Parcel round-trips, equals/hashCode and selectBestRoute; isHostRoute assertions use the Android 10 prefix-based semantics.

### questions
- Is android.net.LinkAddress(InetAddress,int) public in this tree? If yes, many more prefix cases (/8, /24, /64) can be tested.
