# block-writer — ok

64 tests: Bundle typed getters/defaults/putAll/remove/keySet/clone/Binder/Parcel round trips, plus Parcel primitive and container round trips (only APIs verified to exist in the 4.2.2-era Parcel were used).

### questions
- Does this ROM's Parcel have readBoolean/writeBoolean, writeTypedObject and writeParcelableList? If yes a follow-up job can cover them.
