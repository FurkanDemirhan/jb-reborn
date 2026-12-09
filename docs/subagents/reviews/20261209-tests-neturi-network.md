# block-writer — ok

Network public API: handle round-trip, equals/hashCode/toString, Parcelable round-trip and CREATOR.newArray, getSocketFactory, openConnection(URL), numeric getByName/getAllByName, bindSocket with unconnected TCP/UDP sockets.

### questions
- Should tests use the @hide Network(int) constructor, or only fromNetworkHandle? This file uses only fromNetworkHandle.
