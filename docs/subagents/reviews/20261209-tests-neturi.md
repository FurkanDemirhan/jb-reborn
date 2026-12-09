# block-writer — ok

Self-tests for the NetUri area: Uri parsing/query/path/equality (UriTests), Uri.Builder + encode/decode (UriBuilderTests), LinkAddress/RouteInfo/InetAddress/NetworkInterface (NetTypesTests), LinkProperties (LinkPropertiesTests), NetworkRequest.Builder (NetworkRequestTests), NetworkCapabilities constants/Parcelable via the hidden constructor (NetworkCapabilitiesTests).

### questions
- Should LinkProperties.equals take MTU and domains into account (Android 10) or stay 4.2.2-compatible?
- Are @hide classes such as LinkProperties/RouteInfo on the test classpath?
