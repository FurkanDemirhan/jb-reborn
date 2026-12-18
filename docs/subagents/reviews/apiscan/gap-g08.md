# apiscan gap-g08
summary: 127 items (126 CodecProfileLevel fields + 1 MediaExtractor field); ADD-REAL 127 (H 8 / M 34 / L 85); ADD-STUB 0; SKIP 0

## ADD-REAL / ADD-STUB

All 127 are plain `public static final int` constants with values copied from A10 (`frameworks/base/media/java/android/media/MediaCodecInfo.java` and `MediaExtractor.java`, cross-checked against `api/current.txt`). No methods, so no sketches. Priority = how likely app code is to use the constant (see Notes on runtime impact).

### android.media.MediaCodecInfo.CodecProfileLevel -> frameworks/base/media/java/android/media/MediaCodecInfo.java   [H 8 / M 34 / L 84]

- constants [H]: AVC lines go after line 215 (AVCProfileHigh444) and line 233 (AVCLevel51); HEVC lines go in a new block after line 294 (AACObjectELD).
```
public static final int AVCProfileConstrainedBaseline = 0x10000;
public static final int AVCProfileConstrainedHigh = 0x80000;
public static final int AVCLevel52 = 0x10000;
public static final int AVCLevel6 = 0x20000;
public static final int AVCLevel61 = 0x40000;
public static final int AVCLevel62 = 0x80000;
public static final int HEVCProfileMain = 0x01;
public static final int HEVCProfileMain10 = 0x02;
```

- constants [M]: new block after line 294 (AACObjectELD).
```
public static final int HEVCMainTierLevel1 = 0x1;
public static final int HEVCMainTierLevel2 = 0x4;
public static final int HEVCMainTierLevel21 = 0x10;
public static final int HEVCMainTierLevel3 = 0x40;
public static final int HEVCMainTierLevel31 = 0x100;
public static final int HEVCMainTierLevel4 = 0x400;
public static final int HEVCMainTierLevel41 = 0x1000;
public static final int HEVCMainTierLevel5 = 0x4000;
public static final int HEVCMainTierLevel51 = 0x10000;
public static final int HEVCMainTierLevel52 = 0x40000;
public static final int HEVCMainTierLevel6 = 0x100000;
public static final int HEVCMainTierLevel61 = 0x400000;
public static final int HEVCMainTierLevel62 = 0x1000000;
public static final int HEVCProfileMain10HDR10 = 0x1000;
public static final int HEVCProfileMain10HDR10Plus = 0x2000;
public static final int HEVCProfileMainStill = 0x04;
public static final int VP9Level1 = 0x1;
public static final int VP9Level11 = 0x2;
public static final int VP9Level2 = 0x4;
public static final int VP9Level21 = 0x8;
public static final int VP9Level3 = 0x10;
public static final int VP9Level31 = 0x20;
public static final int VP9Level4 = 0x40;
public static final int VP9Level41 = 0x80;
public static final int VP9Level5 = 0x100;
public static final int VP9Level51 = 0x200;
public static final int VP9Level52 = 0x400;
public static final int VP9Level6 = 0x800;
public static final int VP9Level61 = 0x1000;
public static final int VP9Level62 = 0x2000;
public static final int VP9Profile0 = 0x01;
public static final int VP9Profile1 = 0x02;
public static final int VP9Profile2 = 0x04;
public static final int VP9Profile3 = 0x08;
```

