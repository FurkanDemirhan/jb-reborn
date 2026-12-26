#include <SLES/OpenSLES.h>
SLresult slCreateEngine(SLObjectItf* engine, SLuint32 nopt, const SLEngineOption* opt, SLuint32 n,
                        const SLInterfaceID* ids, const SLboolean* req) {
    if (engine) *engine = 0;
    return SL_RESULT_FEATURE_UNSUPPORTED;
}
SLresult slQueryNumSupportedEngineInterfaces(SLuint32* n) { if (n) *n = 0; return SL_RESULT_SUCCESS; }
SLresult slQuerySupportedEngineInterfaces(SLuint32 i, SLInterfaceID* id) { return SL_RESULT_FEATURE_UNSUPPORTED; }
