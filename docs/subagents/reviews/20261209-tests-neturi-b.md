# block-writer — ok

Edge-case self-tests for android.net value classes (Uri, NetworkCapabilities, NetworkRequest, LinkProperties, LinkAddress, RouteInfo, Network) plus InetAddress/NetworkInterface basics, in one compilable class.

### questions
- Does Uri.getQueryParameter decode '%20' and return the first value on this ROM? The tests assert the Android 10 behaviour.
