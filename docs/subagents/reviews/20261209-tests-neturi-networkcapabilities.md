# block-writer — ok

NetworkCapabilities: documented constant values, distinctness, Parcelable/CREATOR contract (newArray, write/read symmetry, describeContents, toString) and hasTransport/hasCapability observed through parcel-created instances.

### questions
- Should hasCapability return true for INTERNET/TRUSTED/NOT_VPN/VALIDATED on every network, or only when the network really has them (Android 10 keeps a capability bitmask)?