- constants [L]: MPEG4Level3b and MPEG4Level6 go after line 282 (MPEG4Level5); AAC lines go after line 294; the rest go in the same new block after line 294 as the [M] group.
```
public static final int AACObjectERScalable = 20;
public static final int AACObjectXHE = 42;
public static final int MPEG4Level3b = 0x18;
public static final int MPEG4Level6 = 0x100;
public static final int AV1Level2 = 0x1;
public static final int AV1Level21 = 0x2;
public static final int AV1Level22 = 0x4;
public static final int AV1Level23 = 0x8;
public static final int AV1Level3 = 0x10;
public static final int AV1Level31 = 0x20;
public static final int AV1Level32 = 0x40;
public static final int AV1Level33 = 0x80;
public static final int AV1Level4 = 0x100;
public static final int AV1Level41 = 0x200;
public static final int AV1Level42 = 0x400;
public static final int AV1Level43 = 0x800;
public static final int AV1Level5 = 0x1000;
public static final int AV1Level51 = 0x2000;
public static final int AV1Level52 = 0x4000;
public static final int AV1Level53 = 0x8000;
public static final int AV1Level6 = 0x10000;
public static final int AV1Level61 = 0x20000;
public static final int AV1Level62 = 0x40000;
public static final int AV1Level63 = 0x80000;
public static final int AV1Level7 = 0x100000;
public static final int AV1Level71 = 0x200000;
public static final int AV1Level72 = 0x400000;
public static final int AV1Level73 = 0x800000;
public static final int AV1ProfileMain10 = 0x2;
public static final int AV1ProfileMain10HDR10 = 0x1000;
public static final int AV1ProfileMain10HDR10Plus = 0x2000;
public static final int AV1ProfileMain8 = 0x1;
public static final int DolbyVisionLevelFhd24 = 0x4;
public static final int DolbyVisionLevelFhd30 = 0x8;
public static final int DolbyVisionLevelFhd60 = 0x10;
public static final int DolbyVisionLevelHd24 = 0x1;
public static final int DolbyVisionLevelHd30 = 0x2;
public static final int DolbyVisionLevelUhd24 = 0x20;
public static final int DolbyVisionLevelUhd30 = 0x40;
public static final int DolbyVisionLevelUhd48 = 0x80;
public static final int DolbyVisionLevelUhd60 = 0x100;
public static final int DolbyVisionProfileDvavPen = 0x2;
public static final int DolbyVisionProfileDvavPer = 0x1;
public static final int DolbyVisionProfileDvavSe = 0x200;
public static final int DolbyVisionProfileDvheDen = 0x8;
public static final int DolbyVisionProfileDvheDer = 0x4;
public static final int DolbyVisionProfileDvheDtb = 0x80;
public static final int DolbyVisionProfileDvheDth = 0x40;
public static final int DolbyVisionProfileDvheDtr = 0x10;
public static final int DolbyVisionProfileDvheSt = 0x100;
public static final int DolbyVisionProfileDvheStn = 0x20;
public static final int HEVCHighTierLevel1 = 0x2;
public static final int HEVCHighTierLevel2 = 0x8;
public static final int HEVCHighTierLevel21 = 0x20;
public static final int HEVCHighTierLevel3 = 0x80;
public static final int HEVCHighTierLevel31 = 0x200;
public static final int HEVCHighTierLevel4 = 0x800;
public static final int HEVCHighTierLevel41 = 0x2000;
public static final int HEVCHighTierLevel5 = 0x8000;
public static final int HEVCHighTierLevel51 = 0x20000;
public static final int HEVCHighTierLevel52 = 0x80000;
public static final int HEVCHighTierLevel6 = 0x200000;
public static final int HEVCHighTierLevel61 = 0x800000;
public static final int HEVCHighTierLevel62 = 0x2000000;
public static final int MPEG2LevelH14 = 0x02;
public static final int MPEG2LevelHL = 0x03;
public static final int MPEG2LevelHP = 0x04;
public static final int MPEG2LevelLL = 0x00;
public static final int MPEG2LevelML = 0x01;
public static final int MPEG2Profile422 = 0x02;
public static final int MPEG2ProfileHigh = 0x05;
public static final int MPEG2ProfileMain = 0x01;
public static final int MPEG2ProfileSNR = 0x03;
public static final int MPEG2ProfileSimple = 0x00;
public static final int MPEG2ProfileSpatial = 0x04;
public static final int VP8Level_Version0 = 0x01;
public static final int VP8Level_Version1 = 0x02;
public static final int VP8Level_Version2 = 0x04;
public static final int VP8Level_Version3 = 0x08;
public static final int VP8ProfileMain = 0x01;
public static final int VP9Profile2HDR = 0x1000;
public static final int VP9Profile2HDR10Plus = 0x4000;
public static final int VP9Profile3HDR = 0x2000;
public static final int VP9Profile3HDR10Plus = 0x8000;
```

### android.media.MediaExtractor -> frameworks/base/media/java/android/media/MediaExtractor.java   [L]

- constants [L]: place after line 277 (SAMPLE_FLAG_ENCRYPTED). Paste without the A10 javadoc `@see MediaCodec#BUFFER_FLAG_PARTIAL_FRAME` (that constant is missing in our tree, see Notes).
```
public static final int SAMPLE_FLAG_PARTIAL_FRAME = 4;
```

## SKIP

- (none) Every item is a plain int constant with an A10 value and zero dex-method cost. Niche AV1, DolbyVision, VP8 and MPEG2 constants could be dropped for a smaller diff, but skipping them is not recommended.

## Notes

- Premise check: javac inlines compile-time constants (JLS 13.1), so an app compiled against A10 already has the literal values and does not hit NoSuchFieldError on these `static final int` fields. The gap matters only for reflection and for our own code that names these constants. Adding them is still correct and free, so ADD-REAL stands; the H/M/L shows app usage, not crash risk.
- Verification: A10 `api/current.txt` and A10 `MediaCodecInfo.java` agree on all 200 CodecProfileLevel constants (0 mismatches). The 74 CodecProfileLevel constants already in our file match A10 (0 mismatches). All 126 CodecProfileLevel names and the MediaExtractor name in the input exist in A10. None of the 127 exist in our tree.
- MediaExtractor flag: our `aosp-art/frameworks/av/include/media/stagefright/NuMediaExtractor.h` enum `SampleFlags` (lines 41-42) has only SYNC and ENCRYPTED, so the native side never sets bit 4 and `getSampleFlags()` will never return it. The Java file says "Keep these in sync with NuMediaExtractor.h". To keep that true, optionally add `SAMPLE_FLAG_PARTIAL_FRAME = 4,` to that enum. It changes no behaviour.
- Out of scope, for the next scan: A10 `api/current.txt` line 24200 has `MediaCodec.BUFFER_FLAG_PARTIAL_FRAME = 8`. Our `frameworks/base/media/java/android/media/MediaCodec.java` has BUFFER_FLAG_SYNC_FRAME, CODEC_CONFIG and END_OF_STREAM (lines 145, 151, 157) but not PARTIAL_FRAME (grep count 0).
- No code was edited. This report is the only file written.
